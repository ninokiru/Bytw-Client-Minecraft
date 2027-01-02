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
import net.minecraft.world.phys.AABB;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chunk Finder V2 - Advanced chunk scanning and classification.
 * Finds and classifies chunks by type: base, farm, spawner, storage, etc.
 */
public class ChunkFinderV2 extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgScan = settings.createGroup("Scan Settings");
    private final SettingGroup sgClassify = settings.createGroup("Classification");
    private final SettingGroup sgRender = settings.createGroup("Render");

    // General
    private final Setting<Boolean> continuousScan = sgGeneral.add(new BoolSetting.Builder()
        .name("continuous-scan")
        .description("Continuously scan chunks around player.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> scanInterval = sgGeneral.add(new IntSetting.Builder()
        .name("scan-interval")
        .description("Ticks between chunk scans.")
        .defaultValue(20)
        .min(1)
        .sliderMax(100)
        .build()
    );

    // Scan
    private final Setting<Integer> scanRadius = sgScan.add(new IntSetting.Builder()
        .name("scan-radius")
        .description("Radius to scan around player (chunks).")
        .defaultValue(48)
        .min(8)
        .sliderMax(128)
        .build()
    );

    private final Setting<Boolean> scanNether = sgScan.add(new BoolSetting.Builder()
        .name("scan-nether")
        .description("Also scan Nether chunks.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> scanEnd = sgScan.add(new BoolSetting.Builder()
        .name("scan-end")
        .description("Also scan End chunks.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Priority> priority = sgScan.add(new EnumSetting.Builder<Priority>()
        .name("priority")
        .description("Which chunks to scan first.")
        .defaultValue(Priority.Nearby)
        .build()
    );

    // Classification
    private final Setting<Boolean> classifyBases = sgClassify.add(new BoolSetting.Builder()
        .name("classify-bases")
        .description("Identify and classify player bases.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> classifyFarms = sgClassify.add(new BoolSetting.Builder()
        .name("classify-farms")
        .description("Identify and classify farms.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> classifySpawners = sgClassify.add(new BoolSetting.Builder()
        .name("classify-spawners")
        .description("Identify mob spawners and farms.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> classifyStorage = sgClassify.add(new BoolSetting.Builder()
        .name("classify-storage")
        .description("Identify storage areas and vaults.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> classifyTraps = sgClassify.add(new BoolSetting.Builder()
        .name("classify-traps")
        .description("Identify trap chunks.")
        .defaultValue(false)
        .build()
    );

    // Render
    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render")
        .description("Render classified chunks.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render chunks.")
        .defaultValue(ShapeMode.Both)
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> baseColor = sgRender.add(new ColorSetting.Builder()
        .name("base-color")
        .description("Color for base chunks.")
        .defaultValue(new SettingColor(255, 100, 0, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> farmColor = sgRender.add(new ColorSetting.Builder()
        .name("farm-color")
        .description("Color for farm chunks.")
        .defaultValue(new SettingColor(0, 255, 100, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> spawnerColor = sgRender.add(new ColorSetting.Builder()
        .name("spawner-color")
        .description("Color for spawner chunks.")
        .defaultValue(new SettingColor(255, 0, 200, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> storageColor = sgRender.add(new ColorSetting.Builder()
        .name("storage-color")
        .description("Color for storage chunks.")
        .defaultValue(new SettingColor(100, 200, 255, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> unknownColor = sgRender.add(new ColorSetting.Builder()
        .name("unknown-color")
        .description("Color for unclassified chunks.")
        .defaultValue(new SettingColor(128, 128, 128, 50))
        .visible(render::get)
        .build()
    );

    private final Setting<Double> renderHeight = sgRender.add(new DoubleSetting.Builder()
        .name("render-height")
        .description("Height of rendered chunk boxes.")
        .defaultValue(3.0)
        .min(0.5)
        .sliderMax(20)
        .visible(render::get)
        .build()
    );

    // Internal
    private final Map<ChunkPos, ChunkClassification> chunkCache = new ConcurrentHashMap<>();
    private int scanTick = 0;

    public ChunkFinderV2() {
        super(Categories.World, "chunk-finder-v2", "Advanced chunk scanning and classification for bases, farms, and more.");
    }

    @Override
    public void onActivate() {
        scanTick = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!continuousScan.get()) return;

        scanTick++;
        if (scanTick >= scanInterval.get()) {
            scanTick = 0;
            scanSurroundingChunks();
        }
    }

    private void scanSurroundingChunks() {
        if (mc.level == null || mc.player == null) return;

        int radius = scanRadius.get();
        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition().getX() >> 4, mc.player.blockPosition().getZ() >> 4);

        // Collect chunks in the radius and score by priority
        List<ChunkPos> toScan = new ArrayList<>();
        for (int cx = -radius; cx <= radius; cx++) {
            for (int cz = -radius; cz <= radius; cz++) {
                ChunkPos pos = new ChunkPos(playerChunk.x() + cx, playerChunk.z() + cz);
                if (chunkCache.containsKey(pos)) continue;
                toScan.add(pos);
            }
        }

        // Order by priority
        Priority pr = priority.get();
        if (pr == Priority.Nearby) {
            toScan.sort(Comparator.comparingInt(p -> (p.x() - playerChunk.x()) * (p.x() - playerChunk.x())
                + (p.z() - playerChunk.z()) * (p.z() - playerChunk.z())));
        } else if (pr == Priority.Unscanned) {
            // already unscanned only
        } else if (pr == Priority.Suspicious) {
            // would need SignalAnalyzer data - skip for now
        } else if (pr == Priority.Random) {
            Collections.shuffle(toScan);
        }

        // Scan up to a budget per tick
        LevelKindSource source = LevelKindSource.current();
        if (source == null) return;

        int budget = Math.min(8, toScan.size());
        for (int i = 0; i < budget; i++) {
            ChunkPos pos = toScan.get(i);
            if (!source.isLoaded(pos.x(), pos.z())) continue;

            ChunkStats stats = ChunkScan.scan(source, pos.x(), pos.z(), true);
            Map<ChunkType, Float> scores = ChunkClassifier.score(stats);
            ChunkType primary = ChunkClassifier.primary(scores);
            float confidence = ChunkClassifier.confidence(scores);

            if (primary == ChunkType.UNKNOWN && confidence < ChunkClassifier.MIN_CONFIDENCE) continue;

            ChunkClassification cls = new ChunkClassification(pos);
            for (Map.Entry<ChunkType, Float> e : scores.entrySet()) {
                cls.addScore(e.getKey(), e.getValue());
            }
            cls.lastScanned = System.currentTimeMillis();
            cls.scanCount = 1;

            chunkCache.put(pos, cls);
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get() || mc.player == null) return;

        double maxDist = renderHeight.get() * 16; // radius in blocks
        double playerX = mc.player.getX();
        double playerZ = mc.player.getZ();

        for (Map.Entry<ChunkPos, ChunkClassification> entry : chunkCache.entrySet()) {
            ChunkPos pos = entry.getKey();
            double cx = (pos.getMinBlockX() + pos.getMaxBlockX()) * 0.5;
            double cz = (pos.getMinBlockZ() + pos.getMaxBlockZ()) * 0.5;
            double dx = cx - playerX;
            double dz = cz - playerZ;
            if (dx * dx + dz * dz > maxDist * maxDist) continue;

            renderChunk(event, pos, entry.getValue());
        }
    }

    private void renderChunk(Render3DEvent event, ChunkPos chunkPos, ChunkClassification classification) {
        double x = chunkPos.getMinBlockX();
        double z = chunkPos.getMinBlockZ();
        double y = mc.player.getY();
        double h = renderHeight.get();
        
        AABB box = new AABB(x, y, z, x + 16, y + h, z + 16);
        SettingColor color = getColorForClassification(classification);
        
        if (color != null) {
            event.renderer.box(box, color, color, shapeMode.get(), 0);
        }
    }

    private SettingColor getColorForClassification(ChunkClassification classification) {
        return switch (classification.getPrimaryType()) {
            case BASE -> baseColor.get();
            case FARM -> farmColor.get();
            case SPAWNER -> spawnerColor.get();
            case STORAGE -> storageColor.get();
            case TRAP -> new SettingColor(255, 0, 0, 100);
            default -> unknownColor.get();
        };
    }

    public enum Priority {
        Nearby("Nearby", "Scan chunks closest to player first"),
        Unscanned("Unscanned", "Prioritize chunks never scanned"),
        Suspicious("Suspicious", "Prioritize chunks flagged as suspicious"),
        Random("Random", "Random scan order");

        private final String name;
        private final String description;

        Priority(String name, String description) {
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

    public static class ChunkClassification {
        public final ChunkPos chunkPos;
        public final Map<ChunkType, Float> typeScores = new EnumMap<>(ChunkType.class);
        public long lastScanned;
        public int scanCount;

        public ChunkClassification(ChunkPos chunkPos) {
            this.chunkPos = chunkPos;
            this.lastScanned = System.currentTimeMillis();
        }

        public void addScore(ChunkType type, float score) {
            typeScores.merge(type, score, Float::sum);
        }

        public ChunkType getPrimaryType() {
            return typeScores.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(ChunkType.UNKNOWN);
        }

        public float getConfidence() {
            return typeScores.values().stream().max(Float::compareTo).orElse(0f);
        }
    }
}