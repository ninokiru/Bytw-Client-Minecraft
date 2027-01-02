/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

/** Primary classification of a scanned chunk. */
public enum ChunkType {
    BASE("Base", "Player base or shelter"),
    FARM("Farm", "Automated or manual farm"),
    SPAWNER("Spawner", "Mob spawner or spawner farm"),
    STORAGE("Storage", "Chest room or vault"),
    TRAP("Trap", "Trap or defensive structure"),
    INFRASTRUCTURE("Infrastructure", "Roads, bridges, railways"),
    NATURAL("Natural", "Unmodified terrain"),
    UNKNOWN("Unknown", "Not enough evidence to classify");

    private final String displayName;
    private final String description;

    ChunkType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
