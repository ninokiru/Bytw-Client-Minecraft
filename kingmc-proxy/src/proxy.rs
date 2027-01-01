// Core MITM-readonly proxy: transparent byte relay with protocol-aware peeking.
//
// Framing contract (1.20.2+ through 1.21.4): every packet on the wire is
// [VarInt length][payload]. Once the server sends Login Set Compression (0x03),
// payload becomes [VarInt dataSize][zlib(data)] (dataSize==0 means data is plain).
// Frame length varints are never compressed or encrypted on offline-mode servers,
// so this proxy parses them on both sides while relaying the original bytes untouched.

use crate::names::PacketNames;
use crate::varint::{read_varint, read_varint_async};
use anyhow::{bail, Context, Result};
use std::collections::HashMap;
use std::io::Read;
use std::path::PathBuf;
use std::sync::atomic::{AtomicU64, Ordering};
use std::sync::{Arc, Mutex};
use tokio::io::{AsyncReadExt, AsyncWriteExt};
use tokio::net::tcp::{OwnedReadHalf, OwnedWriteHalf};

pub const MAX_FRAME: usize = 16 * 1024 * 1024; // sane cap: 16 MiB
pub const HEX_TAIL: usize = 24;

#[derive(Clone)]
pub struct ProxyConfig {
    pub upstream: String,
    pub chunks_dir: Option<PathBuf>,
    pub hex: bool,
    pub verbose: bool,
}

#[derive(Clone, Copy, PartialEq, Eq, Hash, Debug)]
pub enum Dir {
    C2S,
    S2C,
}

impl Dir {
    pub fn tag(self) -> &'static str {
        match self {
            Dir::C2S => "C>S",
            Dir::S2C => "S>C",
        }
    }
}

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum State {
    Handshake,
    Status,
    Login,
    Configuration,
    Play,
}

impl State {
    pub fn key(self, dir: Dir) -> &'static str {
        match (self, dir) {
            (State::Handshake, Dir::C2S) => "handshake_c2s",
            (State::Status, Dir::C2S) => "status_c2s",
            (State::Status, Dir::S2C) => "status_s2c",
            (State::Login, Dir::C2S) => "login_c2s",
            (State::Login, Dir::S2C) => "login_s2c",
            (State::Configuration, Dir::C2S) => "configuration_c2s",
            (State::Configuration, Dir::S2C) => "configuration_s2c",
            (State::Play, Dir::C2S) => "play_c2s",
            (State::Play, Dir::S2C) => "play_s2c",
            // Handshake only exists client->server; server never replies in it.
            (State::Handshake, Dir::S2C) => "handshake_s2c",
        }
    }

    pub fn tag(self) -> &'static str {
        match self {
            State::Handshake => "HANDSHAKE",
            State::Status => "STATUS",
            State::Login => "LOGIN",
            State::Configuration => "CONFIG",
            State::Play => "PLAY",
        }
    }
}

/// Connection-wide state shared by both pumps.
#[derive(Default)]
pub struct Session {
    pub state: Option<State>,
    pub compression: bool,
    pub stats_c2s: HashMap<u32, u64>,
    pub stats_s2c: HashMap<u32, u64>,
}

pub struct Logger {
    file: Option<Mutex<std::fs::File>>,
}

impl Logger {
    pub fn new(path: Option<&PathBuf>) -> Result<Self> {
        let file = match path {
            Some(p) => {
                if let Some(parent) = p.parent() {
                    std::fs::create_dir_all(parent).ok();
                }
                Some(Mutex::new(
                    std::fs::OpenOptions::new()
                        .create(true)
                        .append(true)
                        .open(p)
                        .with_context(|| format!("opening log {}", p.display()))?,
                ))
            }
            None => None,
        };
        Ok(Self { file })
    }

    pub fn log(&self, line: &str) {
        println!("{line}");
        if let Some(f) = &self.file {
            if let Ok(mut f) = f.lock() {
                use std::io::Write;
                let _ = writeln!(f, "{line}");
            }
        }
    }
}

pub fn timestamp() -> String {
    chrono::Local::now()
        .format("%Y-%m-%d %H:%M:%S%.3f")
        .to_string()
}

struct Decoded {
    id: u32,
    body: Vec<u8>,
}

/// Extract packet id + body from a frame payload, honoring compression.
fn decode_payload(payload: &[u8], compression: bool) -> Result<Decoded> {
    if !compression {
        let (id, n) = read_varint(payload, 0).context("packet id varint")?;
        return Ok(Decoded {
            id,
            body: payload[n..].to_vec(),
        });
    }

    let (data_size, n) = read_varint(payload, 0).context("data size varint")?;
    let raw = &payload[n..];

    let full: Vec<u8> = if data_size == 0 {
        raw.to_vec()
    } else {
        if data_size as usize > MAX_FRAME {
            bail!("inflated size {} over cap", data_size);
        }
        let mut d = flate2::read::ZlibDecoder::new(raw);
        let mut out = Vec::with_capacity(data_size as usize);
        d.read_to_end(&mut out).context("zlib inflate")?;
        out
    };

    let (id, id_len) = read_varint(&full, 0).context("packet id varint (inflated)")?;
    Ok(Decoded {
        id,
        body: full[id_len..].to_vec(),
    })
}

/// Reads one full frame (length varint + payload) from the stream.
async fn read_frame<R>(r: &mut R) -> Result<Option<Vec<u8>>>
where
    R: AsyncReadExt + Unpin,
{
    let len = match read_varint_async(r).await? {
        Some(v) => v as usize,
        None => return Ok(None), // clean close
    };
    if len > MAX_FRAME {
        bail!("frame length {} over cap", len);
    }
    let mut payload = vec![0u8; len];
    r.read_exact(&mut payload)
        .await
        .context("frame body read")?;
    Ok(Some(payload))
}

/// Outcome of the locked processing step for one frame.
enum Step {
    Parsed { dump: Option<(u32, Vec<u8>)> },
    RawForward,
}

/// One direction of the relay. Reads frames, peeks for logging, writes original bytes.
// Nine parameters mirror the pump's real wiring; grouping them into a context
// struct adds indirection without cutting a dependency edge.
#[allow(clippy::too_many_arguments)]
pub async fn pump(
    mut read: OwnedReadHalf,
    mut write: OwnedWriteHalf,
    dir: Dir,
    session: Arc<Mutex<Session>>,
    cfg: Arc<ProxyConfig>,
    names: Arc<PacketNames>,
    logger: Arc<Logger>,
    watch: Arc<Vec<u32>>,
    chunk_ctr: Arc<AtomicU64>,
) -> Result<()> {
    loop {
        let payload = match read_frame(&mut read).await {
            Ok(Some(p)) => p,
            Ok(None) => {
                logger.log(&format!(
                    "{} {} connection closed cleanly",
                    timestamp(),
                    dir.tag()
                ));
                return Ok(());
            }
            Err(e) => {
                logger.log(&format!(
                    "{} {} connection error: {e:#}",
                    timestamp(),
                    dir.tag()
                ));
                return Ok(());
            }
        };

        // Compute everything under the session lock without ever holding the
        // guard across an await point (std::sync::MutexGuard is not Send).
        let step: Step = 'blk: {
            let mut s = session.lock().unwrap();

            // Decode with the CURRENT compression flag; flip it after this packet is processed.
            let decoded = match decode_payload(&payload, s.compression) {
                Ok(d) => d,
                Err(e) => {
                    // Never kill the relay over a parse failure: log and forward raw.
                    logger.log(&format!(
                        "{} {} parse failed ({e:#}) - forwarding raw {} bytes",
                        timestamp(),
                        dir.tag(),
                        payload.len()
                    ));
                    break 'blk Step::RawForward;
                }
            };

            let state = s.state.unwrap_or(State::Handshake);

            // --- state transitions (client drives the handshake chain) ---
            if dir == Dir::C2S {
                match state {
                    State::Handshake if decoded.id == 0 => {
                        if let Some(next) = parse_handshake_next_state(&decoded.body) {
                            let next_state = match next {
                                1 => Some(State::Status),
                                2 => Some(State::Login),
                                _ => None,
                            };
                            if let Some(ns) = next_state {
                                s.state = Some(ns);
                                logger.log(&format!("{} [STATE] -> {}", timestamp(), ns.tag()));
                            }
                        }
                    }
                    State::Login if decoded.id == 3 => {
                        s.state = Some(State::Configuration);
                        logger.log(&format!("{} [STATE] -> CONFIGURATION", timestamp()));
                    }
                    State::Configuration if decoded.id == 9 => {
                        s.state = Some(State::Play);
                        logger.log(&format!("{} [STATE] -> PLAY", timestamp()));
                    }
                    _ => {}
                }
            }

            // --- compression activation (server-side Set Compression) ---
            if dir == Dir::S2C && state == State::Login && decoded.id == 3 && !s.compression {
                let (threshold, _) = read_varint(&decoded.body, 0).unwrap_or((0, 0));
                s.compression = true;
                logger.log(&format!(
                    "{} [COMPRESSION] enabled, threshold={} bytes",
                    timestamp(),
                    threshold
                ));
            }

            // --- stats ---
            match dir {
                Dir::C2S => *s.stats_c2s.entry(decoded.id).or_insert(0) += 1,
                Dir::S2C => *s.stats_s2c.entry(decoded.id).or_insert(0) += 1,
            }

            // --- logging decision ---
            let name = names.name_for(state.key(dir), decoded.id);
            let notable = matches!((dir, state, decoded.id), (Dir::S2C, State::Login, 0..=2));
            let watched = dir == Dir::S2C && state == State::Play && watch.contains(&decoded.id);
            let big = decoded.body.len() >= 4096;

            let should_log = cfg.verbose || notable || watched || big;
            let mut dump: Option<(u32, Vec<u8>)> = None;

            if should_log {
                let mut line = format!(
                    "{} {} {:9} {:#06x} {:6}B  {}",
                    timestamp(),
                    dir.tag(),
                    state.tag(),
                    decoded.id,
                    decoded.body.len(),
                    name.unwrap_or("?")
                );
                if cfg.hex && !decoded.body.is_empty() {
                    let tail = decoded.body.len().min(HEX_TAIL);
                    line.push_str("  [");
                    for b in &decoded.body[..tail] {
                        line.push_str(&format!("{b:02x} "));
                    }
                    if decoded.body.len() > tail {
                        line.push_str("...");
                    }
                    line.push(']');
                }
                logger.log(&line);
            }

            if watched {
                dump = Some((decoded.id, decoded.body));
            }
            Step::Parsed { dump }
        };

        let dump = match step {
            Step::RawForward => None,
            Step::Parsed { dump } => dump,
        };

        // --- chunk / watch dump (outside the session lock) ---
        if let (Some((id, body)), Some(dir_path)) = (dump, cfg.chunks_dir.clone()) {
            let n = chunk_ctr.fetch_add(1, Ordering::Relaxed);
            let file = dir_path.join(format!(
                "{}_{:02x}_{:04}.bin",
                chrono::Local::now().format("%Y%m%d_%H%M%S%.3f"),
                id,
                n
            ));
            if let Err(e) = std::fs::write(&file, &body) {
                logger.log(&format!("{} [DUMP] failed {e}", timestamp()));
            } else {
                logger.log(&format!(
                    "{} [DUMP] {} ({} bytes)",
                    timestamp(),
                    file.display(),
                    body.len()
                ));
            }
        }

        // --- relay the original bytes, untouched ---
        if write.write_all(&payload).await.is_err() {
            return Ok(());
        }
    }
}

/// Handshake body: [protocol varint][server address string][port u16][next state varint]
fn parse_handshake_next_state(body: &[u8]) -> Option<u32> {
    let (protocol, p) = read_varint(body, 0)?;
    let (addr_len, p2) = read_varint(body, p)?;
    let p3 = p2 + addr_len as usize;
    if p3 + 3 > body.len() {
        return None;
    }
    let (next, _) = read_varint(body, p3 + 2)?;
    let _ = protocol;
    Some(next)
}
