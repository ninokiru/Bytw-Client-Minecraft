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
 * PT Netherite Finder - Specialized finder for Ancient Debris and Netherite.
 * Uses chunk caching and smart scanning to locate Ancient Debris efficiently.
 */
public class PTNetheriteFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgScan = settings.createGroup("Scan Settings");
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgYLevel = settings.createGroup("Y-Level Optimization");

    // General
    private final Setting<Boolean> autoScan = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-scan")
        .description("Automatically scan for Ancient Debris in Nether.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> onlyInNether = sgGeneral.add(new BoolSetting.Builder()
        .name("only-in-nether")
        .description("Only scan when in Nether dimension.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> trackChunkCache = sgGeneral.add(new BoolSetting.Builder()
        .name("track-chunk-cache")
        .description("Remember scanned chunks across sessions.")
        .defaultValue(true)
        .build()
    );

    // Scan
    private final Setting<Integer> scanRadius = sgScan.add(new IntSetting.Builder()
        .name("scan-radius")
        .description("Radius around player to scan (chunks).")
        .defaultValue(32)
        .min(4)
        .sliderMax(64)
        .build()
    );

    private final Setting<Integer> scanInterval = sgScan.add(new IntSetting.Builder()
        .name("scan-interval")
        .description("Ticks between scans.")
        .defaultValue(40)
        .min(1)
        .sliderMax(200)
        .build()
    );

    private final Setting<Boolean> smartScan = sgScan.add(new BoolSetting.Builder()
        .name("smart-scan")
        .description("Prioritize chunks at optimal Y-levels.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> scanExposed = sgScan.add(new BoolSetting.Builder()
        .name("scan-exposed")
        .description("Only scan exposed Ancient Debris (air/lava adjacent).")
        .defaultValue(false)
        .build()
    );

    // Y-Level Optimization
    private final Setting<Integer> minY = sgYLevel.add(new IntSetting.Builder()
        .name("min-y")
        .description("Minimum Y level to scan.")
        .defaultValue(8)
        .min(0)
        .sliderMax(120)
        .build()
    );

    private final Setting<Integer> maxY = sgYLevel.add(new IntSetting.Builder()
        .name("max-y")
        .description("Maximum Y level to scan.")
        .defaultValue(22)
        .min(0)
        .sliderMax(120)
        .build()
    );

    private final Setting<Boolean> prioritizeY15 = sgYLevel.add(new BoolSetting.Builder()
        .name("prioritize-y15")
        .description("Prioritize Y=15 (optimal Ancient Debris level).")
        .defaultValue(true)
        .build()
    );

    // Render
    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render")
        .description("Render Ancient Debris locations.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render Ancient Debris.")
        .defaultValue(ShapeMode.Both)
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> ancientDebrisColor = sgRender.add(new ColorSetting.Builder()
        .name("ancient-debris-color")
        .description("Color for Ancient Debris.")
        .defaultValue(new SettingColor(139, 69, 19, 150))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> netheriteScrapColor = sgRender.add(new ColorSetting.Builder()
        .name("netherite-scrap-color")
        .description("Color for Netherite Scrap in containers.")
        .defaultValue(new SettingColor(192, 192, 192, 150))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> netheriteIngotColor = sgRender.add(new ColorSetting.Builder()
        .name("netherite-ingot-color")
        .description("Color for Netherite Ingots in containers.")
        .defaultValue(new SettingColor(139, 69, 19, 200))
        .visible(render::get)
        .build()
    );

    private final Setting<Double> renderSize = sgRender.add(new DoubleSetting.Builder()
        .name("render-size")
        .description("Size of rendered markers.")
        .defaultValue(0.5)
        .min(0.1)
        .sliderMax(2)
        .visible(render::get)
        .build()
    );

    // Internal
    private final Map<ChunkPos, List<BlockPos>> debrisCache = new ConcurrentHashMap<>();
    private final Set<ChunkPos> scannedChunks = ConcurrentHashMap.newKeySet();
    private int scanTick = 0;

    public PTNetheriteFinder() {
        super(Categories.World, "pt-netherite-finder", "Specialized finder for Ancient Debris and Netherite items.");
    }

    @Override
    public void onActivate() {
        scanTick = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!autoScan.get()) return;
        if (onlyInNether.get() && mc.level.dimension() != Level.NETHER) return;
        
        scanTick++;
        if (scanTick >= scanInterval.get()) {
            scanTick = 0;
            scanForDebris();
        }
    }

    private void scanForDebris() {
        if (mc.level == null || mc.player == null) return;
        if (onlyInNether.get() && mc.level.dimension() != Level.NETHER) return;

        LevelKindSource source = LevelKindSource.current();
        if (source == null) return;

        int radius = scanRadius.get();
        ChunkPos center = new ChunkPos(mc.player.blockPosition().getX() >> 4, mc.player.blockPosition().getZ() >> 4);
        int minY = this.minY.get();
        int maxY = this.maxY.get();

        for (int cx = -radius; cx <= radius; cx++) {
            for (int cz = -radius; cz <= radius; cz++) {
                ChunkPos pos = new ChunkPos(center.x() + cx, center.z() + cz);
                if (!source.isLoaded(pos.x(), pos.z())) continue;
                if (trackChunkCache.get() && isChunkScanned(pos)) continue;

                List<IntPos> hits = NetheriteScanner.scan(source, pos.x(), pos.z(), minY, maxY, scanExposed.get());
                for (IntPos hit : hits) addFoundDebris(new BlockPos(hit.x(), hit.y(), hit.z()));
                if (trackChunkCache.get()) addScannedChunk(pos);
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get()) return;
        
        for (List<BlockPos> positions : debrisCache.values()) {
            for (BlockPos pos : positions) {
                renderDebris(event, pos);
            }
        }
    }

    private void renderDebris(Render3DEvent event, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        double size = renderSize.get();
        
        AABB box = new AABB(x - size, y - size, z - size, x + size, y + size, z + size);
        event.renderer.box(box, ancientDebrisColor.get(), ancientDebrisColor.get(), shapeMode.get(), 0);
    }

    public void addFoundDebris(BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
        debrisCache.computeIfAbsent(chunk, k -> new ArrayList<>()).add(pos);
    }

    public void addScannedChunk(ChunkPos chunk) {
        scannedChunks.add(chunk);
    }

    public boolean isChunkScanned(ChunkPos chunk) {
        return scannedChunks.contains(chunk);
    }

    public Collection<BlockPos> getAllDebris() {
        List<BlockPos> all = new ArrayList<>();
        for (List<BlockPos> list : debrisCache.values()) {
            all.addAll(list);
        }
        return all;
    }
}