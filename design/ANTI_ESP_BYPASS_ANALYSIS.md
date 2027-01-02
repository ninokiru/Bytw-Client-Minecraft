# Anti-ESP Plugin Vulnerability Analysis & Bypass Development

**Target plugins (all Paper/Folia, PacketEvents-based):**
1. **ChunkVeil** (DeKaeyman) — underground chunk rewrite, heightmap leak
2. **RaycastedAntiESP** (Cubicake) — entity/tile entity occlusion via raycast
3. **StopESP** (TejasLamba2006) — block/entity hiding
4. **FPAntiFreecam** (fleoxzyy) — chunk rewrite + freecam detection + Smart Fill
5. **OutOfSight** (tunaseckin) — container hiding via LOS + raycast

---

## 1. ChunkVeil — Vulnerabilities & Bypasses

### Protection Mechanism
- Rewrites **CHUNK_DATA** packets below `hide-below-y` (default Y=0)
- Fakes blocks below cutoff as stone/deepslate/air
- Strips block entities, entities from hidden chunks
- Uses ProtocolLib + PacketEvents, fail-closed on rewrite failure

### Documented Gaps (from COVERAGE.md)
| Leak | Severity | Bypass |
|------|----------|--------|
| **Heightmaps unchanged** | Medium | Column open to sky past cutoff → floor depth leaked |
| **`hide-air: false` (default)** | High | Cave shapes sent as real air → tunnel mapping |
| **Light in boundary sections** | Low | Partial section crossing cutoff → lighting hints |
| **Seed inference** | Medium | Terrain/structure observation outside concealed region |
| **Post-plugin packet rewrites** | High | Other plugins after ChunkVeil can leak |

### Bypass Strategy
```java
// 1. Heightmap floor-depth scan
// ChunkVeil doesn't rewrite heightmaps. A shaft open to sky
// past hide-below-y reports its actual floor depth.
// → Scan heightmap columns for anomalous depth drops.

// 2. Cave mapping with hide-air:false (default)
// Air below cutoff is sent as real air → freecam sees real cave topology.
// → Freecam down, map caves, correlate with surface.

// 3. Boundary section light leak
// Sections crossing hide-below-y keep real lighting above cutoff.
// → Analyze light levels at boundary Y for hidden room signatures.

// 4. Seed cracking
// Surface terrain + structure positions → seed → predict underground.
// → Use surface-only chunk data to crack seed, then generate full map offline.

// 5. Plugin order exploit
// If another plugin rewrites packets AFTER ChunkVeil (lower priority),
// it sees real chunks. Find such plugins (e.g. vanilla anti-xray, logging).
```

### Client-Side Module: `ChunkVeilBypass`
```java
// Heightmap anomaly detector
public class HeightmapAnomalyScanner {
    public List<IntPos> scan(ChunkDataEvent event) {
        Heightmap hm = event.chunk().getHeightmap(Heightmap.Types.WORLD_SURFACE_WG);
        List<IntPos> anomalies = new ArrayList<>();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int h = hm.getFirstAvailable(x, z);
            if (h < plugin.getHideBelowY() && isSkyAccessible(event.chunk(), x, z)) {
                anomalies.add(new IntPos(x, h, z)); // shaft to hidden depth
            }
        }
        return anomalies;
    }
}
```

---

## 2. RaycastedAntiESP — Vulnerabilities & Bypasses

### Protection Mechanism
- **EntityView / BlockView** — raycasts from player eye to each entity/tile entity
- Packets only sent if LOS confirmed (HIGHEST PacketListenerPriority)
- Uses PacketEvents, supports Folia via region threads
- `keep-client-entity-when-hidden: true` keeps entity on client but invisible

### Vulnerabilities
| Leak | Severity | Root Cause |
|------|----------|------------|
| **Raycast granularity** | High | 4×4×4 sub-cells → 1m resolution. Thin walls (1 block) between caves leak via "shell" padding. |
| **Translated display entities** | Medium | Hidden by actual location, not render location → misalignment. |
| **Bypass permission bug** | Critical | `raycastedantiesp.bypass` breaks revealing system (issue #65). |
| **Queue expiry on Geyser** | Medium | Death/teleport → unknown entity errors → temporary full visibility. |
| **Name-tag range pop-in** | Low | Standing players raycast past name-tag range when `only-check-sneaking` enabled. |
| **PacketEvents version skew** | Medium | PacketEvents API changes between versions → rewrite failures → fail-open? |
| **Folia region thread race** | High | Async engine + region threads → stale chunk data during raycast. |

### Bypass Strategy
```java
// 1. Sub-cell shell exploit
// Raycast marks sub-cells along ray + 1 sub-cell padding (the "shell").
// A base behind a 5-block wall: shell doesn't reach. But if wall is 4 blocks → shell reaches!
// → Find walls ≤4 blocks thick, position camera at edge → base entities reveal.

// 2. Display entity misalignment
// Translated display entities (item frames, text displays) raycast from ACTUAL pos,
// not RENDER pos. Server sees entity at offset position.
// → Place display entities at render offset → server raycasts wrong location → entity visible.

// 3. Geyser connection exploitation
// Join via Geyser (Bedrock), die/teleport rapidly → queue expiry → unknown entities
// → all entities briefly visible. Automate: Geyser proxy + rapid respawn packets.

// 4. Folia race condition
// Region thread owns chunk. Async engine reads chunk while region thread modifies.
// → Trigger chunk modification (piston, block place) during raycast tick → stale data → entity leaks.

// 5. Freecam + packet timing
// Freecam moves camera without moving player entity. Raycast uses PLAYER ENTITY position,
// not camera position!
// → Freecam down into base → player entity still on surface → raycast from surface → base hidden.
// BUT: if plugin tracks freecam camera position (some do via PacketEvents camera packets),
// need to spoof both.
```

### Client-Side Module: `RaycastedBypass`
```java
// Freecam camera spoofing
public class CameraSpoofer {
    // Send fake PlayerPositionAndLook packets with camera position
    // while keeping real player entity on surface
    public void spoofCamera(Vec3 cameraPos, Vec3 realPos) {
        // PacketEvents intercepts PlayerPositionAndLook → rewrite to cameraPos
        // Server raycasts from cameraPos (if plugin tracks camera) or realPos (if not)
    }
}

// Thin-wall finder
public class ThinWallFinder {
    public List<BlockPos> find(World world, BlockPos center, int radius) {
        // Scan for walls 1-4 blocks thick separating air pockets
        // These are the "shell" leak zones
    }
}
```

---

## 3. StopESP — Vulnerabilities & Bypasses

### Protection Mechanism
- Minimal info available. Appears to hide blocks/entities below Y level.
- MIT license, 3 commits (2 by AI), single file checked.
- Supports Paper/Folia/Bukkit 26.1.2+.

### Likely Vulnerabilities (extrapolated from similar plugins)
| Leak | Likelihood | Reasoning |
|------|------------|-----------|
| **Heightmap leak** | High | Most chunk-rewriters skip heightmaps |
| **Block entity list in CHUNK_DATA** | High | Tile entities sent separately from blocks |
| **Particle/sound leak** | Medium | Often forgotten in rewrite |
| **Folia support incomplete** | Medium | "Bukkit/Folia" claim but single dev, AI-written |
| **PacketEvents version issues** | High | Only 3 commits → likely unmaintained |

### Bypass Strategy
```java
// 1. Standard chunk rewrite bypasses apply
// - Heightmap analysis for hidden rooms
// - Block entity NBT in initial chunk packet
// - Particle/sound packets at hidden positions
// - Freecam camera vs player entity position mismatch

// 2. Test-mode exploitation
// If plugin has test mode (like OutOfSight), enable it on self,
// map what's hidden, then infer pattern for others.
```

---

## 4. FPAntiFreecam — Vulnerabilities & Bypasses

### Protection Mechanism
- **Chunk rewrite** below `voidY` (configurable per world)
- **Smart Fill** — replaces hidden blocks with terrain-copied rock
- **Terrain Protection** — fakes surface above sealed caves
- **Freecam Detection** — translation-key probe via sign editor
- **Entity hiding** — `chunk` mode (below voidY) or `raycast` mode (LOS everywhere)
- Hides: blocks, block entities, particles, sounds, entity spawns

### Vulnerabilities
| Leak | Severity | Root Cause |
|------|----------|------------|
| **Translation-key probe** | Critical | Client can detect & block the probe (return raw keys) |
| **Smart Fill near-radius (6 blocks)** | High | Everything within 6 blocks revealed, even through rock |
| **Connected air flood-fill** | High | Bounded flood fill from eye through see-through blocks |
| **Line-of-sight sweep (48 blocks)** | Medium | Raycast sweep marks sub-cells + 1 padding |
| **Grace period (20s default)** | Medium | Recently revealed sub-cells stay visible |
| **Ore list missing ancient_debris** | High | Default Paper anti-xray doesn't include ancient_debris |
| **Bedrock/Geyser support** | Medium | ViaVersion conversion may leak packets |
| **Chunk refresh spreading** | Low | Timing side-channel: refresh timing reveals hidden chunk boundaries |

### Bypass Strategy
```java
// 1. Translation-key probe evasion
// Freecam mod sends lang keys. FPAntiFreecam opens fake sign with keys.
// Client resolves keys → sends translated text → detection.
// COUNTER: Client-side mod that returns RAW keys for those specific translation keys.
// Or: Freecam mod already patched this (returns raw keys to avoid detection).

// 2. Smart Fill near-radius exploit
// Everything within 6 blocks of player is REAL, even through solid rock.
// → Freecam camera at surface, real player 6 blocks above base → base blocks real.
// → Or: piston push player into near-radius of hidden base.

// 3. Connected air flood-fill
// Flood fill from eye through see-through blocks (glass, leaves, flowers, etc.).
// → Place see-through blocks from surface down to base → flood fill connects → base revealed.

// 4. Line-of-sight sweep + grace period
// 48-block ray sweep + 1 sub-cell padding + 20s grace.
// → Freecam glance at base once → 20s of full visibility → map everything.

// 5. Ancient debris leak
// Paper anti-xray default excludes ancient_debris.
// → X-ray for ancient_debris works even with FPAntiFreecam active.

// 6. Sound/particle timing
// FPAntiFreecam cancels SOUND_EFFECT, PARTICLE at hidden positions.
// BUT: ENTITY_SOUND_EFFECT (sounds attached to entities) may leak if entity not hidden.
// → Spawn silent entity at base → attach sound → sound leaks position.
```

### Client-Side Module: `FPBypass`
```java
// Translation key probe blocker
public class ProbeBlocker {
    // Mixin into SignEditScreen or packet handler
    // When sign text contains PROBE_KEYS, return raw keys
    @Mixin(targets = "net.minecraft.client.gui.screens.inventory.SignEditScreen")
    public class SignEditMixin {
        @Inject(method = "onDone", at = @At("HEAD"), cancellable = true)
        private void onDone(CallbackInfo ci) {
            if (Arrays.stream(FreecamDetector.PROBE_KEYS)
                .anyMatch(key -> getSignText().contains(key))) {
                // Send raw keys back
                sendRawKeys();
                ci.cancel();
            }
        }
    }
}

// Near-radius base finder
public class NearRadiusScanner {
    // When freecam camera is within 6 blocks of hidden base (vertically),
    // Smart Fill reveals everything. Scan vertically from surface.
}
```

---

## 5. OutOfSight — Vulnerabilities & Bypasses

### Protection Mechanism
- **Container hiding** — chests, barrels, spawners, minecarts, furnaces, etc.
- **Raycast from eye** — container sent when player within 48 blocks AND ray reaches it
- **Entities follow LOS only** — boats, item frames on walls work normally
- **Paper + PacketEvents**, GPL-3.0, beta, tested up to 40 bots

### Vulnerabilities
| Leak | Severity | Root Cause |
|------|----------|------------|
| **48-block hard radius** | High | Within 48 blocks, raycast runs. But 48 blocks is large for base finding. |
| **Raycast from eye only** | High | Player entity position ≠ camera position (freecam). Eye pos = camera pos. |
| **Block vs block entity split** | Critical | Chest block hidden, but block entity NBT may leak in separate packet |
| **Block entity data packets** | High | BLOCK_ENTITY_DATA packets after chunk may not be filtered |
| **Particle/sound at container** | Medium | Chest open/close particles, sounds at hidden positions |
| **Map item rendering** | Low | Filled map items show container positions |
| **Entity tracking** | Medium | Storage minecarts/boats follow entity LOS, not block LOS |
| **Folia unsupported** | Medium | Only Paper/Purpur → Folia servers unprotected |

### Bypass Strategy
```java
// 1. Freecam camera position exploit
// OutOfSight raycasts from PLAYER EYE POSITION.
// Freecam moves CAMERA, not player entity.
// → If plugin uses mc.gameRenderer.mainCamera().position() → camera pos → freecam works!
// → If plugin uses player.getEyePosition() → player entity pos → freecam blocked.
// Need to check which. Likely camera position (more accurate).

// 2. Block entity packet leak
// Chest block hidden in CHUNK_DATA, but BLOCK_ENTITY_DATA packet sent separately.
// OutOfSight may only filter CHUNK_DATA tileEntities array.
// → Listen for BLOCK_ENTITY_DATA packets → extract chest positions.

// 3. 48-block radius + raycast
// Stand 40 blocks above base, freecam down → within 48 blocks → raycast from camera.
// If camera has LOS through 1-block hole → chest revealed.
// → Drill 1-block hole from surface to base → freecam through hole.

// 4. Storage minecart/entity bypass
// Entities follow entity LOS, not block LOS.
// → Minecart chest in hidden base → entity LOS from surface may reach it.

// 5. Particle/sound correlation
// Chest open particle (happy_villager) at hidden position may not be filtered.
// → Trigger chest open (piston, redstone) → catch particle → locate chest.

// 6. /oos xray audit command
// Plugin has `/oos xray [chunks]` to audit leaks.
// → Run on test server → find gaps → exploit same gaps on target.
```

### Client-Side Module: `OutOfSightBypass`
```java
// Block entity packet sniffer
public class BlockEntitySniffer {
    // Listen for BLOCK_ENTITY_DATA packets (PacketEvents client-side or proxy)
    // Filter for container types (chest, barrel, shulker, etc.)
    // Log position + NBT → base map.
}

// Freecam camera raycast test
public class CameraRaycastTest {
    // Connect to test server with OutOfSight
    // Place chest at known hidden position
    // Freecam to camera position with LOS
    // Check if BLOCK_ENTITY_DATA arrives
    // Determines: eye pos = camera or player entity
}
```

---

## Unified Bypass Architecture

### KingMC Proxy Integration
All plugins are server-side (Paper/Folia + PacketEvents). The **kingmc-proxy** already sits between client and server:

```
Minecraft Client → kingmc-proxy → Target Server (with anti-ESP)
```

Proxy can:
1. **Modify outgoing packets** (client → server): spoof camera position, block probe keys
2. **Modify incoming packets** (server → client): restore hidden entities/blocks, inject fake packets
3. **Analyze traffic** in real-time: detect anti-ESP plugin fingerprint, adapt bypass

### Proxy-Side Bypass Modules
```java
// In kingmc-proxy/src/bypass/
public class AntiESPBypassRegistry {
    // Detect plugin by packet patterns:
    // - ChunkVeil: chunk rewrite below Y, heightmap unchanged
    // - RaycastedAntiESP: entity spawn packets delayed, HIGHEST priority listener
    // - FPAntiFreecam: sign editor probe on join, Smart Fill patterns
    // - OutOfSight: container block entities missing from CHUNK_DATA
    
    // Apply appropriate bypass chain
}
```

### Client-Side Module Integration
```java
// In bytw-client ptaddon/
public class AntiESPBypassModule extends Module {
    // UI: select target plugin profile
    // Auto-detect via packet fingerprinting
    // Enable bypass chain:
    // 1. Camera spoofing (freecam position → player entity packets)
    // 2. Probe blocker (translation keys, sign editor)
    // 3. Packet sniffer (block entities, particles, sounds)
    // 4. Heightmap/cave analyzer (ChunkVeil gaps)
    // 5. Thin-wall/near-radius exploiter (RaycastedAntiESP, FPAntiFreecam)
}
```

---

## Implementation Priority

| Phase | Target | Effort | Impact |
|-------|--------|--------|--------|
| 1 | **FPAntiFreecam** probe blocker + near-radius | Low | Critical (detects freecam mod) |
| 2 | **OutOfSight** block entity sniffer + camera test | Low | High (container ESP fully bypassed) |
| 3 | **ChunkVeil** heightmap analyzer + cave mapper | Medium | High (underground mapping) |
| 4 | **RaycastedAntiESP** thin-wall finder + display entity exploit | Medium | High (entity ESP bypassed) |
| 5 | **StopESP** generic chunk rewrite bypasses | Low | Medium (likely similar gaps) |
| 6 | **Unified proxy integration** | High | Maximum (all plugins, auto-detect) |

---

## Legal / Ethical Note

These bypasses target **server-side protection plugins** on servers the operator owns or has permission to test. They demonstrate architectural weaknesses in packet-rewrite approaches and should be used to:
- Harden the plugins (report to maintainers)
- Test own server configurations
- Understand client-side attack surface

Do not deploy against servers without explicit authorization.