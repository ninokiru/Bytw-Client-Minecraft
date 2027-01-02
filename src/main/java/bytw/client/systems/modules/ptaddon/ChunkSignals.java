/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.EnumMap;
import java.util.Map;

/**
 * Turns a chunk's {@link ChunkStats} into signal strengths per
 * {@link SignalType}. Every value is clamped to [0, 1]; a chunk's total
 * signal is what drives the Base Finder ranking.
 *
 * Heightmap heuristic: a chunk with a large plateau of identical column
 * heights is either terraformed or built on (roofs, floors). Rough terrain
 * (many big steps between adjacent columns) also scores, because natural
 * terrain still graduates — it rarely steps 3+ blocks between neighbours
 * across most of a chunk.
 */
public final class ChunkSignals {
    private ChunkSignals() {}

    public static Map<SignalType, Float> compute(ChunkStats st) {
        EnumMap<SignalType, Float> out = new EnumMap<>(SignalType.class);

        put(out, SignalType.HEIGHTMAP, heightmapScore(st));
        put(out, SignalType.FLUID_BOUNDARY, clamp(st.fluidBoundary * 0.02f));
        put(out, SignalType.CONTAINER_ACCESS, clamp(st.storage * 0.05f + st.valuable * 0.03f));
        put(out, SignalType.MOB_SPAWNER, clamp(st.spawner * 0.3f));
        put(out, SignalType.FARM_ACTIVITY, clamp(st.farm * 0.03f + st.fluidBoundary * 0.002f));
        put(out, SignalType.REDSTONE_BOUNDARY, clamp(st.redstone * 0.04f));
        put(out, SignalType.EXPLOSION_TRACE, clamp((st.cavityCells + st.enclosedAir) * 0.01f));
        put(out, SignalType.PURE_BLOCK_UPDATE, clamp(st.crafted * 0.0015f));

        return out;
    }

    public static float heightmapScore(ChunkStats st) {
        int rough = 0;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int h = st.heightAt(x, z);
                if (x < 15 && Math.abs(h - st.heightAt(x + 1, z)) >= 3) rough++;
                if (z < 15 && Math.abs(h - st.heightAt(x, z + 1)) >= 3) rough++;
            }
        }

        // Modal column height and how many columns sit on it.
        int[] counts = new int[st.maxY - st.minY + 2];
        for (int i = 0; i < 256; i++) {
            int h = st.heights[i] - st.minY + 1;
            if (h >= 0 && h < counts.length) counts[h]++;
        }
        int modeCount = 0;
        for (int c : counts) if (c > modeCount) modeCount = c;

        float plateau = modeCount >= 96 ? 0.5f : modeCount >= 48 ? 0.3f : modeCount >= 24 ? 0.15f : 0f;
        float roughScore = Math.min(0.5f, rough * 0.015f);

        return clamp(roughScore + plateau);
    }

    public static boolean isFlatPlateau(ChunkStats st) {
        return modalCount(st) >= 48;
    }

    private static int modalCount(ChunkStats st) {
        int[] counts = new int[st.maxY - st.minY + 2];
        for (int i = 0; i < 256; i++) {
            int h = st.heights[i] - st.minY + 1;
            if (h >= 0 && h < counts.length) counts[h]++;
        }
        int modeCount = 0;
        for (int c : counts) if (c > modeCount) modeCount = c;
        return modeCount;
    }

    private static void put(Map<SignalType, Float> out, SignalType type, float value) {
        if (value > 0.0001f) out.put(type, clamp(value));
    }

    public static float clamp(float v) {
        return v < 0f ? 0f : Math.min(1f, v);
    }
}
