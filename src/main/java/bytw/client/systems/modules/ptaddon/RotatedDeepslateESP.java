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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rotated Deepslate ESP - Detects deepslate blocks with rotated variants
 * which can indicate player-placed deepslate (bases, builds, etc.)
 * since naturally generated deepslate is never rotated.
 */
public class RotatedDeepslateESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgDetection = settings.createGroup("Detection");
    private final SettingGroup sgRender = settings.createGroup("Render");

    // General
    private final Setting<Boolean> autoScan = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-scan")
        .description("Automatically scan for rotated deepslate.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> onlyNaturalDeepslate = sgGeneral.add(new BoolSetting.Builder()
        .name("only-natural-deepslate")
        .description("Only scan naturally generated deepslate areas (Y < 0).")
        .defaultValue(true)
        .build()
    );

    // Detection
    private final Setting<Integer> scanRadius = sgDetection.add(new IntSetting.Builder()
        .name("scan-radius")
        .description("Radius around player to scan (chunks).")
        .defaultValue(32)
        .min(4)
        .sliderMax(64)
        .build()
    );

    private final Setting<Boolean> detectRotated = sgDetection.add(new BoolSetting.Builder()
        .name("detect-rotated")
        .description("Detect rotated deepslate variants.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectMirrored = sgDetection.add(new BoolSetting.Builder()
        .name("detect-mirrored")
        .description("Detect mirrored deepslate variants.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectMixed = sgDetection.add(new BoolSetting.Builder()
        .name("detect-mixed")
        .description("Detect mixed rotated/mirrored patterns.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> minClusterSize = sgDetection.add(new IntSetting.Builder()
        .name("min-cluster-size")
        .description("Minimum cluster size to flag as suspicious.")
        .defaultValue(3)
        .min(1)
        .sliderMax(20)
        .build()
    );

    private final Setting<Boolean> ignorePlayerPlaced = sgDetection.add(new BoolSetting.Builder()
        .name("ignore-player-placed")
        .description("Ignore recently player-placed deepslate (requires tracking).")
        .defaultValue(false)
        .build()
    );

    // Render
    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render")
        .description("Render rotated deepslate clusters.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render rotated deepslate.")
        .defaultValue(ShapeMode.Lines)
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> rotatedColor = sgRender.add(new ColorSetting.Builder()
        .name("rotated-color")
        .description("Color for rotated deepslate.")
        .defaultValue(new SettingColor(255, 100, 0, 120))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> mirroredColor = sgRender.add(new ColorSetting.Builder()
        .name("mirrored-color")
        .description("Color for mirrored deepslate.")
        .defaultValue(new SettingColor(0, 200, 255, 120))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> clusterColor = sgRender.add(new ColorSetting.Builder()
        .name("cluster-color")
        .description("Color for clustered rotated deepslate (likely player build).")
        .defaultValue(new SettingColor(255, 0, 255, 150))
        .visible(render::get)
        .build()
    );

    private final Setting<Double> lineWidth = sgRender.add(new DoubleSetting.Builder()
        .name("line-width")
        .description("Width of rendered lines.")
        .defaultValue(2.0)
        .min(0.5)
        .sliderMax(4)
        .visible(render::get)
        .build()
    );

    // Internal
    private final Map<ChunkPos, List<DeepslateCluster>> clusterCache = new ConcurrentHashMap<>();

    public RotatedDeepslateESP() {
        super(Categories.Render, "rotated-deepslate-esp", "Detects rotated/mirrored deepslate indicating player builds.");
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!autoScan.get() || mc.level == null || mc.player == null) return;
        if (onlyNaturalDeepslate.get() && mc.level.dimension() != Level.OVERWORLD) return;
        if (clusterCache.size() > 1000) return;

        LevelKindSource source = LevelKindSource.current();
        if (source == null) return;

        int radius = scanRadius.get();
        ChunkPos center = new ChunkPos(mc.player.blockPosition().getX() >> 4, mc.player.blockPosition().getZ() >> 4);
        int minCluster = minClusterSize.get();

        for (int cx = -radius; cx <= radius; cx++) {
            for (int cz = -radius; cz <= radius; cz++) {
                ChunkPos pos = new ChunkPos(center.x() + cx, center.z() + cz);
                if (!source.isLoaded(pos.x(), pos.z())) continue;

                List<DeepslateScanner.Cluster> clusters = DeepslateScanner.scan(source, pos.x(), pos.z(), minCluster);
                for (DeepslateScanner.Cluster c : clusters) addCluster(pos, toCluster(c));
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get()) return;

        for (List<DeepslateCluster> clusters : clusterCache.values()) {
            for (DeepslateCluster cluster : clusters) {
                renderCluster(event, cluster);
            }
        }
    }

    private DeepslateCluster toCluster(DeepslateScanner.Cluster c) {
        DeepslateCluster out = new DeepslateCluster();
        for (IntPos p : c.blocks()) {
            out.blocks.add(new BlockPos(p.x(), p.y(), p.z()));
        }
        out.minX = c.minX(); out.minY = c.minY(); out.minZ = c.minZ();
        out.maxX = c.maxX(); out.maxY = c.maxY(); out.maxZ = c.maxZ();
        out.hasRotated = c.hasRotated(); out.hasMirrored = c.hasMirrored();
        out.isCluster = c.isCluster();
        return out;
    }

    private void renderCluster(Render3DEvent event, DeepslateCluster cluster) {
        SettingColor color = getColorForCluster(cluster);
        
        if (cluster.isCluster) {
            // Render bounding box for cluster
            double x = cluster.minX;
            double y = cluster.minY;
            double z = cluster.minZ;
            double w = cluster.maxX - cluster.minX + 1;
            double h = cluster.maxY - cluster.minY + 1;
            double d = cluster.maxZ - cluster.minZ + 1;
            
            AABB box = new AABB(x, y, z, x + w, y + h, z + d);
            event.renderer.box(box, color, color, shapeMode.get(), 0);
        } else {
            // Render individual blocks
            for (BlockPos pos : cluster.blocks) {
                double x = pos.getX();
                double y = pos.getY();
                double z = pos.getZ();
                
                AABB box = new AABB(x, y, z, x + 1, y + 1, z + 1);
                event.renderer.box(box, color, color, shapeMode.get(), 0);
            }
        }
    }

    private SettingColor getColorForCluster(DeepslateCluster cluster) {
        if (cluster.isCluster) return clusterColor.get();
        if (cluster.hasMirrored) return mirroredColor.get();
        return rotatedColor.get();
    }

    public void addCluster(ChunkPos chunk, DeepslateCluster cluster) {
        clusterCache.computeIfAbsent(chunk, k -> new ArrayList<>()).add(cluster);
    }

    public static class DeepslateCluster {
        public final List<BlockPos> blocks = new ArrayList<>();
        public int minX, minY, minZ;
        public int maxX, maxY, maxZ;
        public boolean hasRotated;
        public boolean hasMirrored;
        public boolean isCluster;
        public final Map<RotationType, Integer> rotationCounts = new EnumMap<>(RotationType.class);

        public DeepslateCluster() {
            this.minX = Integer.MAX_VALUE;
            this.minY = Integer.MAX_VALUE;
            this.minZ = Integer.MAX_VALUE;
            this.maxX = Integer.MIN_VALUE;
            this.maxY = Integer.MIN_VALUE;
            this.maxZ = Integer.MIN_VALUE;
            
            for (RotationType rt : RotationType.values()) {
                rotationCounts.put(rt, 0);
            }
        }

        public void addBlock(BlockPos pos, RotationType rotation) {
            blocks.add(pos);
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
            
            rotationCounts.merge(rotation, 1, Integer::sum);
            
            if (rotation == RotationType.ROTATED) hasRotated = true;
            if (rotation == RotationType.MIRRORED) hasMirrored = true;
            
            isCluster = blocks.size() >= 3;
        }
    }

    public enum RotationType {
        NONE("None", "Normal orientation"),
        ROTATED("Rotated", "Rotated variant (N-S or E-W swapped)"),
        MIRRORED("Mirrored", "Mirrored variant"),
        ROTATED_MIRRORED("Rotated+Mirrored", "Both rotated and mirrored");

        private final String name;
        private final String description;

        RotationType(String name, String description) {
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
}