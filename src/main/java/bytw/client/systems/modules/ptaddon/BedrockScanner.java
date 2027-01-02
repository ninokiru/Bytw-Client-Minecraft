/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Bedrock analysis: pockets (holes in the ceiling/floor layers), thin bedrock
 * columns, and void access paths.
 *
 * The passes work on the outer {@link #LAYER_DEPTH} layers of the build
 * height. Pockets are flood-filled inside that band and capped by
 * {@code maxSize} cells — anything larger is a world hole, not a pocket.
 */
public final class BedrockScanner {
    private BedrockScanner() {}

    public static final int LAYER_DEPTH = 4;

    public enum PocketKind {
        CEILING_POCKET,
        FLOOR_POCKET,
        THIN_LAYER,
        NATURAL_HOLE
    }

    public record Pocket(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                         PocketKind kind, int size) {
    }

    public enum AccessKind {
        DIRECT_HOLE,
        BREAKABLE_PATH,
        END_PORTAL
    }

    public record VoidAccess(IntPos pos, AccessKind kind, int depth, String method) {
    }

    // ===== Pockets =====

    public static List<Pocket> scanPockets(KindSource src, int chunkX, int chunkZ,
                                           int minSize, int maxSize,
                                           boolean detectThin, boolean detectHoles) {
        List<Pocket> out = new ArrayList<>();
        int minY = src.minY();
        int maxY = src.maxY();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        // Ceiling band: holes in the top layers.
        floodPockets(src, baseX, baseZ, Math.max(minY, maxY - LAYER_DEPTH + 1), maxY,
            PocketKind.CEILING_POCKET, minSize, maxSize, out);
        // Floor band: holes in the bottom layers.
        floodPockets(src, baseX, baseZ, minY, Math.min(maxY, minY + LAYER_DEPTH - 1),
            PocketKind.FLOOR_POCKET, minSize, maxSize, out);

        if (detectThin) {
            Pocket thin = thinBedrock(src, chunkX, chunkZ, baseX, baseZ, minY, maxY);
            if (thin != null) out.add(thin);
        }

        if (detectHoles) {
            // A natural hole is an air cell in the band whose column has bedrock
            // both above and below it inside the same band — a tunnel through.
            // The flood fill above already captures those as pockets; this flag
            // only distinguishes whether the pocket opens to the surface.
            for (Pocket p : new ArrayList<>(out)) {
                if (p.kind != PocketKind.CEILING_POCKET) continue;
                boolean openToSky = false;
                for (int x = p.minX; x <= p.maxX && !openToSky; x++) {
                    for (int z = p.minZ; z <= p.maxZ && !openToSky; z++) {
                        if (src.get(x, maxY + 1, z) == BlockKind.AIR) openToSky = true;
                    }
                }
                if (openToSky && src.isLoaded(chunkX, chunkZ)) {
                    out.set(out.indexOf(p), new Pocket(p.minX, p.minY, p.minZ, p.maxX, p.maxY, p.maxZ,
                        PocketKind.NATURAL_HOLE, p.size));
                }
            }
        }

        return out;
    }

    private static void floodPockets(KindSource src, int baseX, int baseZ, int y0, int y1,
                                     PocketKind kind, int minSize, int maxSize, List<Pocket> out) {
        Set<Long> visited = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();

        for (int y = y0; y <= y1; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    int wx = baseX + x;
                    int wz = baseZ + z;
                    if (src.get(wx, y, wz) != BlockKind.AIR) continue;
                    long key = pack(wx, y, wz);
                    if (visited.contains(key)) continue;

                    visited.add(key);
                    queue.clear();
                    queue.add(new int[]{wx, y, wz});

                    int minX = wx, maxX = wx, minPocketY = y, maxPocketY = y, minZ = wz, maxZ = wz;
                    int size = 0;
                    boolean hasBedrockEdge = false;
                    boolean overflow = false;

                    while (!queue.isEmpty()) {
                        int[] cur = queue.poll();
                        int cx = cur[0], cy = cur[1], cz = cur[2];
                        size++;
                        if (size > maxSize) { overflow = true; break; }

                        minX = Math.min(minX, cx); maxX = Math.max(maxX, cx);
                        minPocketY = Math.min(minPocketY, cy); maxPocketY = Math.max(maxPocketY, cy);
                        minZ = Math.min(minZ, cz); maxZ = Math.max(maxZ, cz);

                        for (int[] d : NEIGHBORS) {
                            int nx = cx + d[0], ny = cy + d[1], nz = cz + d[2];
                            if (ny < y0 || ny > y1) continue;
                            if (nx < baseX || nx > baseX + 15 || nz < baseZ || nz > baseZ + 15) continue;
                            BlockKind nk = src.get(nx, ny, nz);
                            if (nk == BlockKind.BEDROCK) {
                                hasBedrockEdge = true;
                                continue;
                            }
                            if (nk != BlockKind.AIR) continue;
                            long nkey = pack(nx, ny, nz);
                            if (!visited.add(nkey)) continue;
                            queue.add(new int[]{nx, ny, nz});
                        }
                    }

                    if (overflow || size < minSize || !hasBedrockEdge) continue;
                    out.add(new Pocket(minX, minPocketY, minZ, maxX, maxPocketY, maxZ, kind, size));
                }
            }
        }
    }

    private static final int[][] NEIGHBORS = {
        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
    };

    private static Pocket thinBedrock(KindSource src, int chunkX, int chunkZ,
                                      int baseX, int baseZ, int minY, int maxY) {
        int thinColumns = 0;
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int wx = baseX + x;
                int wz = baseZ + z;
                int count = 0;
                for (int y = minY; y <= Math.min(maxY, minY + LAYER_DEPTH - 1); y++) {
                    if (src.get(wx, y, wz) == BlockKind.BEDROCK) count++;
                }
                if (count >= 1 && count <= 2) {
                    thinColumns++;
                    minX = Math.min(minX, wx); maxX = Math.max(maxX, wx);
                    minZ = Math.min(minZ, wz); maxZ = Math.max(maxZ, wz);
                }
            }
        }

        if (thinColumns == 0) return null;
        return new Pocket(minX, minY, minZ, maxX, minY + 1, maxZ, PocketKind.THIN_LAYER, thinColumns);
    }

    // ===== Void access =====

    public static List<VoidAccess> scanVoidAccess(KindSource src, int chunkX, int chunkZ,
                                                  int maxDepth, boolean directAccess,
                                                  boolean breakablePaths, boolean endPortal) {
        List<VoidAccess> out = new ArrayList<>();
        int minY = src.minY();
        int maxY = src.maxY();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int bandTop = Math.min(maxY, minY + Math.max(1, maxDepth) - 1);

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int wx = baseX + x;
                int wz = baseZ + z;

                int bedrockCount = 0;
                int lastBedrockY = -1;
                for (int y = minY; y <= bandTop; y++) {
                    BlockKind k = src.get(wx, y, wz);
                    if (k == BlockKind.BEDROCK) {
                        bedrockCount++;
                        lastBedrockY = y;
                    } else if (endPortal && k == BlockKind.VALUABLE) {
                        // End portal frame block encountered down here.
                        out.add(new VoidAccess(new IntPos(wx, y, wz), AccessKind.END_PORTAL, minY - y, "portal"));
                    }
                }

                if (directAccess && bedrockCount == 0) {
                    boolean hasAir = false;
                    for (int y = minY; y <= bandTop && !hasAir; y++) {
                        if (src.get(wx, y, wz) == BlockKind.AIR) hasAir = true;
                    }
                    if (hasAir) {
                        out.add(new VoidAccess(new IntPos(wx, minY, wz), AccessKind.DIRECT_HOLE,
                            bandTop - minY + 1, "direct"));
                    }
                } else if (breakablePaths && bedrockCount == 1) {
                    // One layer of bedrock on the floor — breakable with a piston
                    // or a head-bump from below.
                    out.add(new VoidAccess(new IntPos(wx, lastBedrockY, wz), AccessKind.BREAKABLE_PATH,
                        1, "piston"));
                }
            }
        }
        return out;
    }

    private static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (y & 0xFFF) << 26) | (z & 0x3FFFFFF);
    }
}
