/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.ptaddon;

/**
 * Signal types for PT Base Finder anomaly detection.
 * These represent different types of world modifications that leave traces.
 */
public enum SignalType {
    HEIGHTMAP("Heightmap", "Detects heightmap modifications from building/terraforming"),
    SECTION_RESEND("Section Resend", "Detects chunk section resends from block changes"),
    FLUID_BOUNDARY("Fluid Boundary", "Detects fluid flow boundaries and changes"),
    REDSTONE_BOUNDARY("Redstone Boundary", "Detects redstone signal boundaries and contraptions"),
    MICRO_LAG("Micro Lag", "Detects micro-lag spikes from entity/tick processing"),
    PURE_BLOCK_UPDATE("Pure Block Update", "Detects raw block state changes"),

    // Additional signal types
    ENTITY_ACTIVITY("Entity Activity", "Detects unusual entity concentrations"),
    CONTAINER_ACCESS("Container Access", "Detects chest/container opening patterns"),
    EXPLOSION_TRACE("Explosion Trace", "Detects past explosion crater patterns"),
    MOB_SPAWNER("Mob Spawner", "Detects active mob spawner areas"),
    FARM_ACTIVITY("Farm Activity", "Detects automated farm signatures");

    private final String name;
    private final String description;

    SignalType(String name, String description) {
        this.name = name;
        this.description = description;
    }

    @Override
    public String toString() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}