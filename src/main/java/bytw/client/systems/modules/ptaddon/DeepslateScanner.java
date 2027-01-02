/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds player-placed deepslate.
 *
 * World generation only ever produces deepslate on the Y axis. A deepslate
 * block facing X or Z was placed by a player (or by a piston pushing one), so
 * any such block is evidence of a build. Connected groups are merged into a
 * cluster whose bounding box is what the ESP draws.
 */
public final class DeepslateScanner {
    private DeepslateScanner() {}

    public record Cluster(List<IntPos> blocks, int minX, int minY, int minZ,
                          int maxX, int maxY, int maxZ,
                          boolean hasRotated, boolean hasMirrored, boolean isCluster) {
    }

    /** Axis X is reported as rotated, axis Z as mirrored — both are player-placed. */
    public static List<Cluster> scan(KindSource src, int chunkX, int chunkZ, int minClusterSize) {
        int minY = src.minY();
        int maxY = src.maxY();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        List<IntPos> hits = new ArrayList<>();
        for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
            if (src.isSectionEmpty(chunkX, sy, chunkZ)) continue;
            int y0 = Math.max(minY, sy << 4);
            int y1 = Math.min(maxY, (sy << 4) + 15);
            for (int y = y0; y <= y1; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        int wx = baseX + x;
                        int wz = baseZ + z;
                        if (src.get(wx, y, wz).isRotatedDeepslate()) {
                            hits.add(new IntPos(wx, y, wz));
                        }
                    }
                }
            }
        }
        if (hits.isEmpty()) return List.of();

        // Index hits by packed position for O(1) neighbour lookup.
        Map<Long, IntPos> index = new HashMap<>();
        for (IntPos p : hits) index.put(pack(p.x(), p.y(), p.z()), p);

        Set<Long> visited = new HashSet<>();
        ArrayDeque<IntPos> queue = new ArrayDeque<>();
        List<Cluster> clusters = new ArrayList<>();

        for (IntPos hit : hits) {
            long key = pack(hit.x(), hit.y(), hit.z());
            if (!visited.add(key)) continue;

            queue.clear();
            queue.add(hit);
            List<IntPos> blocks = new ArrayList<>();
            int minX = hit.x(), maxX = hit.x();
            int minCY = hit.y(), maxCY = hit.y();
            int minCZ = hit.z(), maxCZ = hit.z();
            boolean rotated = false, mirrored = false;

            while (!queue.isEmpty()) {
                IntPos cur = queue.poll();
                blocks.add(cur);

                minX = Math.min(minX, cur.x()); maxX = Math.max(maxX, cur.x());
                minCY = Math.min(minCY, cur.y()); maxCY = Math.max(maxCY, cur.y());
                minCZ = Math.min(minCZ, cur.z()); maxCZ = Math.max(maxCZ, cur.z());

                BlockKind kind = src.get(cur.x(), cur.y(), cur.z());
                if (kind == BlockKind.DEEPSLATE_X) rotated = true;
                if (kind == BlockKind.DEEPSLATE_Z) mirrored = true;

                for (int[] d : NEIGHBORS) {
                    int nx = cur.x() + d[0], ny = cur.y() + d[1], nz = cur.z() + d[2];
                    long nkey = pack(nx, ny, nz);
                    if (!index.containsKey(nkey) || !visited.add(nkey)) continue;
                    queue.add(new IntPos(nx, ny, nz));
                }
            }

            clusters.add(new Cluster(List.copyOf(blocks), minX, minCY, minCZ, maxX, maxCY, maxCZ,
                rotated, mirrored, blocks.size() >= minClusterSize));
        }
        return clusters;
    }

    private static final int[][] NEIGHBORS = {
        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
    };

    private static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (y & 0xFFF) << 26) | (z & 0x3FFFFFF);
    }
}
