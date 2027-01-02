/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.ArrayList;
import java.util.List;

/**
 * Ancient Debris scan for one chunk column inside a Y band.
 *
 * Exposed-only mode keeps a block when any of its six neighbours is air or
 * fluid — the debris you can actually see without breaking netherrack.
 */
public final class NetheriteScanner {
    private NetheriteScanner() {}

    public static List<IntPos> scan(KindSource src, int chunkX, int chunkZ,
                                    int minY, int maxY, boolean exposedOnly) {
        List<IntPos> hits = new ArrayList<>();
        int y0 = Math.max(minY, src.minY());
        int y1 = Math.min(maxY, src.maxY());
        if (y0 > y1) return hits;

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int sy = y0 >> 4; sy <= y1 >> 4; sy++) {
            if (src.isSectionEmpty(chunkX, sy, chunkZ)) continue;

            int sy0 = Math.max(y0, sy << 4);
            int sy1 = Math.min(y1, (sy << 4) + 15);

            for (int y = sy0; y <= sy1; y++) {
                for (int z = 0; z < 16; z++) {
                    int wz = baseZ + z;
                    for (int x = 0; x < 16; x++) {
                        int wx = baseX + x;
                        if (src.get(wx, y, wz) != BlockKind.DEBRIS) continue;
                        if (exposedOnly && !isExposed(src, wx, y, wz)) continue;
                        hits.add(new IntPos(wx, y, wz));
                    }
                }
            }
        }
        return hits;
    }

    private static boolean isExposed(KindSource src, int x, int y, int z) {
        return isOpen(src.get(x + 1, y, z)) || isOpen(src.get(x - 1, y, z))
            || isOpen(src.get(x, y + 1, z)) || isOpen(src.get(x, y - 1, z))
            || isOpen(src.get(x, y, z + 1)) || isOpen(src.get(x, y, z - 1));
    }

    private static boolean isOpen(BlockKind kind) {
        return kind == BlockKind.AIR || kind == BlockKind.FLUID;
    }
}
