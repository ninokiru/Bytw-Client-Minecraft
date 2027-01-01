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

public class Custom extends SpeedMode {

    private int groundTicks;
    private int stageTicks;
    private boolean wasOnGround;

    public Custom() {
        super(SpeedModes.Custom);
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

        double baseSpeed = getMoveSpeed();
        double jumpHeight = settings.customJumpHeight.get();
        double strafeAccel = settings.customStrafeAccel.get();
        boolean autoJump = settings.customAutoJump.get();
        boolean groundSpoof = settings.customGroundSpoof.get();

        // Custom mode - fully configurable
        switch (stage) {
            case 0 -> {
                if (onGround && wasOnGround && (autoJump || mc.options.keyJump.isDown())) {
                    ((IVec3) event.movement).bytw$setY(getHop(jumpHeight));
                    speed = baseSpeed * 1.5;
                    stage = 1;
                    stageTicks = 0;
                } else {
                    speed = baseSpeed;
                }
            }
            case 1 -> {
                // Air strafe with configurable acceleration
                speed = Math.min(speed + strafeAccel, baseSpeed * 1.3);
                stage = 2;
            }
            case 2 -> {
                if (onGround) {
                    speed = baseSpeed * 1.2;
                    stage = 3;
                    stageTicks = 0;
                } else {
                    speed *= 0.99;
                }
            }
            case 3 -> {
                // Ground movement with configurable acceleration
                if (groundTicks >= 1) {
                    double target = baseSpeed * 1.05;
                    if (speed > target) speed *= 0.98;
                    else if (speed < target) speed = Math.min(speed * (1.0 + strafeAccel), target);
                }
                if (!onGround) {
                    stage = autoJump ? 1 : 0;
                    stageTicks = 0;
                }
            }
        }

        // Ground spoof - spoof onGround for anti-cheat
        if (groundSpoof && !onGround && groundTicks == 0) {
            mc.player.setOnGround(true);
        }

        speed = Math.max(speed, baseSpeed);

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