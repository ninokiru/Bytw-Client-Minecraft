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

public class Spartan extends SpeedMode {

    private int groundTicks;
    private int stageTicks;
    private boolean wasOnGround;

    public Spartan() {
        super(SpeedModes.Spartan);
    }

    @Override
    public void onActivate() {
        super.onActivate();
        groundTicks = 0;
        stageTicks = 0;
        wasOnGround = mc.player.onGround();
    }

    @Override
    public void onMove(PlayerMoveEvent event) {
        if (!PlayerUtils.isMoving()) {
            stage = 0;
            stageTicks = 0;
            speed = getMoveSpeed();
            return;
        }

        boolean onGround = mc.player.onGround();
        if (onGround) groundTicks++;
        else groundTicks = 0;

        stageTicks++;

        // Spartan - strict movement checks, needs precise timing
        switch (stage) {
            case 0 -> {
                if (onGround && wasOnGround && stageTicks >= 1) {
                    ((IVec3) event.movement).meteor$setY(getHop(0.418));
                    speed = getMoveSpeed() * 1.75;
                    stage = 1;
                    stageTicks = 0;
                } else {
                    speed = getMoveSpeed();
                }
            }
            case 1 -> {
                // Air - maintain speed
                speed = getMoveSpeed() * 1.08;
                stage = 2;
            }
            case 2 -> {
                if (onGround) {
                    // Spartan checks for instant speed reset
                    speed = getMoveSpeed() * 1.2;
                    stage = 3;
                    stageTicks = 0;
                } else {
                    speed *= 0.988;
                }
            }
            case 3 -> {
                // Ground - careful acceleration
                if (groundTicks >= 2) {
                    double target = getMoveSpeed() * 1.08;
                    if (speed > target) speed *= 0.95;
                    else if (speed < target) speed = Math.min(speed * 1.015, target);
                }
                if (!onGround) {
                    stage = 1;
                    stageTicks = 0;
                }
            }
        }

        speed = Math.max(speed, getMoveSpeed());

        Vector2d change = transformStrafe(speed);

        Anchor anchor = Modules.get().get(Anchor.class);
        if (anchor.isActive() && anchor.controlMovement) {
            change.set(anchor.deltaX, anchor.deltaZ);
        }

        ((IVec3) event.movement).meteor$setXZ(change.x, change.y);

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