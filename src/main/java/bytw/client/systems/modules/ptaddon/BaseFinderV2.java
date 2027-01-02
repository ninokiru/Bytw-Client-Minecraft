/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import bytw.client.BytwClient;
import bytw.client.events.render.Render3DEvent;
import bytw.client.events.world.TickEvent;
import bytw.client.renderer.ShapeMode;
import bytw.client.settings.*;
import bytw.client.systems.modules.Categories;
import bytw.client.systems.modules.Module;
import bytw.client.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.phys.AABB;

/**
 * PT Base Finder V2 - Advanced base detection using anomaly signal analysis.
 * 
 * Unlike traditional StashFinder which only looks for containers,
 * this analyzes multiple signal types:
 * - Heightmap modifications (building/terraforming traces)
 * - Section resends (chunk updates from player activity)
 * - Fluid boundaries (farms, drains, unnatural water/lava)
 * - Redstone boundaries (contraptions, doors, farms)
 * - Micro lag (entity processing, redstone ticks)
 * - Pure block updates (any block changes)
 */
public class BaseFinderV2 extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgSignals = settings.createGroup("Signal Weights");
    private final SettingGroup sgFilters = settings.createGroup("Filters");
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgScan = settings.createGroup("Scanner");

    // General
    private final Setting<Boolean> autoScan = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-scan")
        .description("Automatically scan chunks as they load.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showOnlyStrongest = sgGeneral.add(new BoolSetting.Builder()
        .name("show-only-strongest")
        .description("Only render the strongest anomaly per chunk.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> maxRenderDistance = sgGeneral.add(new IntSetting.Builder()
        .name("max-render-distance")
        .description("Maximum distance to render anomalies (chunks).")
        .defaultValue(64)
        .min(8)
        .sliderMax(256)
        .build()
    );

    // Signal Weights
    private final Setting<Double> weightHeightmap = sgSignals.add(new DoubleSetting.Builder()
        .name("heightmap-weight")
        .description("Weight for heightmap anomaly signals.")
        .defaultValue(1.0)
        .min(0)
        .sliderMax(5)
        .build()
    );

    private final Setting<Double> weightSectionResend = sgSignals.add(new DoubleSetting.Builder()
        .name("section-resend-weight")
        .description("Weight for chunk section resend signals.")
        .defaultValue(1.0)
        .min(0)
        .sliderMax(5)
        .build()
    );

    private final Setting<Double> weightFluidBoundary = sgSignals.add(new DoubleSetting.Builder()
        .name("fluid-boundary-weight")
        .description("Weight for fluid boundary signals.")
        .defaultValue(1.0)
        .min(0)
        .sliderMax(5)
        .build()
    );

    private final Setting<Double> weightRedstoneBoundary = sgSignals.add(new DoubleSetting.Builder()
        .name("redstone-boundary-weight")
        .description("Weight for redstone boundary signals.")
        .defaultValue(1.0)
        .min(0)
        .sliderMax(5)
        .build()
    );

    private final Setting<Double> weightMicroLag = sgSignals.add(new DoubleSetting.Builder()
        .name("micro-lag-weight")
        .description("Weight for micro-lag signals.")
        .defaultValue(1.0)
        .min(0)
        .sliderMax(5)
        .build()
    );

    private final Setting<Double> weightPureBlockUpdate = sgSignals.add(new DoubleSetting.Builder()
        .name("pure-block-update-weight")
        .description("Weight for pure block update signals.")
        .defaultValue(1.0)
        .min(0)
        .sliderMax(5)
        .build()
    );

    // Filters
    private final Setting<Double> minTotalStrength = sgFilters.add(new DoubleSetting.Builder()
        .name("min-total-strength")
        .description("Minimum total signal strength to consider an anomaly.")
        .defaultValue(0.3)
        .min(0)
        .sliderMax(2)
        .build()
    );

    private final Setting<Boolean> filterHeightmap = sgFilters.add(new BoolSetting.Builder()
        .name("filter-heightmap")
        .description("Include heightmap signals in results.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterSectionResend = sgFilters.add(new BoolSetting.Builder()
        .name("filter-section-resend")
        .description("Include section resend signals in results.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterFluidBoundary = sgFilters.add(new BoolSetting.Builder()
        .name("filter-fluid-boundary")
        .description("Include fluid boundary signals in results.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterRedstoneBoundary = sgFilters.add(new BoolSetting.Builder()
        .name("filter-redstone-boundary")
        .description("Include redstone boundary signals in results.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterMicroLag = sgFilters.add(new BoolSetting.Builder()
        .name("filter-micro-lag")
        .description("Include micro-lag signals in results.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> filterPureBlockUpdate = sgFilters.add(new BoolSetting.Builder()
        .name("filter-pure-block-update")
        .description("Include pure block update signals in results.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> filterContainerAccess = sgFilters.add(new BoolSetting.Builder()
        .name("filter-container-access")
        .description("Include container access signals in results.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterMobSpawner = sgFilters.add(new BoolSetting.Builder()
        .name("filter-mob-spawner")
        .description("Include mob spawner signals in results.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterFarmActivity = sgFilters.add(new BoolSetting.Builder()
        .name("filter-farm-activity")
        .description("Include farm activity signals in results.")
        .defaultValue(true)
        .build()
    );

    // Render
    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render")
        .description("Render anomaly markers in world.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render anomaly markers.")
        .defaultValue(ShapeMode.Both)
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> heightmapColor = sgRender.add(new ColorSetting.Builder()
        .name("heightmap-color")
        .description("Color for heightmap anomalies.")
        .defaultValue(new SettingColor(255, 100, 100, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> sectionResendColor = sgRender.add(new ColorSetting.Builder()
        .name("section-resend-color")
        .description("Color for section resend anomalies.")
        .defaultValue(new SettingColor(100, 255, 100, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> fluidBoundaryColor = sgRender.add(new ColorSetting.Builder()
        .name("fluid-boundary-color")
        .description("Color for fluid boundary anomalies.")
        .defaultValue(new SettingColor(100, 100, 255, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> redstoneBoundaryColor = sgRender.add(new ColorSetting.Builder()
        .name("redstone-boundary-color")
        .description("Color for redstone boundary anomalies.")
        .defaultValue(new SettingColor(255, 255, 100, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> microLagColor = sgRender.add(new ColorSetting.Builder()
        .name("micro-lag-color")
        .description("Color for micro-lag anomalies.")
        .defaultValue(new SettingColor(255, 100, 255, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> pureBlockUpdateColor = sgRender.add(new ColorSetting.Builder()
        .name("pure-block-update-color")
        .description("Color for pure block update anomalies.")
        .defaultValue(new SettingColor(100, 255, 255, 100))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> containerColor = sgRender.add(new ColorSetting.Builder()
        .name("container-color")
        .description("Color for container access anomalies.")
        .defaultValue(new SettingColor(255, 200, 50, 150))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> spawnerColor = sgRender.add(new ColorSetting.Builder()
        .name("spawner-color")
        .description("Color for mob spawner anomalies.")
        .defaultValue(new SettingColor(255, 50, 50, 150))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> farmColor = sgRender.add(new ColorSetting.Builder()
        .name("farm-color")
        .description("Color for farm activity anomalies.")
        .defaultValue(new SettingColor(50, 255, 50, 150))
        .visible(render::get)
        .build()
    );

    private final Setting<Double> renderHeight = sgRender.add(new DoubleSetting.Builder()
        .name("render-height")
        .description("Height of rendered anomaly boxes.")
        .defaultValue(2.0)
        .min(0.5)
        .sliderMax(10)
        .visible(render::get)
        .build()
    );

    // Scanner
    private final Setting<Boolean> scanOnJoin = sgScan.add(new BoolSetting.Builder()
        .name("scan-on-join")
        .description("Start scanning when joining a world.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> scanRadius = sgScan.add(new IntSetting.Builder()
        .name("scan-radius")
        .description("Radius around player to scan (chunks).")
        .defaultValue(32)
        .min(4)
        .sliderMax(128)
        .build()
    );

    private final Setting<Double> signalDecay = sgScan.add(new DoubleSetting.Builder()
        .name("signal-decay")
        .description("Signal decay per minute.")
        .defaultValue(0.05)
        .min(0)
        .sliderMax(0.5)
        .build()
    );

    private final Setting<Integer> maxSignalAge = sgScan.add(new IntSetting.Builder()
        .name("max-signal-age")
        .description("Maximum age of signals in minutes.")
        .defaultValue(60)
        .min(5)
        .sliderMax(300)
        .build()
    );

    // Internal
    private final SignalAnalyzer analyzer = new SignalAnalyzer();
    private boolean scanning = false;
    private boolean subscribed = false;

    public BaseFinderV2() {
        super(Categories.World, "base-finder-v2", "Advanced base detection using multi-signal anomaly analysis.");
    }

    @Override
    public void onActivate() {
        analyzer.clear();
        scanning = true;

        // Apply settings
        analyzer.setWeights(
            weightHeightmap.get().floatValue(),
            weightSectionResend.get().floatValue(),
            weightFluidBoundary.get().floatValue(),
            weightRedstoneBoundary.get().floatValue(),
            weightMicroLag.get().floatValue(),
            weightPureBlockUpdate.get().floatValue()
        );
        analyzer.setDecay(signalDecay.get().floatValue(), maxSignalAge.get());
        analyzer.setScanOnChunkLoad(autoScan.get());
        analyzer.setScanRadiusChunks(scanRadius.get());

        // The analyzer is not a Module: its event handlers only fire once the
        // module explicitly subscribes it. Guarded so a double activation can
        // never register it twice.
        if (!subscribed) {
            BytwClient.EVENT_BUS.subscribe(analyzer);
            subscribed = true;
        }
    }

    @Override
    public void onDeactivate() {
        scanning = false;
        if (subscribed) {
            BytwClient.EVENT_BUS.unsubscribe(analyzer);
            subscribed = false;
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!scanning) return;

        analyzer.decaySignals();
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get() || !scanning || mc.player == null) return;

        double maxDist = maxRenderDistance.get() * 16; // Convert chunks to blocks
        double playerX = mc.player.getX();
        double playerZ = mc.player.getZ();
        float minTotal = minTotalStrength.get().floatValue();

        for (SignalData data : analyzer.getAllSignals()) {
            if (data.getTotalSignal() < minTotal) continue;

            double dx = data.centerX() - playerX;
            double dz = data.centerZ() - playerZ;
            double dist = Math.sqrt(dx * dx + dz * dz);

            if (dist > maxDist) continue;

            renderSignalData(event, data);
        }
    }

    private void renderSignalData(Render3DEvent event, SignalData data) {
        double x = data.centerX();
        double z = data.centerZ();
        double y = mc.player.getY(); // Render at player height for visibility
        double h = renderHeight.get();

        // Find dominant signal type for color
        SignalType dominantType = data.dominant(this::isSignalEnabled, 0.0f);

        if (dominantType == null) return;
        
        SettingColor color = getColorForType(dominantType);
        if (color == null) return;
        
        // Render box at chunk center
        double size = 8.0; // Half chunk size
        AABB box = new AABB(
            x - size, y, z - size,
            x + size, y + h, z + size
        );
        
        event.renderer.box(box, color, color, shapeMode.get(), 0);
        
        // Render additional signal type indicators if not showing only strongest
        if (!showOnlyStrongest.get()) {
            for (SignalType type : SignalType.values()) {
                float strength = data.getSignal(type);
                if (strength > 0.1f && isSignalEnabled(type)) {
                    SettingColor typeColor = getColorForType(type);
                    if (typeColor != null) {
                        // Small indicator box
                        double offset = (type.ordinal() % 6) * 1.5;
                        AABB indicator = new AABB(
                            x - size + offset, y + h + 0.5, z - size,
                            x - size + offset + 1, y + h + 1.5, z - size + 1
                        );
                        event.renderer.box(indicator, typeColor, typeColor, shapeMode.get(), 0);
                    }
                }
            }
        }
    }

    private boolean isSignalEnabled(SignalType type) {
        return switch (type) {
            case HEIGHTMAP -> filterHeightmap.get();
            case SECTION_RESEND -> filterSectionResend.get();
            case FLUID_BOUNDARY -> filterFluidBoundary.get();
            case REDSTONE_BOUNDARY -> filterRedstoneBoundary.get();
            case MICRO_LAG -> filterMicroLag.get();
            case PURE_BLOCK_UPDATE -> filterPureBlockUpdate.get();
            case CONTAINER_ACCESS -> filterContainerAccess.get();
            case MOB_SPAWNER -> filterMobSpawner.get();
            case FARM_ACTIVITY -> filterFarmActivity.get();
            default -> true;
        };
    }

    private SettingColor getColorForType(SignalType type) {
        return switch (type) {
            case HEIGHTMAP -> heightmapColor.get();
            case SECTION_RESEND -> sectionResendColor.get();
            case FLUID_BOUNDARY -> fluidBoundaryColor.get();
            case REDSTONE_BOUNDARY -> redstoneBoundaryColor.get();
            case MICRO_LAG -> microLagColor.get();
            case PURE_BLOCK_UPDATE -> pureBlockUpdateColor.get();
            case CONTAINER_ACCESS -> containerColor.get();
            case MOB_SPAWNER -> spawnerColor.get();
            case FARM_ACTIVITY -> farmColor.get();
            default -> null;
        };
    }

    @Override
    public String getInfoString() {
        return "Chunks: " + analyzer.getTrackedChunkCount() + " | " + 
               (scanning ? "Scanning" : "Stopped");
    }

    public SignalAnalyzer getAnalyzer() {
        return analyzer;
    }

    public enum SignalCategory {
        STRUCTURAL("Structural", SignalType.HEIGHTMAP, SignalType.PURE_BLOCK_UPDATE),
        TECHNICAL("Technical", SignalType.SECTION_RESEND, SignalType.REDSTONE_BOUNDARY, SignalType.MICRO_LAG),
        ENVIRONMENTAL("Environmental", SignalType.FLUID_BOUNDARY),
        ACTIVITY("Activity", SignalType.CONTAINER_ACCESS, SignalType.MOB_SPAWNER, SignalType.FARM_ACTIVITY, SignalType.ENTITY_ACTIVITY);

        private final String name;
        private final SignalType[] types;

        SignalCategory(String name, SignalType... types) {
            this.name = name;
            this.types = types;
        }

        public String getName() { return name; }
        public SignalType[] getTypes() { return types; }
    }
}