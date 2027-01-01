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

public class Vulcan extends SpeedMode {

    private int groundTicks;
    private int hops;
    private boolean lastOnGround;

    public Vulcan() {
        super(SpeedModes.Vulcan);
    }

    @Override
    public void onActivate() {
        super.onActivate();
        groundTicks = 0;
        hops = 0;
        lastOnGround = mc.player.onGround();
    }

    @Override
    public void onMove(PlayerMoveEvent event) {
        if (!PlayerUtils.isMoving()) {
            stage = 0;
            speed = getMoveSpeed();
            hops = 0;
            return;
        }

        boolean onGround = mc.player.onGround();
        if (onGround) groundTicks++;
        else groundTicks = 0;

        // Vulcan - uses bhop with specific timing
        if (settings.vulcanBhop.get()) {
            switch (stage) {
                case 0 -> {
                    if (onGround && lastOnGround && hops < 5) {
                        ((IVec3) event.movement).meteor$setY(getHop(0.415));
                        speed = getMoveSpeed() * 1.65;
                        hops++;
                        stage = 1;
                    } else if (!onGround) {
                        speed = getMoveSpeed();
                    } else if (hops >= 5) {
                        hops = 0;
                        stage = 3;
                    }
                }
                case 1 -> {
                    speed = getMoveSpeed() * 1.1;
                    stage = 2;
                }
                case 2 -> {
                    if (onGround) {
                        speed = getMoveSpeed() * 1.25;
                        stage = 3;
                    } else {
                        speed *= 0.99;
                    }
                }
                case 3 -> {
                    if (groundTicks >= 2) {
                        double target = getMoveSpeed() * 1.05;
                        if (speed > target) speed *= 0.96;
                        else speed = Math.min(speed * 1.03, target);
                    }
                    if (!onGround) {
                        stage = 0;
                    }
                }
            }
        } else {
            // Non-bhop mode - similar to Matrix but different values
            switch (stage) {
                case 0 -> {
                    if (onGround) {
                        ((IVec3) event.movement).meteor$setY(getHop(0.40));
                        speed = getMoveSpeed() * 1.7;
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
                        speed = getMoveSpeed() * 1.3;
                        stage = 3;
                    } else {
                        speed *= 0.988;
                    }
                }
                case 3 -> {
                    if (groundTicks >= 2) {
                        double target = getMoveSpeed() * 1.1;
                        if (speed > target) speed *= 0.97;
                        else speed = Math.min(speed * 1.02, target);
                    }
                    if (!onGround) stage = 1;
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

        lastOnGround = onGround;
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