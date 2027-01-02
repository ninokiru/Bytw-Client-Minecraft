/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

/**
 * Suspicion scoring pass.
 *
 * <ul>
 *   <li>depth 0 (fast) — surface only: heightmap patterns, storage/spawner counts.</li>
 *   <li>depth 1 (balanced) — full block scan including neighbour-sensitive metrics.</li>
 *   <li>depth 2 (deep) — balanced plus block entity and deepslate/debris evidence.</li>
 * </ul>
 *
 * The {@code flags} bitmask enables individual detectors; pass
 * {@link #ALL_FLAGS} to run all of them.
 */
public final class SusChunkAnalyzer {
    private SusChunkAnalyzer() {}

    public static final int FLAG_UNNATURAL = 1;
    public static final int FLAG_HIDDEN_ROOMS = 2;
    public static final int FLAG_STORAGE_CLUSTERS = 4;
    public static final int FLAG_MOB_FARMS = 8;
    public static final int FLAG_REDSTONE = 16;
    public static final int ALL_FLAGS = FLAG_UNNATURAL | FLAG_HIDDEN_ROOMS | FLAG_STORAGE_CLUSTERS
        | FLAG_MOB_FARMS | FLAG_REDSTONE;

    public static SusResult analyze(KindSource src, int chunkX, int chunkZ, int depth, int flags) {
        boolean fast = depth <= 0;
        boolean deep = depth >= 2;

        ChunkStats st = ChunkScan.scan(src, chunkX, chunkZ, !fast);

        EnumMap<SuspicionClass, Float> scores = new EnumMap<>(SuspicionClass.class);

        if ((flags & FLAG_UNNATURAL) != 0) {
            float h = ChunkSignals.heightmapScore(st);
            // Straight-line runs: an entire row (or column) of columns at one
            // height is a wall/road/floor edge, never natural terrain.
            int straight = straightRuns(st);
            float v = ChunkSignals.clamp(h * 0.5f + straight * 0.2f);
            if (v > 0f) scores.put(SuspicionClass.UNNATURAL_PATTERNS, v);
        }

        if (!fast && (flags & FLAG_HIDDEN_ROOMS) != 0) {
            float v = ChunkSignals.clamp(st.enclosedAir * 0.02f + (st.enclosedAir >= 8 ? 0.25f : 0f));
            if (v > 0f) scores.put(SuspicionClass.HIDDEN_ROOM, v);
        }

        if ((flags & FLAG_STORAGE_CLUSTERS) != 0) {
            float v = ChunkSignals.clamp(st.storage * 0.03f + (st.storage >= 4 ? 0.2f : 0f));
            if (v > 0f) scores.put(SuspicionClass.STORAGE_CLUSTER, v);
        }

        if ((flags & FLAG_MOB_FARMS) != 0) {
            float v = ChunkSignals.clamp(st.spawner * 0.3f + st.farm * 0.02f + (st.farm >= 4 ? 0.2f : 0f));
            if (v > 0f) scores.put(SuspicionClass.MOB_FARM, v);
        }

        if (!fast && (flags & FLAG_REDSTONE) != 0) {
            float v = ChunkSignals.clamp(st.redstone * 0.02f + (st.redstone >= 6 ? 0.2f : 0f));
            if (v > 0f) scores.put(SuspicionClass.REDSTONE_CONTRAPTION, v);
        }

        // Vault + base entrance are always evaluated: they piggyback on the
        // storage/crafted counts already collected.
        float vault = ChunkSignals.clamp(st.valuable * 0.15f + (st.storage >= 2 && st.valuable >= 2 ? 0.2f : 0f));
        if (vault > 0f) scores.put(SuspicionClass.VAULT, vault);

        float entrance = ChunkSignals.clamp(st.crafted * 0.002f + (st.crafted >= 20 ? 0.2f : 0f));
        if (entrance > 0f) scores.put(SuspicionClass.BASE_ENTRANCE, entrance);

        float trap = ChunkSignals.clamp(st.trap * 0.1f + (st.trap >= 2 ? 0.2f : 0f));
        if (trap > 0f) scores.put(SuspicionClass.TRAP, trap);

        if (deep) {
            float deepBonus = ChunkSignals.clamp(st.deepslateRotated * 0.01f + st.debris * 0.05f
                + st.blockEntities * 0.005f);
            if (deepBonus > 0f && st.blockEntities > 0) {
                scores.merge(SuspicionClass.STORAGE_CLUSTER, deepBonus * 0.5f, Float::sum);
            }
        }

        float total = 0f;
        EnumSet<SuspicionClass> types = EnumSet.noneOf(SuspicionClass.class);
        for (Map.Entry<SuspicionClass, Float> e : scores.entrySet()) {
            if (e.getValue() >= 0.05f) {
                types.add(e.getKey());
                total += e.getValue();
            }
        }

        Map<String, Object> meta = new HashMap<>();
        meta.put("storage", st.storage);
        meta.put("spawner", st.spawner);
        meta.put("redstone", st.redstone);
        meta.put("farm", st.farm);
        meta.put("crafted", st.crafted);
        meta.put("enclosedAir", st.enclosedAir);
        meta.put("blockEntities", st.blockEntities);
        meta.put("depth", depth);

        return new SusResult(ChunkSignals.clamp(total), types, meta);
    }

    /** Counts full row and column runs whose columns share the exact same height. */
    private static int straightRuns(ChunkStats st) {
        int runs = 0;
        for (int z = 0; z < 16; z++) {
            int h = st.heightAt(0, z);
            boolean flat = true;
            for (int x = 1; x < 16 && flat; x++) {
                if (st.heightAt(x, z) != h) flat = false;
            }
            if (flat && h > st.minY) runs++;
        }
        for (int x = 0; x < 16; x++) {
            int h = st.heightAt(x, 0);
            boolean flat = true;
            for (int z = 1; z < 16 && flat; z++) {
                if (st.heightAt(x, z) != h) flat = false;
            }
            if (flat && h > st.minY) runs++;
        }
        return runs;
    }
}
