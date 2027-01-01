/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.movement.speed.modes;

import meteordevelopment.meteorclient.events.entity.player.PlayerMoveEvent;
import meteordevelopment.meteorclient.mixininterface.IVec3;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.movement.Anchor;
import meteordevelopment.meteorclient.systems.modules.movement.speed.SpeedMode;
import meteordevelopment.meteorclient.systems.modules.movement.speed.SpeedModes;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import org.joml.Vector2d;
import net.minecraft.client.Minecraft;

public class Matrix extends SpeedMode {

    private int groundTicks;
    private double lastDist;

    public Matrix() {
        super(SpeedModes.Matrix);
    }

    @Override
    public void onActivate() {
        super.onActivate();
        groundTicks = 0;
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

        // Matrix speed - uses low hop and precise strafe
        switch (stage) {
            case 0 -> {
                if (onGround) {
                    ((IVec3) event.movement).meteor$setY(getHop(settings.matrixStrict.get() ? 0.38 : 0.41));
                    speed = getMoveSpeed() * 1.7;
                    stage = 1;
                } else {
                    speed = getMoveSpeed();
                }
            }
            case 1 -> {
                // Air strafe - Matrix checks for consistent speed
                speed = getMoveSpeed() * 1.15;
                stage = 2;
            }
            case 2 -> {
                if (onGround) {
                    // Strict timing required
                    speed = getMoveSpeed() * (settings.matrixStrict.get() ? 1.25 : 1.35);
                    stage = 3;
                } else {
                    speed *= 0.985;
                }
            }
            case 3 -> {
                // Ground - maintain speed carefully
                if (groundTicks >= 3) {
                    double targetSpeed = getMoveSpeed() * 1.1;
                    if (speed > targetSpeed) speed *= 0.97;
                    else if (speed < targetSpeed) speed = Math.min(speed * 1.02, targetSpeed);
                }
                if (!onGround) stage = 1;
            }
        }

        speed = Math.max(speed, getMoveSpeed());

        // Distance tracking for anti-cheat
        lastDist = distance;

        Vector2d change = transformStrafe(speed);

        Anchor anchor = Modules.get().get(Anchor.class);
        if (anchor.isActive() && anchor.controlMovement) {
            change.set(anchor.deltaX, anchor.deltaZ);
        }

        ((IVec3) event.movement).meteor$setXZ(change.x, change.y);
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