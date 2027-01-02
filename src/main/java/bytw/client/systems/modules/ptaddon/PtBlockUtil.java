/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minecraft-side adapter for {@link PtRules}: resolves a {@link BlockState}
 * into a {@link BlockKind} and prices item stacks. Block state -> kind is
 * memoised per {@link Block} so classification costs one map read per block
 * after the first sighting.
 */
public final class PtBlockUtil {
    private PtBlockUtil() {}

    private static final Map<Block, BlockKind> KIND_CACHE = new ConcurrentHashMap<>();

    public static BlockKind kind(BlockState state) {
        Block block = state.getBlock();
        BlockKind cached = KIND_CACHE.get(block);
        if (cached != null && !cached.isDeepslate()) return cached;

        String path = statePath(state);
        int axis = axisCode(state);
        BlockKind kind = PtRules.classify(path, axis);
        if (!kind.isDeepslate()) KIND_CACHE.put(block, kind);
        return kind;
    }

    private static int axisCode(BlockState state) {
        try {
            if (state.hasProperty(BlockStateProperties.AXIS)) {
                Direction.Axis axis = state.getValue(BlockStateProperties.AXIS);
                if (axis == Direction.Axis.X) return 1;
                if (axis == Direction.Axis.Z) return 2;
            } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
                Direction.Axis axis = state.getValue(BlockStateProperties.HORIZONTAL_AXIS);
                return axis == Direction.Axis.X ? 1 : 2;
            }
        } catch (IllegalArgumentException ignored) {
            // property absent on this state — fall through to the natural Y axis
        }
        return 0;
    }

    public static String blockPath(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id == null ? "" : id.getPath();
    }

    public static String statePath(BlockState state) {
        return blockPath(state.getBlock());
    }

    public static String itemPath(Item item) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        return id == null ? "" : id.getPath();
    }

    public static int estimateItemValue(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        return PtRules.itemValue(itemPath(stack.getItem()));
    }

    public static int estimateStackValue(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        return estimateItemValue(stack) * stack.getCount();
    }
}
