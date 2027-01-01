/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.utils.world;

public enum Dimension {
    Overworld,
    Nether,
    End;

    public Dimension opposite() {
        return switch (this) {
            case Overworld -> Nether;
            case Nether -> Overworld;
            default -> this;
        };
    }

    public String toIdentifier() {
        return switch (this) {
            case Nether -> "minecraft:the_nether";
            case End -> "minecraft:the_end";
            default -> "minecraft:overworld";
        };
    }
}
