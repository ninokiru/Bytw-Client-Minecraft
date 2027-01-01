// kingmc-proxy - transparent Minecraft 1.21.4 protocol analyzer relay.
//
// Sits between the client and an offline-mode server (KingMC.vn sends plaintext
// once online-mode=false, so frames are fully parseable without key MITM).
// Relays bytes untouched; peeks at frames for logging, stats and chunk dumps.

mod names;
mod proxy;
mod varint;

use anyhow::{Context, Result};
use proxy::{pump, Dir, Logger, ProxyConfig, Session, State};
use std::collections::HashMap;
use std::path::PathBuf;
use std::sync::atomic::{AtomicU64, Ordering};
use std::sync::{Arc, Mutex};
use tokio::net::{TcpListener, TcpStream};

struct Args {
    listen: String,
    upstream: String,
    log: Option<PathBuf>,
    chunks: Option<PathBuf>,
    names_path: PathBuf,
    hex: bool,
    verbose: bool,
}

fn parse_args() -> Result<Args> {
    let mut args = Args {
        listen: "127.0.0.1:25565".into(),
        upstream: String::new(),
        log: None,
        chunks: None,
        names_path: PathBuf::from("packet_names.json"),
        hex: false,
        verbose: false,
    };

    let mut it = std::env::args().skip(1);
    while let Some(a) = it.next() {
        match a.as_str() {
            "--listen" => args.listen = it.next().context("--listen needs host:port")?,
            "--upstream" => args.upstream = it.next().context("--upstream needs host:port")?,
            "--log" => args.log = Some(PathBuf::from(it.next().context("--log needs path")?)),
            "--chunks" => {
                args.chunks = Some(PathBuf::from(it.next().context("--chunks needs dir")?))
            }
            "--names" => {
                args.names_path = PathBuf::from(it.next().context("--names needs path")?)
            }
            "--hex" => args.hex = true,
            "--verbose" | "-v" => args.verbose = true,
            "--help" | "-h" => {
                print_help();
                std::process::exit(0);
            }
            other => anyhow::bail!("unknown arg: {other} (see --help)"),
        }
    }

    if args.upstream.is_empty() {
        anyhow::bail!("--upstream host:port is required (e.g. --upstream play.kingmc.vn:25565)");
    }
    Ok(args)
}

fn print_help() {
    println!(
        "kingmc-proxy - Minecraft 1.21.4 protocol analyzer relay

USAGE:
  kingmc-proxy --upstream <host:port> [options]

OPTIONS:
  --listen <host:port>   Local listen address (default 127.0.0.1:25565)
  --upstream <host:port> Real server to relay to (required)
  --log <file>           Also append log lines to this file
  --chunks <dir>         Dump watched play S2C packet bodies (e.g. chunk data) here
  --names <file>         Packet id name table (default packet_names.json)
  --hex                  Show first bytes of each logged packet body
  --verbose, -v          Log every packet (default: state changes, notable, watch, big)
  -h, --help             This help

Point the Minecraft client at the --listen address; connect as usual."
    );
}

#[tokio::main]
async fn main() -> Result<()> {
    let args = parse_args()?;

    let table = names::PacketNames::load(&args.names_path)
        .context("loading packet name table")?;
    println!(
        "protocol {} ({}) - watch list: {:?}",
        table.protocol,
        table.version,
        table.watch_play_s2c
    );

    let watch = Arc::new(table.watch_ids());
    let names = Arc::new(table);
    let cfg = Arc::new(ProxyConfig {
        upstream: args.upstream.clone(),
        chunks_dir: args.chunks.clone(),
        hex: args.hex,
        verbose: args.verbose,
    });
    let logger = Arc::new(Logger::new(args.log.as_ref())?);
    let chunk_ctr = Arc::new(AtomicU64::new(0));

    if let Some(dir) = &args.chunks {
        std::fs::create_dir_all(dir).context("creating chunks dir")?;
    }

    let listener = TcpListener::bind(&args.listen)
        .await
        .with_context(|| format!("binding {}", args.listen))?;
    println!(
        "{} listening on {} -> {}",
        proxy::timestamp(),
        args.listen,
        args.upstream
    );

    let sessions: Arc<Mutex<HashMap<u64, Arc<Mutex<Session>>>>> =
        Arc::new(Mutex::new(HashMap::new()));
    let next_id = Arc::new(AtomicU64::new(0));

    // Periodic per-session stats so quiet mode still shows the full picture.
    {
        let session_map = sessions.clone();
        let logger_stats = logger.clone();
        tokio::spawn(async move {
            let mut ticker = tokio::time::interval(std::time::Duration::from_secs(10));
            ticker.tick().await; // skip immediate fire
            loop {
                ticker.tick().await;
                let map = session_map.lock().unwrap();
                for s in map.values() {
                    let s = s.lock().unwrap();
                    let c2s: u64 = s.stats_c2s.values().sum();
                    let s2c: u64 = s.stats_s2c.values().sum();
                    if c2s + s2c > 0 {
                        logger_stats.log(&format!(
                            "{} [STATS] C>S {} pkts ({} ids), S>C {} pkts ({} ids), state={:?}, compression={}",
                            proxy::timestamp(),
                            c2s,
                            s.stats_c2s.len(),
                            s2c,
                            s.stats_s2c.len(),
                            s.state.unwrap_or(State::Handshake),
                            s.compression
                        ));
                    }
                }
            }
        });
    }

    loop {
        let (client, peer) = listener.accept().await?;
        let cfg = cfg.clone();
        let logger = logger.clone();
        let names = names.clone();
        let watch = watch.clone();
        let chunk_ctr = chunk_ctr.clone();
        let sessions = sessions.clone();
        let next_id = next_id.clone();

        tokio::spawn(async move {
            let session = Arc::new(Mutex::new(Session::default()));
            let sid = next_id.fetch_add(1, Ordering::Relaxed);
            sessions.lock().unwrap().insert(sid, session.clone());

            logger.log(&format!(
                "{} [CONN] #{sid} from {peer} -> {}",
                proxy::timestamp(),
                cfg.upstream
            ));

            match TcpStream::connect(&cfg.upstream).await {
                Ok(upstream) => {
                    let (c_read, c_write) = client.into_split();
                    let (u_read, u_write) = upstream.into_split();

                    let p1 = pump(
                        c_read,
                        u_write,
                        Dir::C2S,
                        session.clone(),
                        cfg.clone(),
                        names.clone(),
                        logger.clone(),
                        watch.clone(),
                        chunk_ctr.clone(),
                    );
                    let p2 = pump(
                        u_read,
                        c_write,
                        Dir::S2C,
                        session.clone(),
                        cfg.clone(),
                        names.clone(),
                        logger.clone(),
                        watch.clone(),
                        chunk_ctr.clone(),
                    );
                    let _ = tokio::join!(p1, p2);
                }
                Err(e) => {
                    logger.log(&format!(
                        "{} [CONN] #{sid} upstream connect failed: {e:#}",
                        proxy::timestamp()
                    ));
                }
            }

            sessions.lock().unwrap().remove(&sid);
            logger.log(&format!("{} [CONN] #{sid} ended", proxy::timestamp()));
        });
    }
}
