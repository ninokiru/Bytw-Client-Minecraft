/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

/**
 * Coarse block classification used by every PT analysis pass.
 *
 * The PT algorithms never touch a live world directly — they read a
 * {@link KindSource}, which returns a {@code BlockKind} per position. That
 * keeps the analysis pure (no Minecraft runtime needed to test it) and makes
 * the per-pass cost predictable: one classification per block instead of a
 * registry lookup per heuristic.
 */
public enum BlockKind {
    AIR,
    NATURAL,
    CRAFTED,
    STORAGE,
    SPAWNER,
    VALUABLE,
    REDSTONE,
    FARM,
    TRAP,
    FLUID,
    /** Deepslate placed along the X axis — never generated naturally (natural is Y). */
    DEEPSLATE_X,
    /** Deepslate placed along the Y axis — the natural orientation. */
    DEEPSLATE_Y,
    /** Deepslate placed along the Z axis — never generated naturally. */
    DEEPSLATE_Z,
    BEDROCK,
    DEBRIS,
    OTHER;

    public boolean isDeepslate() {
        return this == DEEPSLATE_X || this == DEEPSLATE_Y || this == DEEPSLATE_Z;
    }

    public boolean isRotatedDeepslate() {
        return this == DEEPSLATE_X || this == DEEPSLATE_Z;
    }

    public boolean isAir() {
        return this == AIR;
    }
}
