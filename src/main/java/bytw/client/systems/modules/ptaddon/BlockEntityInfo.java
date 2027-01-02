/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

/**
 * Minimal block entity descriptor. {@code type} is the registry path
 * (for example {@code chest}, {@code spawner}).
 */
public record BlockEntityInfo(String type, int x, int y, int z) {
}
