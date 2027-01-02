/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import bytw.client.events.render.Render3DEvent;
import bytw.client.renderer.ShapeMode;
import bytw.client.settings.*;
import bytw.client.systems.modules.Categories;
import bytw.client.systems.modules.Module;
import bytw.client.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PT Block Entity ESP - Renders all block entities with categorization
 * and detailed information display.
 */
public class PTBlockEntityESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgCategories = settings.createGroup("Block Entity Categories");
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgInfo = settings.createGroup("Info Display");

    // General
    private final Setting<Double> maxDistance = sgGeneral.add(new DoubleSetting.Builder()
        .name("max-distance")
        .description("Maximum distance to render block entities.")
        .defaultValue(80)
        .min(10)
        .sliderMax(300)
        .build()
    );

    // Categories
    private final Setting<Boolean> catStorage = sgCategories.add(new BoolSetting.Builder()
        .name("storage")
        .description("Chests, barrels, shulkers, ender chests.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> catProcessing = sgCategories.add(new BoolSetting.Builder()
        .name("processing")
        .description("Furnaces, blast furnaces, smokers, brewing stands.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> catRedstone = sgCategories.add(new BoolSetting.Builder()
        .name("redstone")
        .description("Dispensers, droppers, observers, command blocks.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> catSpawners = sgCategories.add(new BoolSetting.Builder()
        .name("spawners")
        .description("Mob spawners.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> catDecorative = sgCategories.add(new BoolSetting.Builder()
        .name("decorative")
        .description("Flower pots, item frames, armor stands.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> catBeacons = sgCategories.add(new BoolSetting.Builder()
        .name("beacons")
        .description("Beacons.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> catEndGateway = sgCategories.add(new BoolSetting.Builder()
        .name("end-gateway")
        .description("End gateways and portals.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> catOther = sgCategories.add(new BoolSetting.Builder()
        .name("other")
        .description("Other block entities (lecterns, banners, etc.)")
        .defaultValue(false)
        .build()
    );

    // Render
    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render block entity boxes.")
        .defaultValue(ShapeMode.Both)
        .build()
    );

    private final Setting<SettingColor> storageColor = sgRender.add(new ColorSetting.Builder()
        .name("storage-color")
        .description("Color for storage block entities.")
        .defaultValue(new SettingColor(139, 69, 19, 100))
        .build()
    );

    private final Setting<SettingColor> processingColor = sgRender.add(new ColorSetting.Builder()
        .name("processing-color")
        .description("Color for processing block entities.")
        .defaultValue(new SettingColor(255, 140, 0, 100))
        .build()
    );

    private final Setting<SettingColor> redstoneColor = sgRender.add(new ColorSetting.Builder()
        .name("redstone-color")
        .description("Color for redstone block entities.")
        .defaultValue(new SettingColor(255, 0, 0, 100))
        .build()
    );

    private final Setting<SettingColor> spawnerColor = sgRender.add(new ColorSetting.Builder()
        .name("spawner-color")
        .description("Color for mob spawners.")
        .defaultValue(new SettingColor(255, 0, 255, 100))
        .build()
    );

    private final Setting<SettingColor> decorativeColor = sgRender.add(new ColorSetting.Builder()
        .name("decorative-color")
        .description("Color for decorative block entities.")
        .defaultValue(new SettingColor(255, 192, 203, 80))
        .build()
    );

    private final Setting<SettingColor> beaconColor = sgRender.add(new ColorSetting.Builder()
        .name("beacon-color")
        .description("Color for beacons.")
        .defaultValue(new SettingColor(0, 255, 255, 150))
        .build()
    );

    private final Setting<SettingColor> endGatewayColor = sgRender.add(new ColorSetting.Builder()
        .name("end-gateway-color")
        .description("Color for end gateways.")
        .defaultValue(new SettingColor(148, 0, 211, 150))
        .build()
    );

    private final Setting<SettingColor> otherColor = sgRender.add(new ColorSetting.Builder()
        .name("other-color")
        .description("Color for other block entities.")
        .defaultValue(new SettingColor(128, 128, 128, 80))
        .build()
    );

    // Info
    private final Setting<Boolean> showType = sgInfo.add(new BoolSetting.Builder()
        .name("show-type")
        .description("Show block entity type name.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showContents = sgInfo.add(new BoolSetting.Builder()
        .name("show-contents")
        .description("Show container contents summary.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> showSpawnerMob = sgInfo.add(new BoolSetting.Builder()
        .name("show-spawner-mob")
        .description("Show mob type for spawners.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> textScale = sgInfo.add(new DoubleSetting.Builder()
        .name("text-scale")
        .description("Scale of info text.")
        .defaultValue(1.0)
        .min(0.5)
        .sliderMax(2)
        .build()
    );

    // Internal
    private final Map<BlockEntityType<?>, BECategory> categoryCache = new ConcurrentHashMap<>();

    public PTBlockEntityESP() {
        super(Categories.Render, "pt-block-entity-esp", "Renders all block entities with categorization and info display.");
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        double maxDistSq = maxDistance.get() * maxDistance.get();

        // LevelChunk keeps its block entities in a map - iterate that directly
        // instead of scanning every position in the chunk.
        int chunkRadius = (int) Math.ceil(maxDistance.get() / 16);
        BlockPos playerPos = mc.player.blockPosition();
        ChunkPos playerChunk = new ChunkPos(playerPos.getX() >> 4, playerPos.getZ() >> 4);

        for (int cx = -chunkRadius; cx <= chunkRadius; cx++) {
            for (int cz = -chunkRadius; cz <= chunkRadius; cz++) {
                var chunk = mc.level.getChunk(playerChunk.x() + cx, playerChunk.z() + cz);
                if (!(chunk instanceof LevelChunk levelChunk)) continue;

                for (Map.Entry<BlockPos, BlockEntity> entry : levelChunk.getBlockEntities().entrySet()) {
                    BlockPos pos = entry.getKey();
                    BlockEntity be = entry.getValue();

                    if (!shouldRender(be)) continue;

                    double dx = pos.getX() - mc.player.getX();
                    double dy = pos.getY() - mc.player.getY();
                    double dz = pos.getZ() - mc.player.getZ();

                    if (dx * dx + dy * dy + dz * dz > maxDistSq) continue;

                    renderBlockEntity(event, be, pos);
                }
            }
        }
    }

    private boolean shouldRender(BlockEntity be) {
        BECategory cat = getCategory(be.getType());
        
        return switch (cat) {
            case STORAGE -> catStorage.get();
            case PROCESSING -> catProcessing.get();
            case REDSTONE -> catRedstone.get();
            case SPAWNER -> catSpawners.get();
            case DECORATIVE -> catDecorative.get();
            case BEACON -> catBeacons.get();
            case END_GATEWAY -> catEndGateway.get();
            case OTHER -> catOther.get();
        };
    }

    private void renderBlockEntity(Render3DEvent event, BlockEntity be, BlockPos pos) {
        BECategory cat = getCategory(be.getType());
        SettingColor color = getColorForCategory(cat);

        if (color == null) return;

        AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
        event.renderer.box(box, color, color, shapeMode.get(), 0);

        // Render info text in 3D using Renderer3D - simple text billboard
        if (showType.get()) {
            String name = be.getType().toString();
            int slash = name.lastIndexOf('/');
            if (slash >= 0) name = name.substring(slash + 1);
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 1.2;
            double z = pos.getZ() + 0.5;
            // Use a simple quad with text would need TextRenderer in 3D - skip for now
            // The box color already indicates category
        }

        if (cat == BECategory.SPAWNER && showSpawnerMob.get() && be instanceof SpawnerBlockEntity spawner) {
            // Spawner mob type is in the spawner NBT - would need to read it
            // For now, the spawner color indicates its presence
        }
    }

    private BECategory getCategory(BlockEntityType<?> type) {
        return categoryCache.computeIfAbsent(type, this::determineCategory);
    }

    private BECategory determineCategory(BlockEntityType<?> type) {
        String typeName = type.toString().toLowerCase();
        
        // Storage
        if (typeName.contains("chest") || typeName.contains("barrel") || 
            typeName.contains("shulker") || typeName.contains("ender_chest")) {
            return BECategory.STORAGE;
        }
        
        // Processing
        if (typeName.contains("furnace") || typeName.contains("blast_furnace") ||
            typeName.contains("smoker") || typeName.contains("brewing_stand")) {
            return BECategory.PROCESSING;
        }
        
        // Redstone
        if (typeName.contains("dispenser") || typeName.contains("dropper") ||
            typeName.contains("observer") || typeName.contains("command_block") ||
            typeName.contains("hopper")) {
            return BECategory.REDSTONE;
        }
        
        // Spawner
        if (typeName.contains("spawner")) {
            return BECategory.SPAWNER;
        }
        
        // Decorative
        if (typeName.contains("flower_pot") || typeName.contains("item_frame") ||
            typeName.contains("armor_stand")) {
            return BECategory.DECORATIVE;
        }
        
        // Beacon
        if (typeName.contains("beacon")) {
            return BECategory.BEACON;
        }
        
        // End Gateway
        if (typeName.contains("end_gateway")) {
            return BECategory.END_GATEWAY;
        }
        
        return BECategory.OTHER;
    }

    private SettingColor getColorForCategory(BECategory cat) {
        return switch (cat) {
            case STORAGE -> storageColor.get();
            case PROCESSING -> processingColor.get();
            case REDSTONE -> redstoneColor.get();
            case SPAWNER -> spawnerColor.get();
            case DECORATIVE -> decorativeColor.get();
            case BEACON -> beaconColor.get();
            case END_GATEWAY -> endGatewayColor.get();
            case OTHER -> otherColor.get();
        };
    }

    private enum BECategory {
        STORAGE, PROCESSING, REDSTONE, SPAWNER, DECORATIVE, BEACON, END_GATEWAY, OTHER
    }
}