/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import bytw.client.events.render.Render3DEvent;
import bytw.client.events.world.TickEvent;
import bytw.client.renderer.ShapeMode;
import bytw.client.settings.*;
import bytw.client.systems.modules.Categories;
import bytw.client.systems.modules.Module;
import bytw.client.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.level.ChunkPos;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Sus Chunks Engine - Background engine that continuously analyzes chunks
 * for suspicious patterns and maintains a database of suspicious chunks.
 */
public class SusChunksEngine extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgDetection = settings.createGroup("Detection");
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgDatabase = settings.createGroup("Database");

    // General
    private final Setting<Boolean> autoAnalyze = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-analyze")
        .description("Automatically analyze chunks for suspicious patterns.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Mode> analysisMode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("analysis-mode")
        .description("How deep to analyze chunks.")
        .defaultValue(Mode.Balanced)
        .build()
    );

    // Detection
    private final Setting<Double> suspicionThreshold = sgDetection.add(new DoubleSetting.Builder()
        .name("suspicion-threshold")
        .description("Minimum suspicion score to flag a chunk.")
        .defaultValue(0.4)
        .min(0)
        .sliderMax(1)
        .build()
    );

    private final Setting<Boolean> detectUnnaturalPatterns = sgDetection.add(new BoolSetting.Builder()
        .name("unnatural-patterns")
        .description("Detect unnatural block patterns (straight lines, perfect circles, etc.)")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectHiddenRooms = sgDetection.add(new BoolSetting.Builder()
        .name("hidden-rooms")
        .description("Detect hidden rooms and bunkers.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectStorageClusters = sgDetection.add(new BoolSetting.Builder()
        .name("storage-clusters")
        .description("Detect clusters of storage containers.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectMobFarms = sgDetection.add(new BoolSetting.Builder()
        .name("mob-farms")
        .description("Detect mob farm signatures.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectRedstoneContraptions = sgDetection.add(new BoolSetting.Builder()
        .name("redstone-contraptions")
        .description("Detect complex redstone contraptions.")
        .defaultValue(true)
        .build()
    );

    // Render
    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render")
        .description("Render suspicious chunks.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render suspicious chunks.")
        .defaultValue(ShapeMode.Both)
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> highSuspicionColor = sgRender.add(new ColorSetting.Builder()
        .name("high-suspicion-color")
        .description("Color for highly suspicious chunks.")
        .defaultValue(new SettingColor(255, 0, 0, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> mediumSuspicionColor = sgRender.add(new ColorSetting.Builder()
        .name("medium-suspicion-color")
        .description("Color for moderately suspicious chunks.")
        .defaultValue(new SettingColor(255, 165, 0, 80))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> lowSuspicionColor = sgRender.add(new ColorSetting.Builder()
        .name("low-suspicion-color")
        .description("Color for slightly suspicious chunks.")
        .defaultValue(new SettingColor(255, 255, 0, 60))
        .visible(render::get)
        .build()
    );

    // Database
    private final Setting<Boolean> persistDatabase = sgDatabase.add(new BoolSetting.Builder()
        .name("persist-database")
        .description("Save suspicious chunk database to disk.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> maxDatabaseSize = sgDatabase.add(new IntSetting.Builder()
        .name("max-database-size")
        .description("Maximum number of chunks to store in database.")
        .defaultValue(50000)
        .min(1000)
        .sliderMax(200000)
        .build()
    );

    // Internal
    private final Map<ChunkPos, SusChunkData> chunkDatabase = new ConcurrentHashMap<>();
    private final BlockingQueue<ChunkPos> workQueue = new LinkedBlockingQueue<>();
    private final Thread[] workers;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final Random random = new Random();

    public SusChunksEngine() {
        super(Categories.World, "sus-chunks-engine", "Background engine for analyzing and tracking suspicious chunks.");

        int cpu = Runtime.getRuntime().availableProcessors();
        workers = new Thread[Math.max(1, cpu - 1)];
        for (int i = 0; i < workers.length; i++) {
            workers[i] = new Thread(this::workerLoop, "SusChunks-Worker-" + i);
            workers[i].setDaemon(true);
        }
    }

    @Override
    public void onActivate() {
        if (autoAnalyze.get()) {
            startAnalysis();
        }
    }

    @Override
    public void onDeactivate() {
        stopAnalysis();
    }

    private void startAnalysis() {
        if (!running.compareAndSet(false, true)) return;

        // Drain any stale queue
        workQueue.clear();

        // Seed queue with chunks around player
        if (mc.level != null && mc.player != null) {
            int radius = 64;
            ChunkPos center = new ChunkPos(mc.player.blockPosition().getX() >> 4, mc.player.blockPosition().getZ() >> 4);
            for (int cx = -radius; cx <= radius; cx++) {
                for (int cz = -radius; cz <= radius; cz++) {
                    workQueue.offer(new ChunkPos(center.x() + cx, center.z() + cz));
                }
            }
        }

        for (Thread t : workers) t.start();
    }

    private void stopAnalysis() {
        if (!running.compareAndSet(true, false)) return;

        // Wake workers
        for (int i = 0; i < workers.length; i++) workQueue.offer(null);
        for (Thread t : workers) {
            try { t.join(1000); } catch (InterruptedException ignored) {}
        }
        workQueue.clear();
    }

    private void workerLoop() {
        LevelKindSource source = LevelKindSource.current();
        int flags = SusChunkAnalyzer.ALL_FLAGS;
        int depth = analysisMode.get() == Mode.Fast ? 0 : analysisMode.get() == Mode.Balanced ? 1 : 2;

        while (running.get()) {
            ChunkPos pos;
            try {
                pos = workQueue.poll(500, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                break;
            }
            if (pos == null) continue;
            if (!running.get()) break;
            if (source == null || !source.isLoaded(pos.x(), pos.z())) continue;

            SusResult result = SusChunkAnalyzer.analyze(source, pos.x(), pos.z(), depth, flags);
            if (result.score() >= suspicionThreshold.get()) {
                SusChunkData existing = chunkDatabase.get(pos);
                if (existing == null) {
                    existing = new SusChunkData(pos);
                    chunkDatabase.put(pos, existing);
                }
                for (SuspicionClass type : result.types()) {
                    Object val = result.metadata().get(type.name());
                    float amount = val instanceof Number ? ((Number) val).floatValue() : 0.1f;
                    existing.addSuspicion(type, amount);
                }
                existing.lastAnalyzed = System.currentTimeMillis();
                existing.analysisCount++;
            }

            // Limit database size
            int max = maxDatabaseSize.get();
            if (chunkDatabase.size() > max) {
                List<Map.Entry<ChunkPos, SusChunkData>> entries = new ArrayList<>(chunkDatabase.entrySet());
                entries.sort((a, b) -> Float.compare(a.getValue().getSuspicionScore(), b.getValue().getSuspicionScore()));
                int toRemove = entries.size() - max;
                for (int i = 0; i < toRemove; i++) chunkDatabase.remove(entries.get(i).getKey());
            }
        }
    }

    public void analyzeChunk(ChunkPos chunkPos) {
        if (!running.get()) return;
        workQueue.offer(chunkPos);
    }

    public SusChunkData getChunkData(ChunkPos chunkPos) {
        return chunkDatabase.get(chunkPos);
    }

    public Collection<SusChunkData> getAllSuspiciousChunks() {
        return chunkDatabase.values();
    }

    public List<SusChunkData> getTopSuspicious(int limit) {
        List<SusChunkData> sorted = new ArrayList<>(chunkDatabase.values());
        sorted.sort((a, b) -> Float.compare(b.getSuspicionScore(), a.getSuspicionScore()));
        return sorted.subList(0, Math.min(limit, sorted.size()));
    }

    public enum Mode {
        Fast("Fast", "Quick surface-level analysis"),
        Balanced("Balanced", "Full block scan + pattern detection"),
        Deep("Deep", "Deep analysis including NBT data and history");

        private final String name;
        private final String description;

        Mode(String name, String description) {
            this.name = name;
            this.description = description;
        }

        @Override
        public String toString() {
            return name;
        }

        public String getDescription() {
            return description;
        }
    }

    public static class SusChunkData {
        public final ChunkPos chunkPos;
        public float suspicionScore;
        public final Set<SuspicionClass> suspicionTypes = EnumSet.noneOf(SuspicionClass.class);
        public long lastAnalyzed;
        public int analysisCount;
        public final Map<String, Object> metadata = new HashMap<>();

        public SusChunkData(ChunkPos chunkPos) {
            this.chunkPos = chunkPos;
            this.suspicionScore = 0;
            this.lastAnalyzed = System.currentTimeMillis();
        }

        public ChunkPos getChunkPos() {
            return chunkPos;
        }

        public void addSuspicion(SuspicionClass type, float amount) {
            suspicionTypes.add(type);
            suspicionScore = Math.min(1.0f, suspicionScore + amount);
            lastAnalyzed = System.currentTimeMillis();
        }

        public float getSuspicionScore() {
            return suspicionScore;
        }
    }
}