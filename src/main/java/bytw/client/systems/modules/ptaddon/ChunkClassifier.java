/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.EnumMap;
import java.util.Map;

/**
 * Scores a chunk against every {@link ChunkType} using the counts gathered
 * by {@link ChunkScan}. A chunk with no evidence at all stays
 * {@link ChunkType#UNKNOWN}; the caller decides the confidence floor.
 */
public final class ChunkClassifier {
    private ChunkClassifier() {}

    public static final float MIN_CONFIDENCE = 0.15f;

    public static EnumMap<ChunkType, Float> score(ChunkStats st) {
        EnumMap<ChunkType, Float> s = new EnumMap<>(ChunkType.class);

        int manMade = st.storage + st.redstone * 2 + st.spawner * 3 + st.valuable * 2 + st.farm * 2;

        float storage = st.storage * 0.25f + st.valuable * 0.1f;
        float spawner = st.spawner * 0.5f;
        float farm = st.farm * 0.1f + (st.fluidBoundary > 16 ? 0.1f : 0f);
        float trap = st.trap * 0.15f + (st.enclosedAir >= 8 ? 0.1f : 0f);
        float base = st.crafted * 0.004f + st.storage * 0.04f + st.redstone * 0.01f
            + (ChunkSignals.isFlatPlateau(st) ? 0.2f : 0f);
        float infra = (st.crafted > 0 && st.redstone > 0) ? Math.min(0.5f, st.crafted * 0.002f) : 0f;
        float natural = manMade == 0
            ? Math.min(0.6f, 0.2f + st.natural * 0.0005f)
            : 0f;

        put(s, ChunkType.STORAGE, storage);
        put(s, ChunkType.SPAWNER, spawner);
        put(s, ChunkType.FARM, farm);
        put(s, ChunkType.TRAP, trap);
        put(s, ChunkType.BASE, base);
        put(s, ChunkType.INFRASTRUCTURE, infra);
        put(s, ChunkType.NATURAL, natural);

        return s;
    }

    public static ChunkType primary(Map<ChunkType, Float> scores) {
        ChunkType best = ChunkType.UNKNOWN;
        float bestScore = MIN_CONFIDENCE;
        for (Map.Entry<ChunkType, Float> e : scores.entrySet()) {
            if (e.getValue() > bestScore) {
                bestScore = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    public static float confidence(Map<ChunkType, Float> scores) {
        float max = 0f;
        for (float v : scores.values()) if (v > max) max = v;
        return max;
    }

    private static void put(Map<ChunkType, Float> out, ChunkType type, float value) {
        if (value > 0f) out.put(type, ChunkSignals.clamp(value));
    }
}
