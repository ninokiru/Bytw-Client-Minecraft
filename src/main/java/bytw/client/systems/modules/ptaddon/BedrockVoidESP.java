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
 * Bedrock Void ESP - Detects and renders void areas accessible through bedrock.
 * Useful for finding ways to break bedrock and access the void.
 */
public class BedrockVoidESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgDetection = settings.createGroup("Detection");
    private final SettingGroup sgRender = settings.createGroup("Render");

    // General
    private final Setting<Boolean> autoScan = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-scan")
        .description("Automatically scan for void access points.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Dimension> targetDimension = sgGeneral.add(new EnumSetting.Builder<Dimension>()
        .name("dimension")
        .description("Which dimension to scan for void access.")
        .defaultValue(Dimension.OVERWORLD)
        .build()
    );

    // Detection
    private final Setting<Integer> scanRadius = sgDetection.add(new IntSetting.Builder()
        .name("scan-radius")
        .description("Radius around player to scan (chunks).")
        .defaultValue(24)
        .min(4)
        .sliderMax(64)
        .build()
    );

    private final Setting<Integer> maxVoidDepth = sgDetection.add(new IntSetting.Builder()
        .name("max-void-depth")
        .description("Maximum depth below bedrock to check for void.")
        .defaultValue(10)
        .min(1)
        .sliderMax(50)
        .build()
    );

    private final Setting<Boolean> detectDirectAccess = sgDetection.add(new BoolSetting.Builder()
        .name("direct-access")
        .description("Detect direct bedrock holes to void.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectBreakablePaths = sgDetection.add(new BoolSetting.Builder()
        .name("breakable-paths")
        .description("Detect paths that can be broken to reach void (pistons, etc.)")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectEndPortalVoids = sgDetection.add(new BoolSetting.Builder()
        .name("end-portal-voids")
        .description("Detect void access via end portals.")
        .defaultValue(false)
        .build()
    );

    // Render
    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render")
        .description("Render void access points.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render void access points.")
        .defaultValue(ShapeMode.Lines)
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> directAccessColor = sgRender.add(new ColorSetting.Builder()
        .name("direct-access-color")
        .description("Color for direct bedrock holes to void.")
        .defaultValue(new SettingColor(255, 0, 255, 150))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> breakablePathColor = sgRender.add(new ColorSetting.Builder()
        .name("breakable-path-color")
        .description("Color for breakable paths to void.")
        .defaultValue(new SettingColor(255, 165, 0, 120))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> endPortalColor = sgRender.add(new ColorSetting.Builder()
        .name("end-portal-color")
        .description("Color for end portal void access.")
        .defaultValue(new SettingColor(148, 0, 211, 150))
        .visible(render::get)
        .build()
    );

    private final Setting<Double> lineWidth = sgRender.add(new DoubleSetting.Builder()
        .name("line-width")
        .description("Width of rendered lines.")
        .defaultValue(2.0)
        .min(0.5)
        .sliderMax(5)
        .visible(render::get)
        .build()
    );

    // Internal
    private final Map<ChunkPos, List<VoidAccess>> voidAccessCache = new ConcurrentHashMap<>();

    public BedrockVoidESP() {
        super(Categories.Render, "bedrock-void-esp", "Detects and renders void access points through bedrock.");
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!autoScan.get() || mc.level == null || mc.player == null) return;

        Dimension dim = targetDimension.get();
        if (dim == Dimension.OVERWORLD && mc.level.dimension() != Level.OVERWORLD) return;
        if (dim == Dimension.NETHER && mc.level.dimension() != Level.NETHER) return;
        if (dim == Dimension.END && mc.level.dimension() != Level.END) return;
        // ALL allows any dimension

        if (voidAccessCache.size() > 1000) return;

        LevelKindSource source = LevelKindSource.current();
        if (source == null) return;

        int radius = scanRadius.get();
        ChunkPos center = new ChunkPos(mc.player.blockPosition().getX() >> 4, mc.player.blockPosition().getZ() >> 4);
        int maxDepth = maxVoidDepth.get();

        for (int cx = -radius; cx <= radius; cx++) {
            for (int cz = -radius; cz <= radius; cz++) {
                ChunkPos pos = new ChunkPos(center.x() + cx, center.z() + cz);
                if (!source.isLoaded(pos.x(), pos.z())) continue;

                List<BedrockScanner.VoidAccess> accesses = BedrockScanner.scanVoidAccess(source, pos.x(), pos.z(),
                    maxDepth, detectDirectAccess.get(), detectBreakablePaths.get(), detectEndPortalVoids.get());
                for (BedrockScanner.VoidAccess a : accesses) addAccess(pos, toAccess(a));
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get()) return;

        for (List<VoidAccess> accesses : voidAccessCache.values()) {
            for (VoidAccess access : accesses) {
                renderAccess(event, access);
            }
        }
    }

    private VoidAccess toAccess(BedrockScanner.VoidAccess a) {
        IntPos p = a.pos();
        BlockPos bp = new BlockPos(p.x(), p.y(), p.z());
        AccessType type = switch (a.kind()) {
            case DIRECT_HOLE -> AccessType.DIRECT_HOLE;
            case BREAKABLE_PATH -> AccessType.BREAKABLE_PATH;
            case END_PORTAL -> AccessType.END_PORTAL;
        };
        return new VoidAccess(bp, type, a.depth(), a.method());
    }

    private void renderAccess(Render3DEvent event, VoidAccess access) {
        SettingColor color = getColorForAccess(access);
        
        switch (access.type) {
            case DIRECT_HOLE -> {
                // Render line from bedrock to void using a thin box instead
                double x = access.pos.getX();
                double y = access.pos.getY();
                double z = access.pos.getZ();
                double size = 0.05;
                
                AABB box = new AABB(x, y, z, x + size, y - access.depth, z + size);
                event.renderer.box(box, color, color, shapeMode.get(), 0);
            }
            case BREAKABLE_PATH -> {
                // Render path to void
                // Implementation would render the path
            }
            case END_PORTAL -> {
                // Render end portal frame
                double x = access.pos.getX();
                double y = access.pos.getY();
                double z = access.pos.getZ();
                
                AABB box = new AABB(x, y, z, x + 1, y + 1, z + 1);
                event.renderer.box(box, color, color, shapeMode.get(), 0);
            }
        }
    }

    private SettingColor getColorForAccess(VoidAccess access) {
        return switch (access.type) {
            case DIRECT_HOLE -> directAccessColor.get();
            case BREAKABLE_PATH -> breakablePathColor.get();
            case END_PORTAL -> endPortalColor.get();
        };
    }

    public void addAccess(ChunkPos chunk, VoidAccess access) {
        voidAccessCache.computeIfAbsent(chunk, k -> new ArrayList<>()).add(access);
    }

    public enum Dimension {
        OVERWORLD("Overworld", "Scan Overworld bedrock ceiling/floor"),
        NETHER("Nether", "Scan Nether bedrock ceiling/floor"),
        END("End", "Scan End bedrock"),
        ALL("All", "Scan all dimensions");

        private final String name;
        private final String description;

        Dimension(String name, String description) {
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

    public enum AccessType {
        DIRECT_HOLE("Direct Hole", "Direct bedrock hole to void"),
        BREAKABLE_PATH("Breakable Path", "Path that can be broken to reach void"),
        END_PORTAL("End Portal", "Void access via end portal");

        private final String name;
        private final String description;

        AccessType(String name, String description) {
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

    public static class VoidAccess {
        public final BlockPos pos;
        public final AccessType type;
        public final int depth;
        public final String method; // How to break (piston, tnt, wither, etc.)

        public VoidAccess(BlockPos pos, AccessType type, int depth, String method) {
            this.pos = pos;
            this.type = type;
            this.depth = depth;
            this.method = method;
        }
    }
}