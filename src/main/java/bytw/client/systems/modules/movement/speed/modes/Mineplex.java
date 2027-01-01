/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.movement.speed.modes;

import bytw.client.events.entity.player.PlayerMoveEvent;
import bytw.client.mixininterface.IVec3;
import bytw.client.systems.modules.Modules;
import bytw.client.systems.modules.movement.Anchor;
import bytw.client.systems.modules.movement.speed.SpeedMode;
import bytw.client.systems.modules.movement.speed.SpeedModes;
import bytw.client.utils.player.PlayerUtils;
import org.joml.Vector2d;
import net.minecraft.client.Minecraft;

public class Mineplex extends SpeedMode {

    private int groundTicks;
    private boolean wasOnGround;

    public Mineplex() {
        super(SpeedModes.Mineplex);
    }

    @Override
    public void onActivate() {
        super.onActivate();
        groundTicks = 0;
        wasOnGround = mc.player.onGround();
    }

    @Override
    public void onMove(PlayerMoveEvent event) {
        if (!PlayerUtils.isMoving()) {
            stage = 0;
            speed = getMoveSpeed();
            return;
        }

        boolean onGround = mc.player.onGround();
        if (onGround) groundTicks++;
        else groundTicks = 0;

        // Mineplex - similar to Hypixel but different values
        switch (stage) {
            case 0 -> {
                if (onGround && wasOnGround) {
                    ((IVec3) event.movement).bytw$setY(getHop(0.418));
                    speed = getMoveSpeed() * 1.8;
                    stage = 1;
                } else {
                    speed = getMoveSpeed();
                }
            }
            case 1 -> {
                speed = getMoveSpeed() * 1.12;
                stage = 2;
            }
            case 2 -> {
                if (onGround) {
                    speed = getMoveSpeed() * 1.25;
                    stage = 3;
                } else {
                    speed *= 0.988;
                }
            }
            case 3 -> {
                if (groundTicks >= 2) {
                    double target = getMoveSpeed() * 1.1;
                    if (speed > target) speed *= 0.97;
                    else speed = Math.min(speed * 1.025, target);
                }
                if (!onGround) stage = 1;
            }
        }

        speed = Math.max(speed, getMoveSpeed());

        Vector2d change = transformStrafe(speed);

        Anchor anchor = Modules.get().get(Anchor.class);
        if (anchor.isActive() && anchor.controlMovement) {
            change.set(anchor.deltaX, anchor.deltaZ);
        }

        ((IVec3) event.movement).bytw$setXZ(change.x, change.y);

        wasOnGround = onGround;
    }

    public static Vector2d transformStrafe(double speed) {
        Minecraft mc = Minecraft.getInstance();
        float forward = Math.signum(mc.player.input.getMoveVector().y);
        float side = Math.signum(mc.player.input.getMoveVector().x);
        float yaw = mc.player.getYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));

        if (forward == 0.0f && side == 0.0f) return new Vector2d();

        float strafe = 90 * side;
        if (forward != 0) strafe *= forward * 0.5f;

        yaw = yaw - strafe;
        if (forward < 0) yaw -= 180;
        double yawRadians = Math.toRadians(yaw);

        return new Vector2d(-Math.sin(yawRadians) * speed, Math.cos(yawRadians) * speed);
    }

    @Override
    public void onTick() {
        distance = Math.sqrt((mc.player.getX() - mc.player.xo) * (mc.player.getX() - mc.player.xo) + (mc.player.getZ() - mc.player.zo) * (mc.player.getZ() - mc.player.zo));
    }
}