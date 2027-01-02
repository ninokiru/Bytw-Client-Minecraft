/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.List;

/**
 * Single pass over a chunk column. Counts block kinds, builds the column
 * heightmap, and (when {@code detailed}) tracks the neighbour-sensitive
 * metrics: fluid boundary cells, enclosed air pockets and underground cavities.
 *
 * Sections reported empty by the source are skipped entirely, so the live
 * pass costs only the non-air sections of the chunk.
 */
public final class ChunkScan {
    private ChunkScan() {}

    public static ChunkStats scan(KindSource src, int chunkX, int chunkZ, boolean detailed) {
        int minY = src.minY();
        int maxY = src.maxY();
        ChunkStats st = new ChunkStats(chunkX, chunkZ, minY, maxY);
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
            if (src.isSectionEmpty(chunkX, sy, chunkZ)) continue;

            int y0 = Math.max(minY, sy << 4);
            int y1 = Math.min(maxY, (sy << 4) + 15);

            for (int y = y0; y <= y1; y++) {
                for (int z = 0; z < 16; z++) {
                    int wz = baseZ + z;
                    for (int x = 0; x < 16; x++) {
                        int wx = baseX + x;
                        BlockKind kind = src.get(wx, y, wz);
                        int idx = (z << 4) | x;

                        if (kind == BlockKind.AIR) {
                            if (detailed && y > minY) {
                                classifyAir(src, st, wx, y, wz);
                            }
                            continue;
                        }

                        if (y > st.heights[idx]) {
                            st.heights[idx] = y;
                            st.emptyColumns[idx] = false;
                        }

                        switch (kind) {
                            case STORAGE -> st.storage++;
                            case SPAWNER -> st.spawner++;
                            case VALUABLE -> st.valuable++;
                            case REDSTONE -> st.redstone++;
                            case FARM -> st.farm++;
                            case TRAP -> st.trap++;
                            case CRAFTED -> st.crafted++;
                            case NATURAL -> st.natural++;
                            case DEBRIS -> st.debris++;
                            case BEDROCK -> st.bedrock++;
                            case DEEPSLATE_X, DEEPSLATE_Z -> st.deepslateRotated++;
                            case DEEPSLATE_Y -> st.deepslateNatural++;
                            case FLUID -> {
                                st.fluid++;
                                if (detailed && touchesNonFluid(src, wx, y, wz)) st.fluidBoundary++;
                            }
                            default -> st.other++;
                        }
                    }
                }
            }
        }

        if (detailed) {
            List<BlockEntityInfo> bes = src.blockEntities(chunkX, chunkZ);
            st.blockEntities = bes.size();
        }
        return st;
    }

    public static ChunkStats scan(KindSource src, int chunkX, int chunkZ) {
        return scan(src, chunkX, chunkZ, true);
    }

    /** Cheap air rules: a cell counts as enclosed when every neighbour is non-air, as a cavity when it sits below the local terrain. */
    private static void classifyAir(KindSource src, ChunkStats st, int x, int y, int z) {
        BlockKind above = src.get(x, y + 1, z);
        // Fast rejection: open sky. Only cells with something solid overhead
        // can be an enclosed room or a buried cavity.
        if (above == BlockKind.AIR) return;

        boolean closed = src.get(x, y - 1, z) != BlockKind.AIR;
        if (closed) {
            BlockKind east = src.get(x + 1, y, z);
            BlockKind west = src.get(x - 1, y, z);
            if (east != BlockKind.AIR && west != BlockKind.AIR) {
                BlockKind north = src.get(x, y, z - 1);
                BlockKind south = src.get(x, y, z + 1);
                if (north != BlockKind.AIR && south != BlockKind.AIR) {
                    st.enclosedAir++;
                    return;
                }
            }
        }

        // Buried empty cell: solid overhead AND solid floor somewhere below.
        BlockKind below = src.get(x, y - 1, z);
        if (below != BlockKind.AIR && above != BlockKind.AIR) {
            st.cavityCells++;
        }
    }

    private static boolean touchesNonFluid(KindSource src, int x, int y, int z) {
        BlockKind e = src.get(x + 1, y, z);
        if (e != BlockKind.FLUID && e != BlockKind.AIR) return true;
        BlockKind w = src.get(x - 1, y, z);
        if (w != BlockKind.FLUID && w != BlockKind.AIR) return true;
        BlockKind n = src.get(x, y, z - 1);
        if (n != BlockKind.FLUID && n != BlockKind.AIR) return true;
        BlockKind s = src.get(x, y, z + 1);
        return s != BlockKind.FLUID && s != BlockKind.AIR;
    }
}
