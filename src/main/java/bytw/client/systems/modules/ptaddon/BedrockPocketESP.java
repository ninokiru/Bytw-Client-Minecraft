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
 * Bedrock Pocket ESP - Detects and renders bedrock pockets (holes in bedrock)
 * that can be used for breaking bedrock or finding void access.
 */
public class BedrockPocketESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgDetection = settings.createGroup("Detection");
    private final SettingGroup sgRender = settings.createGroup("Render");

    // General
    private final Setting<Boolean> autoScan = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-scan")
        .description("Automatically scan for bedrock pockets.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> onlyInOverworld = sgGeneral.add(new BoolSetting.Builder()
        .name("only-overworld")
        .description("Only scan in Overworld (where bedrock ceiling exists).")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> onlyAtCeiling = sgGeneral.add(new BoolSetting.Builder()
        .name("only-at-ceiling")
        .description("Only detect pockets at world height limit (Y=255/319).")
        .defaultValue(true)
        .build()
    );

    // Detection
    private final Setting<Integer> scanRadius = sgDetection.add(new IntSetting.Builder()
        .name("scan-radius")
        .description("Radius around player to scan (chunks).")
        .defaultValue(16)
        .min(4)
        .sliderMax(64)
        .build()
    );

    private final Setting<Integer> minPocketSize = sgDetection.add(new IntSetting.Builder()
        .name("min-pocket-size")
        .description("Minimum pocket size to detect (blocks).")
        .defaultValue(1)
        .min(1)
        .sliderMax(10)
        .build()
    );

    private final Setting<Integer> maxPocketSize = sgDetection.add(new IntSetting.Builder()
        .name("max-pocket-size")
        .description("Maximum pocket size to consider.")
        .defaultValue(50)
        .min(1)
        .sliderMax(200)
        .build()
    );

    private final Setting<Boolean> detectThinBedrock = sgDetection.add(new BoolSetting.Builder()
        .name("detect-thin-bedrock")
        .description("Detect areas where bedrock is only 1-2 layers thick.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectNaturalHoles = sgDetection.add(new BoolSetting.Builder()
        .name("detect-natural-holes")
        .description("Detect naturally generated bedrock holes.")
        .defaultValue(true)
        .build()
    );

    // Render
    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render")
        .description("Render bedrock pockets.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render pockets.")
        .defaultValue(ShapeMode.Both)
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> pocketColor = sgRender.add(new ColorSetting.Builder()
        .name("pocket-color")
        .description("Color for detected bedrock pockets.")
        .defaultValue(new SettingColor(0, 255, 255, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> thinBedrockColor = sgRender.add(new ColorSetting.Builder()
        .name("thin-bedrock-color")
        .description("Color for thin bedrock areas.")
        .defaultValue(new SettingColor(255, 255, 0, 80))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> holeColor = sgRender.add(new ColorSetting.Builder()
        .name("hole-color")
        .description("Color for natural bedrock holes.")
        .defaultValue(new SettingColor(255, 0, 255, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<Double> renderHeight = sgRender.add(new DoubleSetting.Builder()
        .name("render-height")
        .description("Height of rendered pocket boxes.")
        .defaultValue(3.0)
        .min(0.5)
        .sliderMax(20)
        .visible(render::get)
        .build()
    );

    // Internal
    private final Map<ChunkPos, List<BedrockPocket>> pocketCache = new ConcurrentHashMap<>();

    public BedrockPocketESP() {
        super(Categories.Render, "bedrock-pocket-esp", "Detects and renders bedrock pockets and holes for void access.");
    }

    @Override
    public void onActivate() {
        // initial scan triggered on first tick
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!autoScan.get() || mc.level == null || mc.player == null) return;
        if (onlyInOverworld.get() && mc.level.dimension() != Level.OVERWORLD) return;
        if (pocketCache.size() > 1000) return; // throttle

        LevelKindSource source = LevelKindSource.current();
        if (source == null) return;

        int radius = scanRadius.get();
        ChunkPos center = new ChunkPos(mc.player.blockPosition().getX() >> 4, mc.player.blockPosition().getZ() >> 4);
        int minSize = minPocketSize.get();
        int maxSize = maxPocketSize.get();

        for (int cx = -radius; cx <= radius; cx++) {
            for (int cz = -radius; cz <= radius; cz++) {
                ChunkPos pos = new ChunkPos(center.x() + cx, center.z() + cz);
                if (!source.isLoaded(pos.x(), pos.z())) continue;

                List<BedrockScanner.Pocket> pockets = BedrockScanner.scanPockets(source, pos.x(), pos.z(),
                    minSize, maxSize, detectThinBedrock.get(), detectNaturalHoles.get());
                for (BedrockScanner.Pocket p : pockets) addPocket(pos, toPocket(p));
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get()) return;

        for (List<BedrockPocket> pockets : pocketCache.values()) {
            for (BedrockPocket pocket : pockets) {
                renderPocket(event, pocket);
            }
        }
    }

    private BedrockPocket toPocket(BedrockScanner.Pocket p) {
        BedrockPocket.PocketType type = BedrockPocket.PocketType.CEILING_POCKET;
        switch (p.kind()) {
            case CEILING_POCKET -> type = BedrockPocket.PocketType.CEILING_POCKET;
            case FLOOR_POCKET -> type = BedrockPocket.PocketType.FLOOR_POCKET;
            case THIN_LAYER -> type = BedrockPocket.PocketType.THIN_LAYER;
            case NATURAL_HOLE -> type = BedrockPocket.PocketType.NATURAL_HOLE;
        }
        return new BedrockPocket(p.minX(), p.minY(), p.minZ(), p.maxX(), p.maxY(), p.maxZ(),
            p.kind() == BedrockScanner.PocketKind.THIN_LAYER,
            p.kind() == BedrockScanner.PocketKind.NATURAL_HOLE,
            type);
    }

    private void renderPocket(Render3DEvent event, BedrockPocket pocket) {
        double x = pocket.minX;
        double y = pocket.minY;
        double z = pocket.minZ;
        double w = pocket.maxX - pocket.minX + 1;
        double h = pocket.maxY - pocket.minY + 1;
        double d = pocket.maxZ - pocket.minZ + 1;
        
        AABB box = new AABB(x, y, z, x + w, y + h, z + d);
        SettingColor color = getColorForPocket(pocket);
        
        event.renderer.box(box, color, color, shapeMode.get(), 0);
    }

    private SettingColor getColorForPocket(BedrockPocket pocket) {
        if (pocket.isNaturalHole) return holeColor.get();
        if (pocket.isThinBedrock) return thinBedrockColor.get();
        return pocketColor.get();
    }

    public void addPocket(ChunkPos chunk, BedrockPocket pocket) {
        pocketCache.computeIfAbsent(chunk, k -> new ArrayList<>()).add(pocket);
    }

    public static class BedrockPocket {
        public final int minX, minY, minZ;
        public final int maxX, maxY, maxZ;
        public final int size;
        public final boolean isThinBedrock;
        public final boolean isNaturalHole;
        public final PocketType type;

        public BedrockPocket(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, 
                           boolean isThinBedrock, boolean isNaturalHole, PocketType type) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.size = (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
            this.isThinBedrock = isThinBedrock;
            this.isNaturalHole = isNaturalHole;
            this.type = type;
        }

        public enum PocketType {
            CEILING_POCKET("Ceiling Pocket", "Pocket in bedrock ceiling"),
            FLOOR_POCKET("Floor Pocket", "Pocket in bedrock floor"),
            THIN_LAYER("Thin Layer", "Area where bedrock is 1-2 layers thick"),
            NATURAL_HOLE("Natural Hole", "Naturally generated bedrock hole");

            private final String name;
            private final String description;

            PocketType(String name, String description) {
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
}