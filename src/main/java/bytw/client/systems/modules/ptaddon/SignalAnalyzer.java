/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import bytw.client.events.world.BlockUpdateEvent;
import bytw.client.events.world.ChunkDataEvent;
import bytw.client.events.world.ParticleEvent;
import bytw.client.events.world.PlaySoundEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core signal analysis engine for the PT base finder.
 *
 * Subscribed by {@link BaseFinderV2#onActivate()} — the module owns the
 * subscription lifecycle; this class is not a {@code Module} and has no
 * auto-subscribe of its own.
 *
 * Signal sources:
 * <ul>
 *   <li>{@link ChunkDataEvent} — full chunk scan (heightmap, fluids, containers,
 *       spawners, farms, redstone, cavities) plus section-resend detection when
 *       a chunk already scanned is sent again.</li>
 *   <li>{@link BlockUpdateEvent} — incremental block-change signals.</li>
 *   <li>{@link ParticleEvent} — particle clusters at a position.</li>
 *   <li>{@link PlaySoundEvent} — chest/redstone/explosion/block sounds, weighted
 *       by distance.</li>
 * </ul>
 */
public class SignalAnalyzer {
    private static final long CLEANUP_INTERVAL_MS = 60_000L;
    private static final double MAX_SOUND_DISTANCE = 96.0;
    private static final double MAX_PARTICLE_DISTANCE = 64.0;

    private final Map<Long, SignalData> signalMap = new ConcurrentHashMap<>();
    private final Set<Long> scannedChunks = ConcurrentHashMap.newKeySet();

    // Configuration
    private float heightmapWeight = 1.0f;
    private float sectionResendWeight = 1.0f;
    private float fluidBoundaryWeight = 1.0f;
    private float redstoneBoundaryWeight = 1.0f;
    private float microLagWeight = 1.0f;
    private float pureBlockUpdateWeight = 1.0f;

    // Decay settings
    private float signalDecayPerMinute = 0.05f;
    private int maxSignalAgeMinutes = 60;

    // Performance
    private int maxTrackedChunks = 10000;
    private boolean scanOnChunkLoad = true;
    private int scanRadiusChunks = Integer.MAX_VALUE;
    private long lastCleanup = System.currentTimeMillis();

    public SignalAnalyzer() {}

    // ===== Event handlers =====

    @EventHandler
    public void onBlockUpdate(BlockUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc == null ? null : mc.level;
        if (level == null) return;
        if (!isAnalysisDimension(level)) return;

        BlockPos pos = event.pos;
        BlockState oldState = event.oldState;
        BlockState newState = event.newState;
        if (oldState == null || newState == null) return;

        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        SignalData data = getOrCreateSignalData(cx, cz);

        data.addSignal(SignalType.PURE_BLOCK_UPDATE, pureBlockUpdateWeight * 0.1f);

        if (affectsHeightmap(oldState, newState)) {
            data.addSignal(SignalType.HEIGHTMAP, heightmapWeight * 0.15f);
        }

        if (oldState.getFluidState().isEmpty() != newState.getFluidState().isEmpty()) {
            data.addSignal(SignalType.FLUID_BOUNDARY, fluidBoundaryWeight * 0.1f);
        }

        if (isRedstoneRelated(oldState) != isRedstoneRelated(newState)) {
            data.addSignal(SignalType.REDSTONE_BOUNDARY, redstoneBoundaryWeight * 0.1f);
        }

        if (PtRules.isStoragePath(PtBlockUtil.statePath(newState))) {
            data.addSignal(SignalType.CONTAINER_ACCESS, 0.05f);
        }

        if (PtRules.isSpawnerPath(PtBlockUtil.statePath(newState))) {
            data.addSignal(SignalType.MOB_SPAWNER, 0.15f);
        }

        if (PtRules.isFarmPath(PtBlockUtil.statePath(newState))) {
            data.addSignal(SignalType.FARM_ACTIVITY, 0.05f);
        }
    }

    @EventHandler
    public void onChunkData(ChunkDataEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc == null ? null : mc.level;
        if (level == null) return;
        if (!isAnalysisDimension(level)) return;

        ChunkPos chunkPos = event.chunk().getPos();
        int cx = chunkPos.x();
        int cz = chunkPos.z();
        long key = chunkKey(cx, cz);

        if (!scanOnChunkLoad) return;

        Player player = mc.player;
        if (player != null && scanRadiusChunks != Integer.MAX_VALUE) {
            int pChunkX = player.blockPosition().getX() >> 4;
            int pChunkZ = player.blockPosition().getZ() >> 4;
            if (Math.abs(cx - pChunkX) > scanRadiusChunks || Math.abs(cz - pChunkZ) > scanRadiusChunks) {
                return;
            }
        }

        SignalData data = getOrCreateSignalData(cx, cz);

        // A chunk we already scanned being sent again means the server
        // re-serialised its sections — classic sign of nearby player edits or
        // block-entity updates.
        if (!scannedChunks.add(key)) {
            data.addSignal(SignalType.SECTION_RESEND, sectionResendWeight * 0.2f);
            return;
        }

        LevelKindSource source = LevelKindSource.current();
        if (source == null) return;

        ChunkStats stats = ChunkScan.scan(source, cx, cz, true);
        data.recordSample(weightedSignals(ChunkSignals.compute(stats)));
    }

    @EventHandler
    public void onParticle(ParticleEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc == null ? null : mc.level;
        if (level == null || mc.player == null) return;
        if (!isAnalysisDimension(level)) return;
        if (event.particle == null) return;

        Player player = mc.player;
        double dx = event.x - player.getX();
        double dy = event.y - player.getY();
        double dz = event.z - player.getZ();
        if (dx * dx + dy * dy + dz * dz > MAX_PARTICLE_DISTANCE * MAX_PARTICLE_DISTANCE) return;

        var id = BuiltInRegistries.PARTICLE_TYPE.getKey(event.particle.getType());
        if (id == null) return;

        SignalHit hit = PtRules.particleSignal(id.getPath());
        if (hit == null) return;

        SignalData data = getOrCreateSignalData((int) Math.floor(event.x) >> 4, (int) Math.floor(event.z) >> 4);
        data.addSignal(hit.type(), hit.strength() * weightFor(hit.type()));
    }

    @EventHandler
    public void onPlaySound(PlaySoundEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc == null ? null : mc.level;
        if (level == null || mc.player == null) return;
        if (!isAnalysisDimension(level)) return;
        if (event.sound == null) return;

        double x = event.sound.getX();
        double y = event.sound.getY();
        double z = event.sound.getZ();
        if (Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z)) return;

        Player player = mc.player;
        double dx = x - player.getX();
        double dy = y - player.getY();
        double dz = z - player.getZ();
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq > MAX_SOUND_DISTANCE * MAX_SOUND_DISTANCE) return;

        SignalHit hit = PtRules.soundSignal(event.sound.getIdentifier().getPath());
        if (hit == null) return;

        // Attenuate linearly with distance so far-away noises count less.
        float attenuation = (float) (1.0 - Math.sqrt(distSq) / MAX_SOUND_DISTANCE);
        float strength = hit.strength() * weightFor(hit.type()) * Math.max(0.1f, attenuation);

        SignalData data = getOrCreateSignalData((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
        data.addSignal(hit.type(), strength);
    }

    // ===== Configuration hooks =====

    private boolean isAnalysisDimension(Level level) {
        return level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER;
    }

    private boolean affectsHeightmap(BlockState oldState, BlockState newState) {
        return oldState.isAir() != newState.isAir();
    }

    private boolean isRedstoneRelated(BlockState state) {
        return PtRules.isRedstonePath(PtBlockUtil.statePath(state));
    }

    private Map<SignalType, Float> weightedSignals(Map<SignalType, Float> raw) {
        if (raw.isEmpty()) return raw;
        raw.replaceAll((type, value) -> value * weightFor(type));
        return raw;
    }

    private float weightFor(SignalType type) {
        return switch (type) {
            case HEIGHTMAP -> heightmapWeight;
            case SECTION_RESEND -> sectionResendWeight;
            case FLUID_BOUNDARY -> fluidBoundaryWeight;
            case REDSTONE_BOUNDARY -> redstoneBoundaryWeight;
            case MICRO_LAG -> microLagWeight;
            case PURE_BLOCK_UPDATE -> pureBlockUpdateWeight;
            default -> 1.0f;
        };
    }

    // ===== Signal management =====

    public SignalData getOrCreateSignalData(int chunkX, int chunkZ) {
        return signalMap.computeIfAbsent(chunkKey(chunkX, chunkZ), k -> new SignalData(chunkX, chunkZ));
    }

    public SignalData getSignalData(int chunkX, int chunkZ) {
        return signalMap.get(chunkKey(chunkX, chunkZ));
    }

    public SignalData getSignalData(ChunkPos pos) {
        return signalMap.get(chunkKey(pos.x(), pos.z()));
    }

    public Collection<SignalData> getAllSignals() {
        return signalMap.values();
    }

    public List<SignalData> getStrongestSignals(SignalType type, int limit, float minStrength) {
        List<SignalData> results = new ArrayList<>();
        for (SignalData data : signalMap.values()) {
            if (data.getSignal(type) >= minStrength) results.add(data);
        }
        results.sort((a, b) -> Float.compare(b.getSignal(type), a.getSignal(type)));
        return results.subList(0, Math.min(limit, results.size()));
    }

    public List<SignalData> getTopAnomalies(int limit, float minTotalStrength) {
        List<SignalData> results = new ArrayList<>();
        for (SignalData data : signalMap.values()) {
            if (data.getTotalSignal() >= minTotalStrength) results.add(data);
        }
        results.sort(Comparator.comparingDouble((SignalData d) -> d.getTotalSignal()).reversed());
        return results.subList(0, Math.min(limit, results.size()));
    }

    // ===== Maintenance =====

    public void decaySignals() {
        long now = System.currentTimeMillis();
        if (now - lastCleanup < CLEANUP_INTERVAL_MS) return;
        lastCleanup = now;

        long cutoff = now - (maxSignalAgeMinutes * 60L * 1000L);
        signalMap.entrySet().removeIf(entry -> {
            long key = entry.getKey();
            SignalData data = entry.getValue();
            if (data.lastUpdated() < cutoff) {
                scannedChunks.remove(key);
                return true;
            }
            data.decay(signalDecayPerMinute);
            return false;
        });

        if (signalMap.size() > maxTrackedChunks) {
            List<Map.Entry<Long, SignalData>> entries = new ArrayList<>(signalMap.entrySet());
            entries.sort(Comparator.comparingDouble(e -> e.getValue().getTotalSignal()));

            int toRemove = entries.size() - maxTrackedChunks;
            for (int i = 0; i < toRemove; i++) {
                Long key = entries.get(i).getKey();
                signalMap.remove(key);
                scannedChunks.remove(key);
            }
        }
    }

    public void clear() {
        signalMap.clear();
        scannedChunks.clear();
        lastCleanup = System.currentTimeMillis();
    }

    // ===== Configuration =====

    public void setWeights(float heightmap, float sectionResend, float fluid, float redstone,
                           float microLag, float pureBlock) {
        this.heightmapWeight = heightmap;
        this.sectionResendWeight = sectionResend;
        this.fluidBoundaryWeight = fluid;
        this.redstoneBoundaryWeight = redstone;
        this.microLagWeight = microLag;
        this.pureBlockUpdateWeight = pureBlock;
    }

    public void setDecay(float decayPerMinute, int maxAgeMinutes) {
        this.signalDecayPerMinute = decayPerMinute;
        this.maxSignalAgeMinutes = maxAgeMinutes;
    }

    public void setScanOnChunkLoad(boolean scanOnChunkLoad) {
        this.scanOnChunkLoad = scanOnChunkLoad;
    }

    public void setScanRadiusChunks(int scanRadiusChunks) {
        this.scanRadiusChunks = Math.max(1, scanRadiusChunks);
    }

    public int getTrackedChunkCount() {
        return signalMap.size();
    }

    public int getScannedChunkCount() {
        return scannedChunks.size();
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }
}
