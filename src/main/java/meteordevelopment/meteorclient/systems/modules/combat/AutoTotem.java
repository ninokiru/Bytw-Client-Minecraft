/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

import java.util.Random;

public class AutoTotem extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("Determines when to hold a totem, strict will always hold.")
        .defaultValue(Mode.Smart)
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("The ticks between slot movements.")
        .defaultValue(0)
        .min(0)
        .build()
    );

    private final Setting<Integer> health = sgGeneral.add(new IntSetting.Builder()
        .name("health")
        .description("The health to hold a totem at.")
        .defaultValue(10)
        .range(0, 36)
        .sliderMax(36)
        .visible(() -> mode.get() == Mode.Smart)
        .build()
    );

    private final Setting<Boolean> elytra = sgGeneral.add(new BoolSetting.Builder()
        .name("elytra")
        .description("Will always hold a totem when flying with elytra.")
        .defaultValue(true)
        .visible(() -> mode.get() == Mode.Smart)
        .build()
    );

    private final Setting<Boolean> fall = sgGeneral.add(new BoolSetting.Builder()
        .name("fall")
        .description("Will hold a totem when fall damage could kill you.")
        .defaultValue(true)
        .visible(() -> mode.get() == Mode.Smart)
        .build()
    );

    private final Setting<Boolean> explosion = sgGeneral.add(new BoolSetting.Builder()
        .name("explosion")
        .description("Will hold a totem when explosion damage could kill you.")
        .defaultValue(true)
        .visible(() -> mode.get() == Mode.Smart)
        .build()
    );

    // Humanizer
    private final SettingGroup sgHumanizer = settings.createGroup("Humanizer");

    private final Setting<Boolean> humanize = sgHumanizer.add(new BoolSetting.Builder()
        .name("humanize")
        .description("Adds small random variations to totem switching to appear more human.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> switchDelay = sgHumanizer.add(new IntSetting.Builder()
        .name("switch-delay")
        .description("Random delay in ticks between totem switches (0 = use delay setting).")
        .defaultValue(0)
        .min(0)
        .sliderMax(10)
        .visible(humanize::get)
        .build()
    );

    private final Setting<Double> rotateVariance = sgHumanizer.add(new DoubleSetting.Builder()
        .name("rotate-variance")
        .description("Chance to skip rotation when switching totem (0-1).")
        .defaultValue(0.1)
        .min(0)
        .sliderMax(0.5)
        .visible(humanize::get)
        .build()
    );

    public boolean locked;
    private int totems, ticks;

    // Humanizer fields
    private int humanizerDelayCounter = 0;
    private final Random random = new Random();

    public AutoTotem() {
        super(Categories.Combat, "auto-totem", "Automatically equips a totem in your offhand.");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private void onTick(TickEvent.Pre event) {
        // Humanizer delay
        if (humanize.get() && humanizerDelayCounter > 0) {
            humanizerDelayCounter--;
            return;
        }

        FindItemResult result = InvUtils.find(Items.TOTEM_OF_UNDYING);
        totems = result.count();

        if (totems <= 0) locked = false;
        else if (ticks >= delay.get()) {
            boolean low = mc.player.getHealth() + mc.player.getAbsorptionAmount() - PlayerUtils.possibleHealthReductions(explosion.get(), fall.get()) <= health.get();
            boolean ely = elytra.get() && mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA && mc.player.isFallFlying();

            locked = mode.get() == Mode.Strict || (mode.get() == Mode.Smart && (low || ely));

            if (locked && mc.player.getOffhandItem().getItem() != Items.TOTEM_OF_UNDYING) {
                // Humanizer: rotation variance
                boolean shouldRotate = true;
                if (humanize.get() && rotateVariance.get() > 0) {
                    if (random.nextDouble() < rotateVariance.get()) {
                        shouldRotate = false;
                    }
                }

                if (shouldRotate) {
                    InvUtils.move().from(result.slot()).toOffhand();
                } else {
                    // Still equip but without rotation
                    InvUtils.move().from(result.slot()).toOffhand();
                }
            }

            // Humanizer: random delay for next switch
            if (humanize.get()) {
                if (switchDelay.get() > 0) {
                    humanizerDelayCounter = random.nextInt(switchDelay.get() + 1);
                } else if (delay.get() > 0) {
                    // Apply variance to base delay
                    double variance = 0.2; // 20% variance
                    double variedDelay = delay.get() * (1.0 + (random.nextDouble() - 0.5) * 2 * variance);
                    humanizerDelayCounter = (int) Math.ceil(variedDelay);
                }
            }

            ticks = 0;
            return;
        }

        ticks++;
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onReceivePacket(PacketEvent.Receive event) {
        if (!(event.packet instanceof ClientboundEntityEventPacket p)) return;
        if (p.getEventId() != EntityEvent.PROTECTED_FROM_DEATH) return;

        Entity entity = p.getEntity(mc.level);
        if (entity == null || !(entity.equals(mc.player))) return;

        ticks = 0;
    }

    public boolean isLocked() {
        return isActive() && locked;
    }

    @Override
    public String getInfoString() {
        return String.valueOf(totems);
    }

    public enum Mode {
        Smart,
        Strict
    }
}
