/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixininterface;

import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

@SuppressWarnings("UnusedReturnValue")
public interface IVec3 {
    Vec3 bytw$set(double x, double y, double z);

    default Vec3 bytw$set(Vec3i vec) {
        return bytw$set(vec.getX(), vec.getY(), vec.getZ());
    }

    default Vec3 bytw$set(Vector3d vec) {
        return bytw$set(vec.x, vec.y, vec.z);
    }

    default Vec3 bytw$set(Vec3 pos) {
        return bytw$set(pos.x, pos.y, pos.z);
    }

    Vec3 bytw$setXZ(double x, double z);

    Vec3 bytw$setY(double y);
}
