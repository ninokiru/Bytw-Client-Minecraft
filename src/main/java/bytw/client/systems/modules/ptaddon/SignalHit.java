/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

/** A single signal contribution produced by an event classifier. */
public record SignalHit(SignalType type, float strength) {
}
