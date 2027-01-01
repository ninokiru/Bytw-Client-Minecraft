/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.movement;

import meteordevelopment.meteorclient.events.entity.player.PlayerMoveEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixin.LocalPlayerAccessor;
import meteordevelopment.meteorclient.mixin.ServerboundMovePlayerPacketAccessor;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.entity.EntityUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

public class Flight extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgAntiKick = settings.createGroup("Anti Kick");
    private final SettingGroup sgHumanizer = settings.createGroup("Humanizer");

    private final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("The mode for Flight.")
        .defaultValue(Mode.Motion)
        .onChanged(mode -> {
            if (!isActive() || !Utils.canUpdate()) return;
            if (mode == Mode.Creative) abilitiesOff();
        })
        .build()
    );

    private final Setting<Double> speed = sgGeneral.add(new DoubleSetting.Builder()
        .name("speed")
        .description("Your speed when flying.")
        .defaultValue(1.0)
        .min(0.0)
        .sliderMax(10)
        .visible(() -> mode.get() != Mode.Creative)
        .build()
    );

    private final Setting<Double> verticalSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("vertical-speed")
        .description("Vertical speed multiplier.")
        .defaultValue(1.0)
        .min(0.0)
        .sliderMax(5)
        .visible(() -> mode.get() != Mode.Creative)
        .build()
    );

    private final Setting<Boolean> noSneak = sgGeneral.add(new BoolSetting.Builder()
        .name("no-sneak")
        .description("Prevents you from sneaking while flying.")
        .defaultValue(false)
        .visible(() -> mode.get() == Mode.Motion || mode.get() == Mode.Velocity)
        .build()
    );

    private final Setting<Boolean> autoWalk = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-walk")
        .description("Automatically moves you forward when flying.")
        .defaultValue(false)
        .visible(() -> mode.get() != Mode.Creative)
        .build()
    );

    // Humanizer settings
    private final Setting<Boolean> humanize = sgHumanizer.add(new BoolSetting.Builder()
        .name("humanize")
        .description("Adds small random variations to movement to appear more human.")
        .defaultValue(true)
        .visible(() -> mode.get() != Mode.Creative)
        .build()
    );

    private final Setting<Double> yawJitter = sgHumanizer.add(new DoubleSetting.Builder()
        .name("yaw-jitter")
        .description("Random yaw variation in degrees.")
        .defaultValue(0.5)
        .min(0)
        .sliderMax(5)
        .visible(() -> humanize.get() && mode.get() != Mode.Creative)
        .build()
    );

    private final Setting<Double> pitchJitter = sgHumanizer.add(new DoubleSetting.Builder()
        .name("pitch-jitter")
        .description("Random pitch variation in degrees.")
        .defaultValue(0.3)
        .min(0)
        .sliderMax(3)
        .visible(() -> humanize.get() && mode.get() != Mode.Creative)
        .build()
    );

    private final Setting<Double> speedVariance = sgHumanizer.add(new DoubleSetting.Builder()
        .name("speed-variance")
        .description("Random speed variation percentage.")
        .defaultValue(0.05)
        .min(0)
        .sliderMax(0.3)
        .visible(() -> humanize.get() && mode.get() != Mode.Creative)
        .build()
    );

    private final Setting<Integer> packetDelay = sgHumanizer.add(new IntSetting.Builder()
        .name("packet-delay")
        .description("Minimum ticks between position packets (Packet mode only).")
        .defaultValue(2)
        .min(1)
        .sliderMax(10)
        .visible(() -> mode.get() == Mode.Packet)
        .build()
    );

    private final Setting<AntiKickMode> antiKickMode = sgAntiKick.add(new EnumSetting.Builder<AntiKickMode>()
        .name("mode")
        .description("The mode for anti kick.")
        .defaultValue(AntiKickMode.Motion)
        .visible(() -> mode.get() != Mode.Creative)
        .build()
    );

    private final Setting<Integer> antiKickDelay = sgAntiKick.add(new IntSetting.Builder()
        .name("delay")
        .description("Delay in ticks between anti-kick actions.")
        .defaultValue(60)
        .min(20)
        .sliderMax(300)
        .visible(() -> mode.get() != Mode.Creative && antiKickMode.get() != AntiKickMode.None)
        .build()
    );

    private final Setting<Double> antiKickFallDistance = sgAntiKick.add(new DoubleSetting.Builder()
        .name("fall-distance")
        .description("How far to fall down to reset floating ticks.")
        .defaultValue(0.03125)
        .min(0.01)
        .sliderMax(0.05)
        .visible(() -> mode.get() != Mode.Creative && antiKickMode.get() != AntiKickMode.None)
        .build()
    );

    // State
    private int antiKickTimer;
    private int antiKickRestoreTimer = 0;
    private double antiKickRestoreY = 0;
    private float lastYaw;
    private double lastPacketY = Double.MAX_VALUE;
    private boolean wasFlying;
    private int packetTicks = 0;
    private final Random random = new Random();

    public Flight() {
        super(Categories.Movement, "flight", "Allows you to fly in survival mode.");
    }

    @Override
    public void onActivate() {
        antiKickTimer = 0;
        lastPacketY = Double.MAX_VALUE;
        wasFlying = false;

        if (mode.get() == Mode.Creative && !mc.player.isSpectator()) {
            mc.player.getAbilities().flying = true;
            if (mc.player.getAbilities().instabuild) return;
            mc.player.getAbilities().mayfly = true;
            onPostTick(null); // Apply immediately
        }
    }

    @Override
    public void onDeactivate() {
        if (mode.get() == Mode.Creative && !mc.player.isSpectator()) {
            abilitiesOff();
        }
        mc.player.getAbilities().flying = false;
        mc.player.setOnGround(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onPreTick(TickEvent.Pre event) {
        float currentYaw = mc.player.getYRot();
        
        // Humanizer pitch jitter
        if (humanize.get() && pitchJitter.get() > 0) {
            float pitchChange = (random.nextFloat() - 0.5f) * pitchJitter.get().floatValue() * 2;
            mc.player.setXRot(mc.player.getXRot() + pitchChange);
        }
        
        // Anti-kick yaw jitter
        if (mc.player.fallDistance >= 3f && currentYaw == lastYaw && mc.player.getDeltaMovement().length() < 0.003) {
            mc.player.setYRot(currentYaw + 0.001f);
        }
        lastYaw = currentYaw;
    }

    @EventHandler
    private void onPostTick(TickEvent.Post event) {
        if (!Utils.canUpdate()) return;

        // Anti-kick restore timer
        if (antiKickRestoreTimer > 0) {
            antiKickRestoreTimer--;
            if (antiKickRestoreTimer == 0 && antiKickRestoreY > 0) {
                mc.player.setPos(mc.player.getX(), antiKickRestoreY, mc.player.getZ());
                antiKickRestoreY = 0;
            }
        }

        // Anti-kick timer
        if (antiKickTimer > 0) antiKickTimer--;

        if (mode.get() == Mode.Creative) {
            if (!mc.player.isSpectator()) {
                mc.player.getAbilities().setFlyingSpeed(speed.get().floatValue() * 0.1f);
                mc.player.getAbilities().flying = true;
                if (!mc.player.getAbilities().instabuild) {
                    mc.player.getAbilities().mayfly = true;
                }
            }
            return;
        }

        // Non-creative modes
        mc.player.getAbilities().flying = false;

        // Auto walk
        if (autoWalk.get() && mc.options.keyUp.isDown()) {
            Vec3 forward = Vec3.directionFromRotation(0, mc.player.getYRot()).scale(speed.get() * 0.1);
            mc.player.setDeltaMovement(forward.x, mc.player.getDeltaMovement().y, forward.z);
        }

        // Handle movement
        Vec3 vel = mc.player.getDeltaMovement();

        // Apply humanizer variance to speed
        double currentSpeed = speed.get();
        if (humanize.get() && speedVariance.get() > 0) {
            double variance = speedVariance.get();
            currentSpeed *= (1.0 + (random.nextDouble() - 0.5) * 2 * variance);
        }

        switch (mode.get()) {
            case Motion -> {
                // Modern motion-based flight (bypasses most ACs)
                double moveSpeed = currentSpeed * 0.05;
                double verticalMult = verticalSpeed.get();

                Vec3 input = getMovementInput();
                if (input.length() > 0) {
                    vel = new Vec3(input.x * moveSpeed, vel.y, input.z * moveSpeed);
                } else {
                    vel = new Vec3(0, vel.y, 0);
                }

                if (mc.options.keyJump.isDown()) {
                    vel = new Vec3(vel.x, moveSpeed * verticalMult, vel.z);
                } else if (mc.options.keyShift.isDown()) {
                    vel = new Vec3(vel.x, -moveSpeed * verticalMult, vel.z);
                } else {
                    // Maintain Y velocity for smooth flight
                    vel = new Vec3(vel.x, Math.clamp(vel.y, -0.1, 0.1), vel.z);
                }

                if (noSneak.get()) mc.player.setOnGround(false);
            }

            case Velocity -> {
                // Legacy velocity mode
                mc.player.setDeltaMovement(0, 0, 0);
                double mult = verticalSpeed.get();
                if (mc.options.keyJump.isDown())
                    vel = vel.add(0, currentSpeed * mult, 0);
                if (mc.options.keyShift.isDown())
                    vel = vel.subtract(0, currentSpeed * mult, 0);
                if (noSneak.get()) mc.player.setOnGround(false);
            }

            case Packet -> {
                // Packet flight - respects packet-delay setting
                packetTicks++;
                if (packetTicks >= packetDelay.get()) {
                    packetTicks = 0;
                    
                    double moveSpeed = currentSpeed * 0.3;
                    Vec3 input = getMovementInput();
                    Vec3 pos = mc.player.position();

                    if (input.length() > 0) {
                        pos = pos.add(input.x * moveSpeed, 0, input.z * moveSpeed);
                    }

                    if (mc.options.keyJump.isDown()) pos = pos.add(0, moveSpeed * verticalSpeed.get(), 0);
                    if (mc.options.keyShift.isDown()) pos = pos.subtract(0, moveSpeed * verticalSpeed.get(), 0);

                    mc.player.setPos(pos.x, pos.y, pos.z);
                    mc.player.setOnGround(false);
                }
            }
        }

        mc.player.setDeltaMovement(vel);

        // Anti-kick (less frequent)
        if (antiKickMode.get() != AntiKickMode.None && antiKickTimer <= 0) {
            antiKickTimer = antiKickDelay.get();
            performAntiKick();
        }
    }

    private void performAntiKick() {
        if (!Utils.canUpdate() || mc.player.isSpectator()) return;

        switch (antiKickMode.get()) {
            case Motion -> {
                // Drop slightly then restore Y
                double currentY = mc.player.getY();
                mc.player.setPos(mc.player.getX(), currentY - antiKickFallDistance.get(), mc.player.getZ());
                mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, -0.1, mc.player.getDeltaMovement().z);

                // Schedule restore
                antiKickRestoreY = currentY;
                antiKickRestoreTimer = 2;
            }
            case Packet -> {
                // Use packet to reset floating ticks (less frequently)
                ((LocalPlayerAccessor) mc.player).meteor$setPositionReminder(20);
            }
            case Rotate -> {
                // Small random yaw change (humanized)
                float yawChange = humanize.get() ? (random.nextFloat() - 0.5f) * yawJitter.get().floatValue() * 2 : 0.01f;
                mc.player.setYRot(mc.player.getYRot() + yawChange);
            }
        }
    }

    private Vec3 getMovementInput() {
        double forward = 0;
        double strafe = 0;

        if (mc.options.keyUp.isDown()) forward = 1;
        if (mc.options.keyDown.isDown()) forward = -1;
        if (mc.options.keyLeft.isDown()) strafe = -1;
        if (mc.options.keyRight.isDown()) strafe = 1;

        if (forward != 0 || strafe != 0) {
            float yaw = mc.player.getYRot();
            
            // Add humanizer yaw jitter
            if (humanize.get() && yawJitter.get() > 0) {
                yaw += (random.nextFloat() - 0.5f) * yawJitter.get().floatValue() * 2;
            }
            
            double sin = Math.sin(Math.toRadians(yaw + 90));
            double cos = Math.cos(Math.toRadians(yaw + 90));

            double x = forward * cos + strafe * sin;
            double z = forward * sin - strafe * cos;

            double len = Math.sqrt(x * x + z * z);
            return new Vec3(x / len, 0, z / len);
        }

        return Vec3.ZERO;
    }

    private boolean verticalSpeedMatch = false; // Legacy setting for Velocity mode

    @EventHandler
    private void onSendPacket(PacketEvent.Send event) {
        if (!(event.packet instanceof ServerboundMovePlayerPacket packet) || mode.get() == Mode.Creative)
            return;

        double currentY = packet.getY(Double.MAX_VALUE);

        // Anti-kick packet manipulation
        if (antiKickMode.get() == AntiKickMode.Packet && antiKickTimer <= 0) {
            if (lastPacketY != Double.MAX_VALUE && shouldFlyDown(currentY, lastPacketY) && EntityUtils.isOnAir(mc.player)) {
                ((ServerboundMovePlayerPacketAccessor) packet).meteor$setY(lastPacketY - antiKickFallDistance.get());
            }
        }

        if (currentY != Double.MAX_VALUE) {
            lastPacketY = currentY;
        } else if (antiKickMode.get() == AntiKickMode.Packet) {
            // Convert to Pos/Rot packet to have Y
            ServerboundMovePlayerPacket fullPacket;
            if (packet.hasRotation()) {
                fullPacket = new ServerboundMovePlayerPacket.PosRot(
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    packet.getYRot(0), packet.getXRot(0),
                    packet.isOnGround(), mc.player.horizontalCollision
                );
            } else {
                fullPacket = new ServerboundMovePlayerPacket.Pos(
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    packet.isOnGround(), mc.player.horizontalCollision
                );
            }
            event.cancel();
            antiKickPacket(fullPacket, mc.player.getY());
            mc.getConnection().send(fullPacket);
        }
    }

    private void antiKickPacket(ServerboundMovePlayerPacket packet, double currentY) {
        if (antiKickTimer <= 0 && lastPacketY != Double.MAX_VALUE && shouldFlyDown(currentY, lastPacketY) && EntityUtils.isOnAir(mc.player)) {
            ((ServerboundMovePlayerPacketAccessor) packet).meteor$setY(lastPacketY - antiKickFallDistance.get());
        } else {
            lastPacketY = currentY;
        }
    }

    private boolean shouldFlyDown(double currentY, double lastY) {
        if (currentY >= lastY) return true;
        return lastY - currentY < antiKickFallDistance.get();
    }

    @EventHandler
    private void onReceivePacket(PacketEvent.Receive event) {
        if (!(event.packet instanceof ClientboundPlayerAbilitiesPacket packet) || mode.get() != Mode.Creative) return;
        event.cancel(); // Cancel packet so fly won't be toggled by server

        mc.player.getAbilities().invulnerable = packet.isInvulnerable();
        mc.player.getAbilities().instabuild = packet.canInstabuild();
        mc.player.getAbilities().setWalkingSpeed(packet.getWalkingSpeed());
    }

    private void abilitiesOff() {
        mc.player.getAbilities().flying = false;
        mc.player.getAbilities().setFlyingSpeed(0.05f);
        if (mc.player.getAbilities().instabuild) return;
        mc.player.getAbilities().mayfly = false;
    }

    public float getFlyingSpeed() {
        if (!isActive() || mode.get() != Mode.Velocity) return -1;
        return speed.get().floatValue() * (mc.player.isSprinting() ? 15f : 10f);
    }

    public boolean noSneak() {
        return isActive() && (mode.get() == Mode.Velocity || mode.get() == Mode.Motion) && noSneak.get();
    }

    public enum Mode {
        Creative("Creative", "Uses creative flight abilities. Requires permissions."),
        Motion("Motion", "Modern motion-based flight. Best for most anti-cheats."),
        Velocity("Velocity", "Legacy velocity-based flight."),
        Packet("Packet", "Packet manipulation flight. High bypass but risky.");

        private final String name;
        private final String description;

        Mode(String name, String description) {
            this.name = name;
            this.description = description;
        }

        @Override
        public String toString() {
            return name;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum AntiKickMode {
        None("None", "No anti-kick."),
        Motion("Motion", "Drops slightly to reset floating ticks."),
        Packet("Packet", "Manipulates Y in position packets."),
        Rotate("Rotate", "Small yaw changes to prevent kick.");

        private final String name;
        private final String description;

        AntiKickMode(String name, String description) {
            this.name = name;
            this.description = description;
        }

        @Override
        public String toString() {
            return name;
        }

        public String getDescription() {
            return description;
        }
    }
}