/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.List;

/**
 * Read-only view over the block data the PT passes operate on.
 *
 * Implementations: {@link LevelKindSource} over the live client level, and
 * {@code SyntheticWorld} / {@link ChunkSnapshot} in tests and the background
 * worker. Coordinates are raw block coordinates; reads outside a loaded chunk
 * must return {@link BlockKind#AIR}.
 */
public interface KindSource {
    BlockKind get(int x, int y, int z);

    int minY();

    int maxY();

    /** Whether the chunk at chunk coordinates {@code (chunkX, chunkZ)} is loaded. */
    default boolean isLoaded(int chunkX, int chunkZ) {
        return true;
    }

    /**
     * Whether the 16x16x16 section at {@code (chunkX, sectionY, chunkZ)} holds
     * no non-air blocks. {@code sectionY} is the block Y shifted right by 4.
     */
    default boolean isSectionEmpty(int chunkX, int sectionY, int chunkZ) {
        return false;
    }

    /** Block entities inside a loaded chunk, for the analyses that count them. */
    default List<BlockEntityInfo> blockEntities(int chunkX, int chunkZ) {
        return List.of();
    }

    /** Dimension identifier, e.g. {@code minecraft:the_nether}. */
    default String dimensionId() {
        return "minecraft:overworld";
    }
}
