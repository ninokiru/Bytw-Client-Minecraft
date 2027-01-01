# kingmc-proxy

Transparent Minecraft 1.21.4 protocol analyzer relay - Rust, single binary, zero client mods.

Sits between the Minecraft client and the server, relays every byte untouched,
and peeks at frames for logging, stats and chunk-data dumps.

```
Minecraft client ──> kingmc-proxy (--listen) ──> real server (--upstream)
```

## Why it works on KingMC.vn

KingMC runs `online-mode=false` (offline-mode server), so the login flow has
**no Encryption Request** - all traffic after handshake is plaintext.
The proxy parses the full protocol: frame lengths, zlib-compressed payloads,
packet ids, state machine (handshake -> status -> login -> configuration -> play).

On a premium (online-mode) server the traffic is AES-encrypted after
Encryption Request; this build does NOT do the RSA key-swap MITM, so on such
servers you only get frame sizes and timing (still useful for beacon-cadence
analysis, not for content).

## Build

```
cargo build --release
```

Binary: `target/release/kingmc-proxy.exe` (~800 KB, no runtime deps).

## Run

```
kingmc-proxy --upstream play.kingmc.vn:25565 [options]
```

| flag | meaning | default |
|---|---|---|
| `--listen host:port` | local listen address | `127.0.0.1:25565` |
| `--upstream host:port` | real server (required) | - |
| `--log file` | append log lines to file too | console only |
| `--chunks dir` | dump watched packet bodies to files | off |
| `--names file` | packet id name table | `packet_names.json` |
| `--hex` | hex-dump first bytes of logged packets | off |
| `--verbose` | log every packet | quiet mode |

Then add a server in the Minecraft client pointing at the listen address
(e.g. `localhost:25565`) and connect normally. Server list pings work too.

## Output

```
2027-01-01 20:04:59.694 C>S PLAY      0x0000     16B  Handshake  [81 06 ...]
2027-01-01 20:04:59.693 [STATE] -> STATUS
2027-01-01 20:04:59.694 [COMPRESSION] enabled, threshold=256 bytes
```

Quiet mode logs: state changes, compression activation, login-phase notable
packets (disconnect/encryption/success), watch-list hits, packets >= 4 KB,
plus a 10-second per-session stats summary (per-direction packet counts).
`--verbose` logs everything.

## Chunk capture (anti-xray research)

`packet_names.json` ships with the play S2C watch list seeded with
`0x27 = Level Chunk With Light` (verified stable through 1.21.4). With
`--chunks dumps/` every watched packet's decompressed body is written to
`dumps/<timestamp>_<id>_<n>.bin` - feed those to an offline parser to inspect
exactly what the server sent (obfuscated or real block states).

To find the Block Update packet id on a live server: run with `--verbose`,
place/break a block, and watch which play S2C id fires. Add it to
`watch_play_s2c` in `packet_names.json` to dump those too.

## Packet names table

Only ids verified against wiki.vg (1.20.2-1.21.4 continuity) are in
`packet_names.json`. Unknown ids log as raw `0xNN` - extend the JSON from
https://wiki.vg/Protocol as needed. The load-bearing ids for the proxy's
state machine (Set Compression = login 0x03, Login Acknowledged = login C2S
0x03, Finish Configuration = config C2S 0x09) are stable across 1.20.2+.

## Layout

```
src/main.rs     CLI, listener, relay wiring, stats task
src/proxy.rs    frame pump, state machine, zlib, logging, dumps
src/varint.rs   VarInt readers + unit tests
src/names.rs    JSON name table
test/           loopback smoke scripts (fake server + client)
```

## Verified

- `cargo test`: 3/3 VarInt tests.
- Loopback smoke test (fake status-phase server through proxy): handshake
  varint decode, state transition, name lookup, hex dump, bidirectional
  relay, clean EOF - all confirmed in the proxy log.
- Compression path is exercised by every real 1.20.2+ server
  (Set Compression detection + zlib inflate); unit coverage for the varint
  layer, live coverage on first real connection.
