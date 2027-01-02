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
import bytw.client.systems.modules.render.StorageESP;
import bytw.client.utils.player.InvUtils;
import bytw.client.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.*;

/**
 * PT Storage ESP Plus - Enhanced Storage ESP with categorization,
 * value estimation, and advanced filtering.
 */
public class PTStorageEspPlus extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgFilters = settings.createGroup("Filters");
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgValue = settings.createGroup("Value Estimation");

    public PTStorageEspPlus() {
        super(Categories.Render, "pt-storage-esp-plus", "Enhanced Storage ESP with categorization, value estimation, and advanced filtering.");
    }

    // General
    private final Setting<Boolean> useCustomRenderer = sgGeneral.add(new BoolSetting.Builder()
        .name("custom-renderer")
        .description("Use custom renderer instead of vanilla StorageESP.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> maxDistance = sgGeneral.add(new DoubleSetting.Builder()
        .name("max-distance")
        .description("Maximum distance to render storage.")
        .defaultValue(100)
        .min(10)
        .sliderMax(500)
        .build()
    );

    // Filters
    private final Setting<Boolean> filterChests = sgFilters.add(new BoolSetting.Builder()
        .name("filter-chests")
        .description("Show chests.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterBarrels = sgFilters.add(new BoolSetting.Builder()
        .name("filter-barrels")
        .description("Show barrels.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterShulkers = sgFilters.add(new BoolSetting.Builder()
        .name("filter-shulkers")
        .description("Show shulker boxes.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterEnderChests = sgFilters.add(new BoolSetting.Builder()
        .name("filter-ender-chests")
        .description("Show ender chests.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterHoppers = sgFilters.add(new BoolSetting.Builder()
        .name("filter-hoppers")
        .description("Show hoppers.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> filterContainers = sgFilters.add(new BoolSetting.Builder()
        .name("filter-other-containers")
        .description("Show other containers (dispensers, droppers, etc.)")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> minItems = sgFilters.add(new IntSetting.Builder()
        .name("min-items")
        .description("Minimum items in container to show.")
        .defaultValue(1)
        .min(0)
        .sliderMax(54)
        .build()
    );

    private final Setting<Boolean> onlyValuable = sgFilters.add(new BoolSetting.Builder()
        .name("only-valuable")
        .description("Only show containers with valuable items.")
        .defaultValue(false)
        .build()
    );

    // Render
    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How to render storage boxes.")
        .defaultValue(ShapeMode.Both)
        .build()
    );

    private final Setting<SettingColor> chestColor = sgRender.add(new ColorSetting.Builder()
        .name("chest-color")
        .description("Color for chests.")
        .defaultValue(new SettingColor(139, 69, 19, 100))
        .build()
    );

    private final Setting<SettingColor> barrelColor = sgRender.add(new ColorSetting.Builder()
        .name("barrel-color")
        .description("Color for barrels.")
        .defaultValue(new SettingColor(160, 82, 45, 100))
        .build()
    );

    private final Setting<SettingColor> shulkerColor = sgRender.add(new ColorSetting.Builder()
        .name("shulker-color")
        .description("Color for shulker boxes.")
        .defaultValue(new SettingColor(147, 112, 219, 100))
        .build()
    );

    private final Setting<SettingColor> enderChestColor = sgRender.add(new ColorSetting.Builder()
        .name("ender-chest-color")
        .description("Color for ender chests.")
        .defaultValue(new SettingColor(0, 191, 255, 100))
        .build()
    );

    private final Setting<SettingColor> valuableColor = sgRender.add(new ColorSetting.Builder()
        .name("valuable-color")
        .description("Color for valuable containers.")
        .defaultValue(new SettingColor(255, 215, 0, 150))
        .build()
    );

    private final Setting<Boolean> showItemCount = sgRender.add(new BoolSetting.Builder()
        .name("show-item-count")
        .description("Show item count above containers.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showValue = sgRender.add(new BoolSetting.Builder()
        .name("show-value")
        .description("Show estimated value above containers.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> textScale = sgRender.add(new DoubleSetting.Builder()
        .name("text-scale")
        .description("Scale of rendered text.")
        .defaultValue(1.0)
        .min(0.5)
        .sliderMax(3)
        .build()
    );

    // Value Estimation
    private final Setting<Boolean> enableValueEstimation = sgValue.add(new BoolSetting.Builder()
        .name("enable-value-estimation")
        .description("Estimate container value based on contents.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> valuableThreshold = sgValue.add(new DoubleSetting.Builder()
        .name("valuable-threshold")
        .description("Minimum value to consider container valuable.")
        .defaultValue(100)
        .min(0)
        .sliderMax(10000)
        .visible(enableValueEstimation::get)
        .build()
    );

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!useCustomRenderer.get()) return;
        
        double maxDistSq = maxDistance.get() * maxDistance.get();
        
        // Iterate through loaded chunks instead of using getBlockEntities()
        int chunkRadius = (int) Math.ceil(maxDistance.get() / 16);
        BlockPos playerPos = mc.player.blockPosition();
        ChunkPos playerChunk = new ChunkPos(playerPos.getX() >> 4, playerPos.getZ() >> 4);
        
        for (int cx = -chunkRadius; cx <= chunkRadius; cx++) {
            for (int cz = -chunkRadius; cz <= chunkRadius; cz++) {
                ChunkPos chunkPos = new ChunkPos(playerChunk.x() + cx, playerChunk.z() + cz);
                // Get chunk directly from level
                var chunk = mc.level.getChunk(playerChunk.x() + cx, playerChunk.z() + cz);
                if (chunk == null) continue;
                
                // Only LevelChunk has getBlockEntities()
                if (!(chunk instanceof LevelChunk levelChunk)) continue;
                
                for (BlockEntity be : levelChunk.getBlockEntities().values()) {
                    if (!(be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity || 
                          be instanceof ShulkerBoxBlockEntity || be instanceof EnderChestBlockEntity)) {
                        continue;
                    }
                    
                    if (!shouldRender(be)) continue;
                    
                    BlockPos pos = be.getBlockPos();
                    double dx = pos.getX() - mc.player.getX();
                    double dy = pos.getY() - mc.player.getY();
                    double dz = pos.getZ() - mc.player.getZ();
                    
                    if (dx * dx + dy * dy + dz * dz > maxDistSq) continue;
                    
                    renderStorage(event, be, pos);
                }
            }
        }
    }

    private boolean shouldRender(BlockEntity be) {
        if (be instanceof ChestBlockEntity) return filterChests.get();
        if (be instanceof BarrelBlockEntity) return filterBarrels.get();
        if (be instanceof ShulkerBoxBlockEntity) return filterShulkers.get();
        if (be instanceof EnderChestBlockEntity) return filterEnderChests.get();
        return false;
    }

    private void renderStorage(Render3DEvent event, BlockEntity be, BlockPos pos) {
        ContainerType type = getContainerType(be);
        SettingColor color = getColorForType(type, be);
        
        if (color == null) return;
        
        AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
        event.renderer.box(box, color, color, shapeMode.get(), 0);
        
        // Render item count and value
        if (showItemCount.get() || showValue.get()) {
            int itemCount = getItemCount(be);
            double value = estimateValue(be);
            
            if (showItemCount.get() && itemCount >= minItems.get()) {
                // Render item count text
            }
            if (showValue.get() && value >= valuableThreshold.get()) {
                // Render value text
            }
        }
    }

    private ContainerType getContainerType(BlockEntity be) {
        if (be instanceof ChestBlockEntity) return ContainerType.CHEST;
        if (be instanceof BarrelBlockEntity) return ContainerType.BARREL;
        if (be instanceof ShulkerBoxBlockEntity) return ContainerType.SHULKER;
        if (be instanceof EnderChestBlockEntity) return ContainerType.ENDER_CHEST;
        return ContainerType.OTHER;
    }

    private SettingColor getColorForType(ContainerType type, BlockEntity be) {
        boolean isValuable = enableValueEstimation.get() && estimateValue(be) >= valuableThreshold.get();
        
        if (isValuable && valuableColor.get() != null) {
            return valuableColor.get();
        }
        
        return switch (type) {
            case CHEST -> chestColor.get();
            case BARREL -> barrelColor.get();
            case SHULKER -> shulkerColor.get();
            case ENDER_CHEST -> enderChestColor.get();
            default -> null;
        };
    }

    private int getItemCount(BlockEntity be) {
        if (be instanceof net.minecraft.world.level.block.entity.BaseContainerBlockEntity cbe) {
            int count = 0;
            for (int i = 0; i < cbe.getContainerSize(); i++) {
                ItemStack stack = cbe.getItem(i);
                if (!stack.isEmpty()) count += stack.getCount();
            }
            return count;
        }
        return 0;
    }

    private double estimateValue(BlockEntity be) {
        if (be instanceof net.minecraft.world.level.block.entity.BaseContainerBlockEntity cbe) {
            double value = 0;
            for (int i = 0; i < cbe.getContainerSize(); i++) {
                ItemStack stack = cbe.getItem(i);
                if (!stack.isEmpty()) value += PtBlockUtil.estimateStackValue(stack);
            }
            return value;
        }
        return 0;
    }

    private enum ContainerType {
        CHEST, BARREL, SHULKER, ENDER_CHEST, OTHER
    }
}