/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

/** Reasons a chunk can be flagged by the suspicion engine. */
public enum SuspicionClass {
    UNNATURAL_PATTERNS,
    HIDDEN_ROOM,
    STORAGE_CLUSTER,
    MOB_FARM,
    REDSTONE_CONTRAPTION,
    BASE_ENTRANCE,
    VAULT,
    TRAP
}
