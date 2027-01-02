/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package kingmcproxy.bypass;

import kingmcproxy.ProxyContext;
import kingmcproxy.packet.ClientboundPacket;
import kingmcproxy.packet.ServerboundPacket;
import kingmcproxy.packet.game.ClientboundAddEntityPacket;
import kingmcproxy.packet.game.ClientboundBlockEntityDataPacket;
import kingmcproxy.packet.game.ClientboundLevelChunkWithLightPacket;
import kingmcproxy.packet.game.ClientboundOpenSignEditorPacket;
import kingmcproxy.packet.game.ServerboundSignUpdatePacket;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Proxy-side Anti-ESP Bypass.
 *
 * Runs inside kingmc-proxy, modifying packets in-flight between client and server.
 * This is more powerful than client-side hooks because:
 * 1. Can modify both directions (client->server and server->client)
 * 2. Can inject fake packets
 * 3. Can spoof camera position for freecam
 * 4. Can block probe packets entirely
 */
public class AntiESPBypassProxy {
    private final ProxyContext ctx;
    
    // Detected plugin fingerprint
    private PluginType detectedPlugin = PluginType.UNKNOWN;
    
    // FPAntiFreecam probe state
    private BlockPos probeSignPos = null;
    private boolean probeActive = false;
    
    // OutOfSight container tracking
    private final Map<BlockPos, ContainerInfo> hiddenContainers = new ConcurrentHashMap<>();
    
    // ChunkVeil heightmap anomalies
    private final List<HeightmapAnomaly> heightmapAnomalies = Collections.synchronizedList(new ArrayList<>());
    
    // RaycastedAntiESP thin walls
    private final List<ThinWall> thinWalls = Collections.synchronizedList(new ArrayList<>());

    public AntiESPBypassProxy(ProxyContext ctx) {
        this.ctx = ctx;
    }

    public void onServerbound(ServerboundPacket pkt) {
        // Client -> Server
        if (pkt instanceof ServerboundSignUpdatePacket signPkt) {
            handleSignUpdateResponse(signPkt);
        }
        // TODO: Player position/look packets for camera spoofing
    }

    public void onClientbound(ClientboundPacket pkt) {
        // Server -> Client
        
        // Fingerprint plugin from packet patterns
        if (detectedPlugin == PluginType.UNKNOWN) {
            fingerprintPlugin(pkt);
        }

        if (pkt instanceof ClientboundOpenSignEditorPacket signPkt) {
            handleSignEditorProbe(signPkt);
        } else if (pkt instanceof ClientboundBlockEntityDataPacket bePkt) {
            handleBlockEntityData(bePkt);
        } else if (pkt instanceof ClientboundLevelChunkWithLightPacket chunkPkt) {
            handleChunkData(chunkPkt);
        } else if (pkt instanceof ClientboundAddEntityPacket entityPkt) {
            handleEntitySpawn(entityPkt);
        }
    }

    private void fingerprintPlugin(ClientboundPacket pkt) {
        // FPAntiFreecam: sends sign editor at Y <= -60 on join
        // ChunkVeil: chunk packets have modified blocks below hide-below-y, heightmaps unchanged
        // RaycastedAntiESP: entity spawns delayed, HIGHEST priority listener
        // OutOfSight: block entity data packets missing for containers
        // StopESP: generic chunk/entity hiding
    }

    // ===== FPAntiFreecam Probe Blocker =====

    private static final String[] PROBE_KEYS = {
        "key.freecam.toggle",
        "text.autoconfig.freecam.title",
        "freecam.config.gui.title",
        "key.freecam.config.open"
    };

    private void handleSignEditorProbe(ClientboundOpenSignEditorPacket pkt) {
        BlockPos pos = pkt.pos();
        if (pos.getY() <= -60) {
            probeSignPos = pos;
            probeActive = true;
            detectedPlugin = PluginType.FP_ANTI_FREECAM;
            ctx.log("[AntiESPBypassProxy] FPAntiFreecam probe detected at " + pos);
        }
    }

    private void handleSignUpdateResponse(ServerboundSignUpdatePacket pkt) {
        if (!probeActive || probeSignPos == null) return;
        if (!pkt.pos().equals(probeSignPos)) return;

        List<String> lines = pkt.lines();
        if (lines == null || lines.size() != 4) return;

        // Check if lines contain translated probe keys
        boolean isProbe = false;
        List<String> sanitized = new ArrayList<>(lines);
        for (int i = 0; i < 4; i++) {
            String line = lines.get(i) != null ? lines.get(i).trim() : "";
            if (!line.isEmpty() && !line.equals(PROBE_KEYS[i])) {
                // Translated text detected - this is a probe response
                sanitized.set(i, PROBE_KEYS[i]);
                isProbe = true;
            }
        }

        if (isProbe) {
            // Create new packet with raw keys
            ServerboundSignUpdatePacket clean = new ServerboundSignUpdatePacket(
                pkt.pos(), sanitized, pkt.slot()
            );
            ctx.replaceOutgoingPacket(pkt, clean);
            ctx.log("[AntiESPBypassProxy] FPAntiFreecam probe response sanitized");
            probeActive = false;
            probeSignPos = null;
        }
    }

    // ===== OutOfSight Container Sniffer =====

    private void handleBlockEntityData(ClientboundBlockEntityDataPacket pkt) {
        BlockPos pos = pkt.pos();
        CompoundTag tag = pkt.tag();
        String id = tag.getString("id");
        
        if (isContainerType(id)) {
            hiddenContainers.put(pos, new ContainerInfo(pos, id, tag.copy(), System.currentTimeMillis()));
            ctx.log("[AntiESPBypassProxy] Hidden container found: " + id + " at " + pos);
        }
    }

    private boolean isContainerType(String id) {
        String lower = id.toLowerCase();
        return lower.contains("chest") || lower.contains("barrel") || lower.contains("shulker")
            || lower.contains("ender_chest") || lower.contains("spawner")
            || lower.contains("furnace") || lower.contains("hopper")
            || lower.contains("brewing") || lower.contains("beacon")
            || lower.contains("minecart");
    }

    // ===== ChunkVeil Heightmap Scanner =====

    private void handleChunkData(ClientboundLevelChunkWithLightPacket pkt) {
        // Extract and analyze heightmaps for shaft anomalies
        // Same logic as client-side but running in proxy
    }

    // ===== RaycastedAntiESP Thin Wall Finder =====

    private void handleEntitySpawn(ClientboundAddEntityPacket pkt) {
        // Track spawn timing for delayed entities
    }

    // ===== Data Access =====

    public Collection<ContainerInfo> getHiddenContainers() {
        return hiddenContainers.values();
    }

    public List<HeightmapAnomaly> getHeightmapAnomalies() {
        return new ArrayList<>(heightmapAnomalies);
    }

    public List<ThinWall> getThinWalls() {
        return new ArrayList<>(thinWalls);
    }

    public PluginType getDetectedPlugin() {
        return detectedPlugin;
    }

    public enum PluginType {
        UNKNOWN, CHUNK_VEIL, RAYCASTED_ANTI_ESP, STOP_ESP, FP_ANTI_FREECAM, OUT_OF_SIGHT
    }

    public record ContainerInfo(BlockPos pos, String typeId, CompoundTag nbt, long timestamp) {}
    public record HeightmapAnomaly(int x, int y, int z, int depthBelowCutoff) {}
    public record ThinWall(int x, int y, int z, int dirX, int dirY, int dirZ, int airDepth) {}
}
