/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.movement.speed;

public enum SpeedModes {
    Vanilla("Vanilla", "Basic vanilla speed. Works everywhere."),
    Strafe("Strafe", "Basic strafe speed. Low bypass."),
    Hypixel("Hypixel", "Optimized for Hypixel anticheat."),
    Matrix("Matrix", "Optimized for Matrix anticheat."),
    Vulcan("Vulcan", "Optimized for Vulcan anticheat."),
    Spartan("Spartan", "Optimized for Spartan anticheat."),
    AAC("AAC", "Optimized for AAC anticheat."),
    Mineplex("Mineplex", "Optimized for Mineplex anticheat."),
    Custom("Custom", "Fully customizable speed mode.");

    private final String name;
    private final String description;

    SpeedModes(String name, String description) {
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