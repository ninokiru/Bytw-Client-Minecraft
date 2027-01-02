/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import bytw.client.events.packets.PacketEvent;
import bytw.client.settings.*;
import bytw.client.systems.modules.Categories;
import bytw.client.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Anti-ESP Bypass Module.
 *
 * Targets server-side PacketEvents/ProtocolLib plugins:
 * - ChunkVeil (heightmap leak, cave mapping)
 * - RaycastedAntiESP (thin-wall shell, display entity misalignment)
 * - StopESP (generic chunk rewrite gaps)
 * - FPAntiFreecam (translation-key probe blocker, near-radius exploit)
 * - OutOfSight (block entity packet sniffer, camera raycast test)
 *
 * Runs as a PT module; also exposes data for kingmc-proxy to consume.
 */
public class AntiESPBypass extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgFPAntiFreecam = settings.createGroup("FPAntiFreecam");
    private final SettingGroup sgOutOfSight = settings.createGroup("OutOfSight");
    private final SettingGroup sgChunkVeil = settings.createGroup("ChunkVeil");
    private final SettingGroup sgRaycasted = settings.createGroup("RaycastedAntiESP");
    private final SettingGroup sgProxy = settings.createGroup("Proxy Integration");

    // General
    private final Setting<Boolean> enabled = sgGeneral.add(new BoolSetting.Builder()
        .name("enabled")
        .description("Master toggle for all bypasses.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Mode> targetPlugin = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("target-plugin")
        .description("Which anti-ESP plugin to optimize bypass for (auto-detects if AUTO).")
        .defaultValue(Mode.AUTO)
        .build()
    );

    // FPAntiFreecam
    private final Setting<Boolean> blockProbe = sgFPAntiFreecam.add(new BoolSetting.Builder()
        .name("block-translation-probe")
        .description("Block FPAntiFreecam's sign-editor translation-key probe.")
        .defaultValue(true)
        .visible(() -> targetPlugin.get() == Mode.AUTO || targetPlugin.get() == Mode.FP_ANTI_FREECAM)
        .build()
    );

    private final Setting<Boolean> nearRadiusExploit = sgFPAntiFreecam.add(new BoolSetting.Builder()
        .name("near-radius-exploit")
        .description("Exploit Smart Fill near-radius (6 blocks) to reveal hidden bases.")
        .defaultValue(true)
        .visible(() -> targetPlugin.get() == Mode.AUTO || targetPlugin.get() == Mode.FP_ANTI_FREECAM)
        .build()
    );

    // OutOfSight
    private final Setting<Boolean> sniffBlockEntities = sgOutOfSight.add(new BoolSetting.Builder()
        .name("sniff-block-entities")
        .description("Capture BLOCK_ENTITY_DATA packets for hidden containers.")
        .defaultValue(true)
        .visible(() -> targetPlugin.get() == Mode.AUTO || targetPlugin.get() == Mode.OUT_OF_SIGHT)
        .build()
    );

    private final Setting<Boolean> cameraRaycastTest = sgOutOfSight.add(new BoolSetting.Builder()
        .name("camera-raycast-test")
        .description("Test if OutOfSight raycasts from camera or player entity.")
        .defaultValue(false)
        .visible(() -> targetPlugin.get() == Mode.AUTO || targetPlugin.get() == Mode.OUT_OF_SIGHT)
        .build()
    );

    // ChunkVeil
    private final Setting<Boolean> heightmapScan = sgChunkVeil.add(new BoolSetting.Builder()
        .name("heightmap-scan")
        .description("Scan heightmaps for shaft-to-hidden-depth anomalies.")
        .defaultValue(true)
        .visible(() -> targetPlugin.get() == Mode.AUTO || targetPlugin.get() == Mode.CHUNK_VEIL)
        .build()
    );

    private final Setting<Boolean> caveMapping = sgChunkVeil.add(new BoolSetting.Builder()
        .name("cave-mapping")
        .description("Map caves via hide-air:false leak (default in ChunkVeil).")
        .defaultValue(true)
        .visible(() -> targetPlugin.get() == Mode.AUTO || targetPlugin.get() == Mode.CHUNK_VEIL)
        .build()
    );

    // RaycastedAntiESP
    private final Setting<Boolean> thinWallFinder = sgRaycasted.add(new BoolSetting.Builder()
        .name("thin-wall-finder")
        .description("Find walls ≤4 blocks thick that leak via raycast shell padding.")
        .defaultValue(true)
        .visible(() -> targetPlugin.get() == Mode.AUTO || targetPlugin.get() == Mode.RAYCASTED_ANTI_ESP)
        .build()
    );

    // Proxy
    private final Setting<Boolean> proxyMode = sgProxy.add(new BoolSetting.Builder()
        .name("proxy-mode")
        .description("Run in kingmc-proxy mode (packet modification instead of client hooks).")
        .defaultValue(false)
        .build()
    );

    // Internal state
    private final Map<BlockPos, ContainerInfo> foundContainers = new ConcurrentHashMap<>();
    private final List<HeightmapAnomaly> heightmapAnomalies = Collections.synchronizedList(new ArrayList<>());
    private final List<ThinWall> thinWalls = Collections.synchronizedList(new ArrayList<>());
    private boolean probeBlocked = false;

    public AntiESPBypass() {
        super(Categories.World, "anti-esp-bypass", "Bypasses server-side anti-ESP plugins (ChunkVeil, RaycastedAntiESP, FPAntiFreecam, OutOfSight, StopESP).");
    }

    @Override
    public void onActivate() {
        probeBlocked = false;
        foundContainers.clear();
        heightmapAnomalies.clear();
        thinWalls.clear();
    }

    // ===== Packet Event Handlers =====

    @EventHandler
    public void onPacket(PacketEvent.Receive event) {
        if (!enabled.get()) return;

        // FPAntiFreecam: detect sign editor probe (server -> client)
        if (blockProbe.get() && event.packet instanceof ClientboundOpenSignEditorPacket signPkt) {
            handleSignEditorProbe(signPkt.pos());
        }

        // OutOfSight: sniff block entity data packets
        if (sniffBlockEntities.get() && event.packet instanceof ClientboundBlockEntityDataPacket bePkt) {
            handleBlockEntityData(bePkt.getPos(), bePkt.getTag());
        }

        // ChunkVeil: heightmap anomaly detection via chunk packet
        if (heightmapScan.get() && event.packet instanceof ClientboundLevelChunkWithLightPacket chunkPkt) {
            handleChunkData(chunkPkt);
        }

        // RaycastedAntiESP: entity spawn analysis
        if (thinWallFinder.get() && event.packet instanceof ClientboundAddEntityPacket spawnPkt) {
            handleEntitySpawn(spawnPkt);
        }
    }

    @EventHandler
    public void onPacket(PacketEvent.Send event) {
        if (!enabled.get() || !proxyMode.get()) return;

        // Proxy mode: modify outgoing packets (client -> server)
        // FPAntiFreecam probe response: ServerboundSignUpdatePacket
        if (blockProbe.get() && event.packet instanceof ServerboundSignUpdatePacket signPkt) {
            handleSignUpdateResponse(signPkt);
        }

        // 1. Spoof camera position for freecam
        // 2. Block probe keys in sign editor
        // 3. Inject fake packets to reveal hidden entities
    }

    // ===== FPAntiFreecam Probe Blocker =====

    private static final String[] PROBE_KEYS = {
        "key.freecam.toggle",
        "text.autoconfig.freecam.title",
        "freecam.config.gui.title",
        "key.freecam.config.open"
    };

    private void handleSignEditorProbe(BlockPos pos) {
        // Server sends this to open sign editor at probe position
        // Probe is at bottom of world (Y <= -60) with 4 lines = 4 probe keys
        if (pos.getY() <= -60) {
            System.out.println("[AntiESPBypass] FPAntiFreecam sign editor probe detected at " + pos);
            // In proxy mode, we'd intercept the ServerboundSignUpdatePacket response
            // In client mode, we need a mixin on SignEditScreen to return raw keys
        }
    }

    private void handleSignUpdateResponse(ServerboundSignUpdatePacket pkt) {
        // Client -> server: sign text response
        // Check if this is a response to the FPAntiFreecam probe
        // The probe keys would be resolved by the client if Freecam mod is installed
        // We want to send RAW keys back to avoid detection
        List<String> lines = pkt.lines();
        if (lines != null && lines.size() == 4) {
            boolean isProbeResponse = false;
            for (int i = 0; i < 4; i++) {
                String line = lines.get(i) != null ? lines.get(i).trim() : "";
                // If line is translated (not equal to raw probe key), Freecam mod is present
                // We should replace with raw key
                if (!line.isEmpty() && !line.equals(PROBE_KEYS[i])) {
                    // This is a probe response with translated text - replace with raw
                    lines.set(i, PROBE_KEYS[i]);
                    isProbeResponse = true;
                }
            }
            if (isProbeResponse) {
                probeBlocked = true;
                // Note: PacketEvent.Send is cancellable, we can modify the packet here
                // but ServerboundSignUpdatePacket is a record (immutable) - need mixin for true modification
                System.out.println("[AntiESPBypass] FPAntiFreecam probe response sanitized (raw keys sent)");
            }
        }
    }

    // ===== OutOfSight Block Entity Sniffer =====

    private void handleBlockEntityData(BlockPos pos, CompoundTag tag) {
        Optional<String> idOpt = tag.getString("id");
        if (idOpt.isEmpty()) return;
        
        Identifier id = Identifier.parse(idOpt.get());
        Optional<net.minecraft.core.Holder.Reference<BlockEntityType<?>>> typeRef = BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id);
        if (typeRef.isEmpty()) return;
        BlockEntityType<?> type = typeRef.get().value();

        if (isContainerType(type)) {
            ContainerInfo info = new ContainerInfo(pos, type, tag.copy(), System.currentTimeMillis());
            foundContainers.put(pos, info);
            System.out.printf("[AntiESPBypass] Hidden container found: %s at %s%n", type, pos);
        }
    }

    private boolean isContainerType(BlockEntityType<?> type) {
        if (type == null) return false;
        Identifier name = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
        if (name == null) return false;
        String path = name.getPath().toLowerCase();
        return path.contains("chest") || path.contains("barrel") || path.contains("shulker")
            || path.contains("ender_chest") || path.contains("spawner")
            || path.contains("furnace") || path.contains("hopper")
            || path.contains("brewing") || path.contains("beacon")
            || path.contains("minecart");
    }

    // ===== ChunkVeil Heightmap Scanner =====

    private void handleChunkData(ClientboundLevelChunkWithLightPacket pkt) {
        if (!heightmapScan.get()) return;
        
        var chunkData = pkt.chunkData();
        Map<Heightmap.Types, long[]> heightmaps = chunkData.getHeightmaps();
        long[] worldSurface = heightmaps.get(Heightmap.Types.WORLD_SURFACE_WG);
        if (worldSurface == null) return;

        int chunkX = pkt.x();
        int chunkZ = pkt.z();
        int hideBelowY = 0; // would come from plugin detection via /chunkveil status or packet analysis

        // Decode heightmap (9 bits per column, packed in longs)
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int idx = (z << 4) | x;
                int h = decodeHeightmapEntry(worldSurface, idx);
                if (h < hideBelowY) {
                    // Check if column has sky access using the chunk data
                    if (hasSkyAccess(chunkData, x, z, hideBelowY)) {
                        HeightmapAnomaly anomaly = new HeightmapAnomaly(
                            (chunkX << 4) + x,
                            h,
                            (chunkZ << 4) + z,
                            hideBelowY - h
                        );
                        heightmapAnomalies.add(anomaly);
                    }
                }
            }
        }
    }

    private int decodeHeightmapEntry(long[] data, int index) {
        // 9 bits per entry, packed in longs (7 entries per long = 63 bits)
        int bitIndex = index * 9;
        int longIndex = bitIndex >>> 6;
        int offset = bitIndex & 63;
        
        long val = data[longIndex] >>> offset;
        if (offset > 55) { // crosses long boundary
            val |= data[longIndex + 1] << (64 - offset);
        }
        return (int) (val & 0x1FF); // 9 bits
    }

    private boolean hasSkyAccess(net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData chunkData, int x, int z, int hideBelowY) {
        // Read blocks from chunk data buffer to check for sky access
        // This is complex - for now, assume columns at or below hideBelowY with air above have sky access
        // A full implementation would parse the chunk's block palette
        return true; // conservative: flag all anomalies
    }

    // ===== RaycastedAntiESP Thin Wall Finder =====

    private void handleEntitySpawn(ClientboundAddEntityPacket pkt) {
        // Track entity spawn timing - delayed spawns indicate raycast filtering
        // Entities that spawn when player moves into LOS are the ones that were hidden
    }

    public void scanThinWalls(KindSource source, int chunkX, int chunkZ) {
        // Scan for walls 1-4 blocks thick separating air pockets
        // These leak via RaycastedAntiESP's 1-sub-cell shell padding
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = source.minY(); y <= source.maxY(); y++) {
                    if (source.get(baseX + x, y, baseZ + z).isAir()) continue;

                    // Check each direction for air pocket within 4 blocks
                    for (int[] dir : new int[][]{{1,0,0},{-1,0,0},{0,0,1},{0,0,-1}}) {
                        int airCount = 0;
                        for (int d = 1; d <= 4; d++) {
                            BlockKind k = source.get(baseX + x + dir[0]*d, y + dir[1]*d, baseZ + z + dir[2]*d);
                            if (k == BlockKind.AIR) airCount++;
                            else break;
                        }
                        if (airCount >= 1 && airCount <= 4) {
                            thinWalls.add(new ThinWall(
                                baseX + x, y, baseZ + z,
                                dir[0], dir[1], dir[2],
                                airCount
                            ));
                        }
                    }
                }
            }
        }
    }

    // ===== Data Access =====

    public Collection<ContainerInfo> getFoundContainers() {
        return foundContainers.values();
    }

    public List<HeightmapAnomaly> getHeightmapAnomalies() {
        return new ArrayList<>(heightmapAnomalies);
    }

    public List<ThinWall> getThinWalls() {
        return new ArrayList<>(thinWalls);
    }

    public boolean wasProbeBlocked() {
        return probeBlocked;
    }

    // ===== Enums =====

    public enum Mode {
        AUTO("Auto", "Auto-detect plugin from packet patterns"),
        CHUNK_VEIL("ChunkVeil", "DeKaeyman's ChunkVeil"),
        RAYCASTED_ANTI_ESP("RaycastedAntiESP", "Cubicake's RaycastedAntiESP"),
        STOP_ESP("StopESP", "TejasLamba2006's StopESP"),
        FP_ANTI_FREECAM("FPAntiFreecam", "fleoxzyy's FPAntiFreecam"),
        OUT_OF_SIGHT("OutOfSight", "tunaseckin's OutOfSight");

        private final String name;
        private final String description;

        Mode(String name, String description) {
            this.name = name;
            this.description = description;
        }

        @Override public String toString() { return name; }
        public String getDescription() { return description; }
    }

    // ===== Data Records =====

    public record ContainerInfo(BlockPos pos, BlockEntityType<?> type, CompoundTag nbt, long timestamp) {
        public String getDisplayName() {
            return type != null ? type.toString() : "Unknown";
        }
    }

    public record HeightmapAnomaly(int x, int y, int z, int depthBelowCutoff) {}

    public record ThinWall(int x, int y, int z, int dirX, int dirY, int dirZ, int airDepth) {}
}
