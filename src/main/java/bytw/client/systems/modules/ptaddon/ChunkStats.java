/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

/**
 * Aggregate counts for one 16x16 chunk column, produced by a single
 * {@link ChunkScan} pass and consumed by every per-chunk heuristic
 * (signals, classification, suspicion).
 */
public final class ChunkStats {
    public final int chunkX, chunkZ;
    public final int minY, maxY;

    /** Highest non-air block per column, indexed {@code (z << 4) | x}. */
    public final int[] heights = new int[256];
    /** True when the column held no non-air block at all. */
    public final boolean[] emptyColumns = new boolean[256];

    public int storage, spawner, valuable, redstone, farm, trap, fluid, crafted, natural, other;
    public int debris, bedrock, deepslateRotated, deepslateNatural;
    public int fluidBoundary;
    public int enclosedAir;
    public int cavityCells;
    public int blockEntities;

    public ChunkStats(int chunkX, int chunkZ, int minY, int maxY) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.minY = minY;
        this.maxY = maxY;
        java.util.Arrays.fill(heights, minY - 1);
        java.util.Arrays.fill(emptyColumns, true);
    }

    public int heightAt(int localX, int localZ) {
        return heights[(localZ << 4) | localX];
    }

    /** Column span height — {@code 0} for a fully empty column. */
    public int columnSpan(int localX, int localZ) {
        return emptyColumns[(localZ << 4) | localX] ? 0 : heights[(localZ << 4) | localX] - minY + 1;
    }

    public int totalBlocks() {
        return storage + spawner + valuable + redstone + farm + trap + fluid + crafted + natural
            + other + debris + bedrock + deepslateRotated + deepslateNatural;
    }
}
