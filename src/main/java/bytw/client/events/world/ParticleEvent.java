/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.events.world;

import bytw.client.events.Cancellable;
import net.minecraft.core.particles.ParticleOptions;

public class ParticleEvent extends Cancellable {
    private static final ParticleEvent INSTANCE = new ParticleEvent();

    public ParticleOptions particle;
    /** World-space spawn position of the particle. */
    public double x, y, z;

    public static ParticleEvent get(ParticleOptions particle) {
        return get(particle, 0, 0, 0);
    }

    public static ParticleEvent get(ParticleOptions particle, double x, double y, double z) {
        INSTANCE.setCancelled(false);
        INSTANCE.particle = particle;
        INSTANCE.x = x;
        INSTANCE.y = y;
        INSTANCE.z = z;
        return INSTANCE;
    }
}
