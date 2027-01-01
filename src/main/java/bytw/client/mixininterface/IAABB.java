/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixininterface;

import net.minecraft.core.BlockPos;

public interface IAABB {
    void bytw$expand(double v);

    void bytw$set(double x1, double y1, double z1, double x2, double y2, double z2);

    default void bytw$set(BlockPos pos) {
        bytw$set(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
    }
}
