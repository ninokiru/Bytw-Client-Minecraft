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
import net.minecraft.world.effect.MobEffects;

public class Hypixel extends SpeedMode {

    private boolean wasOnGround;
    private int groundTicks;
    private int airTicks;

    public Hypixel() {
        super(SpeedModes.Hypixel);
    }

    @Override
    public void onActivate() {
        super.onActivate();
        wasOnGround = mc.player.onGround();
        groundTicks = 0;
        airTicks = 0;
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

        if (!onGround) airTicks++;
        else airTicks = 0;

        // Hypixel speed logic - uses a modified strafe with specific timings
        switch (stage) {
            case 0 -> {
                if (onGround && wasOnGround) {
                    // First jump
                    ((IVec3) event.movement).meteor$setY(getHop(0.42));
                    speed = getMoveSpeed() * 1.8;
                    stage = 1;
                } else {
                    speed = getMoveSpeed();
                }
            }
            case 1 -> {
                // Air strafe
                speed = getMoveSpeed() * 1.2;
                stage = 2;
            }
            case 2 -> {
                if (onGround) {
                    // Landed - reset
                    speed = getMoveSpeed() * 1.4;
                    stage = 3;
                } else {
                    speed *= 0.99;
                }
            }
            case 3 -> {
                // Ground movement
                if (groundTicks >= 2) {
                    speed = Math.max(getMoveSpeed(), speed * 0.95);
                }
                if (!onGround) {
                    stage = 1;
                }
            }
        }

        // Apply speed limit
        speed = Math.max(speed, getMoveSpeed());

        // Transform strafe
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

    @Override
    public void onRubberband() {
        super.onRubberband();
        stage = 0;
        groundTicks = 0;
        airTicks = 0;
    }
}