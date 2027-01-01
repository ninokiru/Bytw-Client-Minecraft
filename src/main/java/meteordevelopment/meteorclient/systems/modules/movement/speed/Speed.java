/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.movement.speed;

import meteordevelopment.meteorclient.events.entity.player.PlayerMoveEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.movement.Anchor;
import meteordevelopment.meteorclient.systems.modules.movement.speed.SpeedMode;
import meteordevelopment.meteorclient.systems.modules.movement.speed.SpeedModes;
import meteordevelopment.meteorclient.systems.modules.movement.speed.modes.*;
import meteordevelopment.meteorclient.systems.modules.world.Timer;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.Random;

public class Speed extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgVanilla = settings.createGroup("Vanilla");
    private final SettingGroup sgStrafe = settings.createGroup("Strafe");
    private final SettingGroup sgHypixel = settings.createGroup("Hypixel");
    private final SettingGroup sgMatrix = settings.createGroup("Matrix");
    private final SettingGroup sgVulcan = settings.createGroup("Vulcan");
    private final SettingGroup sgSpartan = settings.createGroup("Spartan");
    private final SettingGroup sgAAC = settings.createGroup("AAC");
    private final SettingGroup sgMineplex = settings.createGroup("Mineplex");
    private final SettingGroup sgCustom = settings.createGroup("Custom");
    private final SettingGroup sgHumanizer = settings.createGroup("Humanizer");

    public final Setting<SpeedModes> speedMode = sgGeneral.add(new EnumSetting.Builder<SpeedModes>()
        .name("mode")
        .description("The method of applying speed.")
        .defaultValue(SpeedModes.Vanilla)
        .onModuleActivated(speedModesSetting -> onSpeedModeChanged(speedModesSetting.get()))
        .onChanged(this::onSpeedModeChanged)
        .build()
    );

    // General settings
    public final Setting<Double> timer = sgGeneral.add(new DoubleSetting.Builder()
        .name("timer")
        .description("Timer override.")
        .defaultValue(1)
        .min(0.01)
        .sliderMin(0.01)
        .sliderMax(10)
        .build()
    );

    public final Setting<Boolean> inLiquids = sgGeneral.add(new BoolSetting.Builder()
        .name("in-liquids")
        .description("Uses speed when in lava or water.")
        .defaultValue(false)
        .build()
    );

    public final Setting<Boolean> whenSneaking = sgGeneral.add(new BoolSetting.Builder()
        .name("when-sneaking")
        .description("Uses speed when sneaking.")
        .defaultValue(false)
        .build()
    );

    public final Setting<Boolean> onGroundOnly = sgGeneral.add(new BoolSetting.Builder()
        .name("only-on-ground")
        .description("Uses speed only when standing on a block.")
        .defaultValue(false)
        .build()
    );

    // Humanizer settings
    public final Setting<Boolean> humanize = sgHumanizer.add(new BoolSetting.Builder()
        .name("humanize")
        .description("Adds small random variations to movement to appear more human.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Double> speedVariance = sgHumanizer.add(new DoubleSetting.Builder()
        .name("speed-variance")
        .description("Random speed variation percentage.")
        .defaultValue(0.03)
        .min(0)
        .sliderMax(0.2)
        .visible(humanize::get)
        .build()
    );

    public final Setting<Double> yawJitter = sgHumanizer.add(new DoubleSetting.Builder()
        .name("yaw-jitter")
        .description("Random yaw variation in degrees.")
        .defaultValue(0.3)
        .min(0)
        .sliderMax(3)
        .visible(humanize::get)
        .build()
    );

    public final Setting<Integer> tickDelay = sgHumanizer.add(new IntSetting.Builder()
        .name("tick-delay")
        .description("Random delay in ticks between speed updates (0 = every tick).")
        .defaultValue(0)
        .min(0)
        .sliderMax(5)
        .visible(humanize::get)
        .build()
    );

    // Vanilla settings
    public final Setting<Double> vanillaSpeed = sgVanilla.add(new DoubleSetting.Builder()
        .name("vanilla-speed")
        .description("The speed in blocks per second.")
        .defaultValue(5.6)
        .min(0)
        .sliderMax(20)
        .visible(() -> speedMode.get() == SpeedModes.Vanilla)
        .build()
    );

    // Strafe settings
    public final Setting<Double> strafeSpeed = sgStrafe.add(new DoubleSetting.Builder()
        .name("strafe-speed")
        .description("The speed multiplier.")
        .visible(() -> speedMode.get() == SpeedModes.Strafe)
        .defaultValue(1.6)
        .min(0)
        .sliderMax(3)
        .build()
    );

    public final Setting<Boolean> strafeSpeedLimit = sgStrafe.add(new BoolSetting.Builder()
        .name("speed-limit")
        .description("Limits your speed on servers with very strict anticheats.")
        .visible(() -> speedMode.get() == SpeedModes.Strafe)
        .defaultValue(false)
        .build()
    );

    // Hypixel settings
    public final Setting<Double> hypixelSpeed = sgHypixel.add(new DoubleSetting.Builder()
        .name("hypixel-speed")
        .description("Base speed for Hypixel mode.")
        .defaultValue(0.33)
        .min(0)
        .sliderMax(1)
        .visible(() -> speedMode.get() == SpeedModes.Hypixel)
        .build()
    );

    public final Setting<Boolean> hypixelJump = sgHypixel.add(new BoolSetting.Builder()
        .name("hypixel-jump")
        .description("Auto-jump for Hypixel mode.")
        .defaultValue(true)
        .visible(() -> speedMode.get() == SpeedModes.Hypixel)
        .build()
    );

    // Matrix settings
    public final Setting<Double> matrixSpeed = sgMatrix.add(new DoubleSetting.Builder()
        .name("matrix-speed")
        .description("Base speed for Matrix mode.")
        .defaultValue(0.32)
        .min(0)
        .sliderMax(1)
        .visible(() -> speedMode.get() == SpeedModes.Matrix)
        .build()
    );

    public final Setting<Boolean> matrixStrict = sgMatrix.add(new BoolSetting.Builder()
        .name("matrix-strict")
        .description("Stricter movement for Matrix.")
        .defaultValue(false)
        .visible(() -> speedMode.get() == SpeedModes.Matrix)
        .build()
    );

    // Vulcan settings
    public final Setting<Double> vulcanSpeed = sgVulcan.add(new DoubleSetting.Builder()
        .name("vulcan-speed")
        .description("Base speed for Vulcan mode.")
        .defaultValue(0.31)
        .min(0)
        .sliderMax(1)
        .visible(() -> speedMode.get() == SpeedModes.Vulcan)
        .build()
    );

    public final Setting<Boolean> vulcanBhop = sgVulcan.add(new BoolSetting.Builder()
        .name("vulcan-bhop")
        .description("Bunny hop for Vulcan.")
        .defaultValue(true)
        .visible(() -> speedMode.get() == SpeedModes.Vulcan)
        .build()
    );

    // Spartan settings
    public final Setting<Double> spartanSpeed = sgSpartan.add(new DoubleSetting.Builder()
        .name("spartan-speed")
        .description("Base speed for Spartan mode.")
        .defaultValue(0.34)
        .min(0)
        .sliderMax(1)
        .visible(() -> speedMode.get() == SpeedModes.Spartan)
        .build()
    );

    // AAC settings
    public final Setting<Double> aacSpeed = sgAAC.add(new DoubleSetting.Builder()
        .name("aac-speed")
        .description("Base speed for AAC mode.")
        .defaultValue(0.35)
        .min(0)
        .sliderMax(1)
        .visible(() -> speedMode.get() == SpeedModes.AAC)
        .build()
    );

    public final Setting<Boolean> aacBhop = sgAAC.add(new BoolSetting.Builder()
        .name("aac-bhop")
        .description("Bunny hop for AAC.")
        .defaultValue(true)
        .visible(() -> speedMode.get() == SpeedModes.AAC)
        .build()
    );

    // Mineplex settings
    public final Setting<Double> mineplexSpeed = sgMineplex.add(new DoubleSetting.Builder()
        .name("mineplex-speed")
        .description("Base speed for Mineplex mode.")
        .defaultValue(0.33)
        .min(0)
        .sliderMax(1)
        .visible(() -> speedMode.get() == SpeedModes.Mineplex)
        .build()
    );

    // Custom settings
    public final Setting<Double> customSpeed = sgCustom.add(new DoubleSetting.Builder()
        .name("custom-speed")
        .description("Base speed for custom mode.")
        .defaultValue(0.33)
        .min(0)
        .sliderMax(2)
        .visible(() -> speedMode.get() == SpeedModes.Custom)
        .build()
    );

    public final Setting<Double> customJumpHeight = sgCustom.add(new DoubleSetting.Builder()
        .name("custom-jump-height")
        .description("Jump height for custom mode.")
        .defaultValue(0.42)
        .min(0)
        .sliderMax(1)
        .visible(() -> speedMode.get() == SpeedModes.Custom)
        .build()
    );

    public final Setting<Double> customStrafeAccel = sgCustom.add(new DoubleSetting.Builder()
        .name("custom-strafe-accel")
        .description("Strafe acceleration for custom mode.")
        .defaultValue(0.02)
        .min(0)
        .sliderMax(0.1)
        .visible(() -> speedMode.get() == SpeedModes.Custom)
        .build()
    );

    public final Setting<Boolean> customAutoJump = sgCustom.add(new BoolSetting.Builder()
        .name("custom-auto-jump")
        .description("Auto jump for custom mode.")
        .defaultValue(true)
        .visible(() -> speedMode.get() == SpeedModes.Custom)
        .build()
    );

    public final Setting<Boolean> customGroundSpoof = sgCustom.add(new BoolSetting.Builder()
        .name("custom-ground-spoof")
        .description("Spoof ground state for custom mode.")
        .defaultValue(false)
        .visible(() -> speedMode.get() == SpeedModes.Custom)
        .build()
    );

    private SpeedMode currentMode;
    private int tickCounter = 0;
    private final Random random = new Random();

    public Speed() {
        super(Categories.Movement, "speed", "Modifies your movement speed when moving on the ground.");

        onSpeedModeChanged(speedMode.get());
    }

    @Override
    public void onActivate() {
        currentMode.onActivate();
        tickCounter = 0;
    }

    @Override
    public void onDeactivate() {
        Modules.get().get(Timer.class).setOverride(Timer.OFF);
        currentMode.onDeactivate();
    }

    @EventHandler
    private void onPlayerMove(PlayerMoveEvent event) {
        if (event.type != MoverType.SELF || stopSpeed()) return;

        // Humanizer tick delay
        if (humanize.get() && tickDelay.get() > 0) {
            tickCounter++;
            if (tickCounter < tickDelay.get()) return;
            tickCounter = 0;
        }

        if (timer.get() != Timer.OFF) {
            Modules.get().get(Timer.class).setOverride(PlayerUtils.isMoving() ? timer.get() : Timer.OFF);
        }

        // Apply humanizer speed variance
        if (humanize.get() && speedVariance.get() > 0) {
            double variance = speedVariance.get();
            // The variance will be applied in each mode's getMoveSpeed()
        }

        currentMode.onMove(event);
    }

    @EventHandler
    private void onPreTick(TickEvent.Pre event) {
        if (stopSpeed()) return;

        // Humanizer yaw jitter
        if (humanize.get() && yawJitter.get() > 0 && PlayerUtils.isMoving()) {
            float yawChange = (random.nextFloat() - 0.5f) * yawJitter.get().floatValue() * 2;
            mc.player.setYRot(mc.player.getYRot() + yawChange);
        }

        currentMode.onTick();
    }

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundPlayerPositionPacket) currentMode.onRubberband();
    }

    private void onSpeedModeChanged(SpeedModes mode) {
        switch (mode) {
            case Vanilla -> currentMode = new Vanilla();
            case Strafe -> currentMode = new Strafe();
            case Hypixel -> currentMode = new Hypixel();
            case Matrix -> currentMode = new Matrix();
            case Vulcan -> currentMode = new Vulcan();
            case Spartan -> currentMode = new Spartan();
            case AAC -> currentMode = new AAC();
            case Mineplex -> currentMode = new Mineplex();
            case Custom -> currentMode = new Custom();
        }
    }

    private boolean stopSpeed() {
        if (mc.player.isFallFlying() || mc.player.onClimbable() || mc.player.getVehicle() != null) return true;
        if (!whenSneaking.get() && mc.player.isShiftKeyDown()) return true;
        if (onGroundOnly.get() && !mc.player.onGround()) return true;
        return !inLiquids.get() && (mc.player.isInWater() || mc.player.isInLava());
    }

    private double getDefaultSpeed() {
        double defaultSpeed = 0.2873;
        if (mc.player.hasEffect(MobEffects.SPEED)) {
            int amplifier = mc.player.getEffect(MobEffects.SPEED).getAmplifier();
            defaultSpeed *= 1.0 + 0.2 * (amplifier + 1);
        }
        if (mc.player.hasEffect(MobEffects.SLOWNESS)) {
            int amplifier = mc.player.getEffect(MobEffects.SLOWNESS).getAmplifier();
            defaultSpeed /= 1.0 + 0.2 * (amplifier + 1);
        }
        return defaultSpeed;
    }

    public double getMoveSpeed() {
        double baseSpeed = switch (speedMode.get()) {
            case Vanilla -> vanillaSpeed.get();
            case Strafe -> strafeSpeed.get() * getDefaultSpeed();
            case Hypixel -> hypixelSpeed.get();
            case Matrix -> matrixSpeed.get();
            case Vulcan -> vulcanSpeed.get();
            case Spartan -> spartanSpeed.get();
            case AAC -> aacSpeed.get();
            case Mineplex -> mineplexSpeed.get();
            case Custom -> customSpeed.get();
        };

        // Apply humanizer variance
        if (humanize.get() && speedVariance.get() > 0) {
            double variance = speedVariance.get();
            baseSpeed *= (1.0 + (random.nextDouble() - 0.5) * 2 * variance);
        }

        return baseSpeed;
    }

    @Override
    public String getInfoString() {
        return currentMode.getHudString();
    }
}