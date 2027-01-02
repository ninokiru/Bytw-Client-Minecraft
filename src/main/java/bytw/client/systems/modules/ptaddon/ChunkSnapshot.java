/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable copy of one chunk's block kinds, captured on the render thread and
 * analysed by the background worker. Section-granular so empty sections cost
 * nothing to store or read.
 */
public final class ChunkSnapshot implements KindSource {
    private final int chunkX, chunkZ;
    private final int minY, minYSection, sectionCount;
    private final byte[][] sections; // ordinal of BlockKind per section, null when empty
    private final List<BlockEntityInfo> blockEntities;

    private ChunkSnapshot(int chunkX, int chunkZ, int minY, int minYSection, int sectionCount,
                          byte[][] sections, List<BlockEntityInfo> blockEntities) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.minY = minY;
        this.minYSection = minYSection;
        this.sectionCount = sectionCount;
        this.sections = sections;
        this.blockEntities = blockEntities;
    }

    /** Capture a chunk from a live source. Reads run on the calling thread. */
    public static ChunkSnapshot capture(KindSource src, int chunkX, int chunkZ) {
        int minY = src.minY();
        int maxY = src.maxY();
        int minYSection = minY >> 4;
        int maxYSection = maxY >> 4;
        int sectionCount = maxYSection - minYSection + 1;
        byte[][] sections = new byte[sectionCount][];

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int s = 0; s < sectionCount; s++) {
            int sectionY = minYSection + s;
            if (src.isSectionEmpty(chunkX, sectionY, chunkZ)) continue;

            byte[] data = new byte[4096];
            int y0 = sectionY << 4;
            for (int ly = 0; ly < 16; ly++) {
                int wy = y0 + ly;
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        byte ordinal = (byte) src.get(baseX + x, wy, baseZ + z).ordinal();
                        data[(ly << 8) | (z << 4) | x] = ordinal;
                    }
                }
            }
            sections[s] = data;
        }

        List<BlockEntityInfo> bes = new ArrayList<>(src.blockEntities(chunkX, chunkZ));
        return new ChunkSnapshot(chunkX, chunkZ, minY, minYSection, sectionCount,
            sections, List.copyOf(bes));
    }

    private static final BlockKind[] KINDS = BlockKind.values();

    @Override
    public BlockKind get(int x, int y, int z) {
        if ((x >> 4) != chunkX || (z >> 4) != chunkZ) return BlockKind.AIR;
        int sectionY = y >> 4;
        int s = sectionY - minYSection;
        if (s < 0 || s >= sectionCount) return BlockKind.AIR;
        byte[] data = sections[s];
        if (data == null) return BlockKind.AIR;
        int ordinal = data[((y & 15) << 8) | ((z & 15) << 4) | (x & 15)];
        return KINDS[ordinal];
    }

    @Override
    public int minY() {
        return minY;
    }

    @Override
    public int maxY() {
        return minY + sectionCount * 16 - 1;
    }

    @Override
    public boolean isLoaded(int cx, int cz) {
        return cx == chunkX && cz == chunkZ;
    }

    @Override
    public boolean isSectionEmpty(int cx, int sectionY, int cz) {
        if (cx != chunkX || cz != chunkZ) return true;
        int s = sectionY - minYSection;
        return s < 0 || s >= sectionCount || sections[s] == null;
    }

    @Override
    public List<BlockEntityInfo> blockEntities(int cx, int cz) {
        return cx == chunkX && cz == chunkZ ? blockEntities : List.of();
    }
}
