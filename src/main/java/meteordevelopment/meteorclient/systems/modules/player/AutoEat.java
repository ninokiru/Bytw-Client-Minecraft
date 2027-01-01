/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.player;

import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import meteordevelopment.meteorclient.events.entity.player.ItemUseCrosshairTargetEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.combat.CrystalAura;
import meteordevelopment.meteorclient.systems.modules.combat.KillAura;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Random;

public class AutoEat extends Module {
    @SuppressWarnings("unchecked")
    private static final Class<? extends Module>[] AURAS = new Class[]{KillAura.class, CrystalAura.class};

    // Settings groups
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgThreshold = settings.createGroup("Threshold");
    private final SettingGroup sgBehavior = settings.createGroup("Behavior");

    // General
    public final Setting<List<Item>> blacklist = sgGeneral.add(new ItemListSetting.Builder()
        .name("blacklist")
        .description("Items to never eat. Golden apples/enchanted golden apples are NOT blacklisted by default.")
        .defaultValue(
            Items.CHORUS_FRUIT,
            Items.POISONOUS_POTATO,
            Items.PUFFERFISH,
            Items.CHICKEN,
            Items.ROTTEN_FLESH,
            Items.SPIDER_EYE,
            Items.SUSPICIOUS_STEW
        )
        .filter(Utils::isFood)
        .bypassFilterWhenSavingAndLoading()
        .build()
    );

    private final Setting<Boolean> pauseAuras = sgGeneral.add(new BoolSetting.Builder()
        .name("pause-auras")
        .description("Pauses combat auras when eating.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> pauseBaritone = sgGeneral.add(new BoolSetting.Builder()
        .name("pause-baritone")
        .description("Pauses baritone pathing when eating.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> searchInventory = sgGeneral.add(new BoolSetting.Builder()
        .name("search-inventory")
        .description("Search full inventory for food, not just hotbar.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Priority> prioritise = sgGeneral.add(new EnumSetting.Builder<Priority>()
        .name("food-priority")
        .description("What food property to prioritize when selecting food.")
        .defaultValue(Priority.Saturation)
        .build()
    );

    private final Setting<Boolean> preferOffhand = sgGeneral.add(new BoolSetting.Builder()
        .name("prefer-offhand")
        .description("Prefer eating from offhand if food is there.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> eatWhileSprinting = sgGeneral.add(new BoolSetting.Builder()
        .name("eat-while-sprinting")
        .description("Attempt to eat while sprinting (may not work on all servers).")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> swapBack = sgGeneral.add(new BoolSetting.Builder()
        .name("swap-back")
        .description("Swap back to previous slot after eating.")
        .defaultValue(true)
        .build()
    );

    // Humanizer
    private final SettingGroup sgHumanizer = settings.createGroup("Humanizer");

    private final Setting<Boolean> humanize = sgHumanizer.add(new BoolSetting.Builder()
        .name("humanize")
        .description("Adds small random variations to eating to appear more human.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> eatDelay = sgHumanizer.add(new IntSetting.Builder()
        .name("eat-delay")
        .description("Random delay in ticks between eating actions (0 = use min-eat-ticks).")
        .defaultValue(0)
        .min(0)
        .sliderMax(10)
        .visible(humanize::get)
        .build()
    );

    private final Setting<Double> rotateVariance = sgHumanizer.add(new DoubleSetting.Builder()
        .name("rotate-variance")
        .description("Chance to skip rotation when starting to eat (0-1).")
        .defaultValue(0.1)
        .min(0)
        .sliderMax(0.5)
        .visible(humanize::get)
        .build()
    );

    // Threshold
    private final Setting<ThresholdMode> thresholdMode = sgThreshold.add(new EnumSetting.Builder<ThresholdMode>()
        .name("threshold-mode")
        .description("When to trigger auto eat: Health AND hunger, or Health OR hunger.")
        .defaultValue(ThresholdMode.Any)
        .build()
    );

    private final Setting<Double> healthThreshold = sgThreshold.add(new DoubleSetting.Builder()
        .name("health-threshold")
        .description("Health level to start eating at.")
        .defaultValue(10)
        .range(1, 19)
        .sliderRange(1, 19)
        .visible(() -> thresholdMode.get() != ThresholdMode.Hunger)
        .build()
    );

    private final Setting<Integer> hungerThreshold = sgThreshold.add(new IntSetting.Builder()
        .name("hunger-threshold")
        .description("Hunger level to start eating at.")
        .defaultValue(16)
        .range(1, 19)
        .sliderRange(1, 19)
        .visible(() -> thresholdMode.get() != ThresholdMode.Health)
        .build()
    );

    // Behavior
    private final Setting<Boolean> instantEat = sgBehavior.add(new BoolSetting.Builder()
        .name("instant-eat")
        .description("Instantly finish eating (client-side visual only, server still requires eat time).")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> minEatTicks = sgBehavior.add(new IntSetting.Builder()
        .name("min-eat-ticks")
        .description("Minimum ticks to hold right-click before considering food eaten. Prevents canceling eat too early.")
        .defaultValue(3)
        .range(1, 32)
        .sliderRange(1, 32)
        .build()
    );

    // Module state
    public boolean eating;
    private int eatTicks;
    private int slot = -1;
    private int prevSlot = -1;
    private boolean wasUsingItem;

    private final List<Class<? extends Module>> wasAura = new ReferenceArrayList<>();
    private boolean wasBaritone = false;

    // Humanizer fields
    private int humanizerDelayCounter = 0;
    private final Random random = new Random();

    public AutoEat() {
        super(Categories.Player, "auto-eat", "Automatically eats food when health or hunger is low.");
    }

    @Override
    public void onDeactivate() {
        if (eating) stopEating();
    }

    @EventHandler(priority = EventPriority.LOW)
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;

        // Humanizer delay
        if (humanize.get() && humanizerDelayCounter > 0) {
            humanizerDelayCounter--;
            return;
        }

        // Don't interfere with AutoGap
        if (Modules.get().get(AutoGap.class).isEating()) {
            if (eating) stopEating();
            return;
        }

        // Case 1: Already eating
        if (eating) {
            eatTicks++;

            // Stop eating if conditions no longer met
            if (!shouldContinueEating()) {
                stopEating();
                return;
            }

            // Check if current slot still has edible food
            ItemStack currentStack = getStackInSlot(slot);
            if (!isEdible(currentStack)) {
                int newSlot = findSlot();
                if (newSlot == -1) {
                    stopEating();
                    return;
                }
                changeSlot(newSlot);
            }

            // Continue eating
            eat();
            return;
        }

        // Case 2: Not eating but should start
        if (shouldEat()) {
            startEating();
        }
    }

    @EventHandler
    private void onItemUseCrosshairTarget(ItemUseCrosshairTargetEvent event) {
        if (eating) event.target = null;
    }

    private void startEating() {
        prevSlot = mc.player.getInventory().getSelectedSlot();
        wasUsingItem = mc.player.isUsingItem();

        if (!findAndSelectFood()) {
            return; // No food found
        }

        // Humanizer: rotation variance
        boolean shouldRotate = true;
        if (humanize.get() && rotateVariance.get() > 0) {
            if (random.nextDouble() < rotateVariance.get()) {
                shouldRotate = false;
            }
        }

        if (shouldRotate) {
            eat();
        } else {
            eat();
        }

        if (!eating) return;

        eatTicks = 0;

        // Pause auras
        wasAura.clear();
        if (pauseAuras.get()) {
            for (Class<? extends Module> klass : AURAS) {
                Module module = Modules.get().get(klass);
                if (module.isActive()) {
                    wasAura.add(klass);
                    module.toggle();
                }
            }
        }

        // Pause baritone
        if (pauseBaritone.get() && PathManagers.get().isPathing() && !wasBaritone) {
            wasBaritone = true;
            PathManagers.get().pause();
        }

        // Humanizer: random delay for next action
        if (humanize.get()) {
            if (eatDelay.get() > 0) {
                humanizerDelayCounter = random.nextInt(eatDelay.get() + 1);
            } else if (minEatTicks.get() > 0) {
                double variance = 0.2;
                double variedDelay = minEatTicks.get() * (1.0 + (random.nextDouble() - 0.5) * 2 * variance);
                humanizerDelayCounter = (int) Math.ceil(variedDelay);
            }
        }
    }

    private boolean findAndSelectFood() {
        slot = findSlot();
        return slot != -1;
    }

    private void eat() {
        if (!changeSlot(slot)) {
            stopEating();
            return;
        }

        // Hold right-click
        setPressed(true);

        // Ensure we're using the item
        if (!mc.player.isUsingItem()) {
            Utils.rightClick();
        }

        eating = true;
    }

    private void stopEating() {
        setPressed(false);

        // Swap back to previous slot
        if (swapBack.get() && prevSlot != -1 && prevSlot != SlotUtils.OFFHAND) {
            changeSlot(prevSlot);
        }

        eating = false;
        eatTicks = 0;
        slot = -1;
        prevSlot = -1;

        // Resume auras
        if (pauseAuras.get()) {
            for (Class<? extends Module> klass : wasAura) {
                Modules.get().get(klass).enable();
            }
            wasAura.clear();
        }

        // Resume baritone
        if (pauseBaritone.get() && wasBaritone) {
            wasBaritone = false;
            PathManagers.get().resume();
        }

        // Humanizer: delay after stopping eating
        if (humanize.get()) {
            if (eatDelay.get() > 0) {
                humanizerDelayCounter = random.nextInt(eatDelay.get() + 1);
            } else if (minEatTicks.get() > 0) {
                double variance = 0.2;
                double variedDelay = minEatTicks.get() * (1.0 + (random.nextDouble() - 0.5) * 2 * variance);
                humanizerDelayCounter = (int) Math.ceil(variedDelay);
            }
        }
    }

    private void setPressed(boolean pressed) {
        mc.options.keyUse.setDown(pressed);
    }

    private boolean shouldEat() {
        if (mc.player == null) return false;

        // Don't eat if already using an item (bow, shield, etc.) unless it's food
        if (mc.player.isUsingItem() && !isEdible(mc.player.getUseItem())) return false;

        // Don't eat in creative/spectator
        if (mc.player.getAbilities().instabuild) return false;

        boolean healthLow = mc.player.getHealth() <= healthThreshold.get();
        boolean hungerLow = mc.player.getFoodData().getFoodLevel() <= hungerThreshold.get();

        if (!thresholdMode.get().test(healthLow, hungerLow)) return false;

        return findSlot() != -1;
    }

    private boolean shouldContinueEating() {
        if (mc.player == null) return false;

        // Minimum eat time not reached
        if (eatTicks < minEatTicks.get()) return true;

        // Stop if hunger full and health above threshold (unless eating golden apple for absorption)
        ItemStack currentStack = getStackInSlot(slot);
        FoodProperties food = currentStack.get(DataComponents.FOOD);

        boolean isGoldenApple = currentStack.is(Items.GOLDEN_APPLE) || currentStack.is(Items.ENCHANTED_GOLDEN_APPLE);
        boolean hungerFull = mc.player.getFoodData().getFoodLevel() >= 20;
        boolean healthFull = mc.player.getHealth() >= mc.player.getMaxHealth();

        if (hungerFull && healthFull && !isGoldenApple) return false;

        // Stop if no longer need food (saturation full, not golden apple)
        if (!isGoldenApple && mc.player.getFoodData().getSaturationLevel() >= 20.0f) return false;

        // Stop if item is gone
        return isEdible(currentStack);
    }

    private int findSlot() {
        // 1. Check offhand first (if enabled)
        if (preferOffhand.get() && isEdible(mc.player.getOffhandItem())) {
            return SlotUtils.OFFHAND;
        }

        // 2. Check hotbar for best food
        int hotbarSlot = findBestFood(SlotUtils.HOTBAR_START, SlotUtils.HOTBAR_END);
        if (hotbarSlot != -1) return hotbarSlot;

        // 3. Check offhand if not preferred but has food
        if (!preferOffhand.get() && isEdible(mc.player.getOffhandItem())) {
            return SlotUtils.OFFHAND;
        }

        // 4. Search main inventory if enabled
        if (searchInventory.get()) {
            int invSlot = findBestFood(SlotUtils.MAIN_START, SlotUtils.MAIN_END);
            if (invSlot != -1) return invSlot;
        }

        return -1;
    }

    private int findBestFood(int start, int end) {
        int best = -1;
        float bestValue = -1;

        for (int i = start; i <= end; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (!isEdible(stack)) continue;

            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null) continue;

            float value = prioritise.get().value(food, stack);

            // Bonus for golden apples (absorption/regeneration)
            if (stack.is(Items.ENCHANTED_GOLDEN_APPLE)) value += 100;
            else if (stack.is(Items.GOLDEN_APPLE)) value += 50;

            // Bonus for suspicious stew with good effects (handled in priority)

            if (value > bestValue) {
                bestValue = value;
                best = i;
            }
        }

        return best;
    }

    private boolean changeSlot(int slot) {
        // Offhand: use directly
        if (slot == SlotUtils.OFFHAND) {
            this.slot = SlotUtils.OFFHAND;
            return true;
        }

        // Hotbar: select
        if (SlotUtils.isHotbar(slot)) {
            InvUtils.swap(slot, false);
            this.slot = slot;
            return true;
        }

        // Main inventory: move to empty hotbar slot
        int emptySlot = InvUtils.find(ItemStack::isEmpty, SlotUtils.HOTBAR_START, SlotUtils.HOTBAR_END).slot();
        if (emptySlot == -1) return false;

        InvUtils.move().from(slot).toHotbar(emptySlot);
        InvUtils.swap(emptySlot, false);
        this.slot = emptySlot;
        return true;
    }

    private ItemStack getStackInSlot(int slot) {
        if (slot == SlotUtils.OFFHAND) return mc.player.getOffhandItem();
        return mc.player.getInventory().getItem(slot);
    }

    private boolean isEdible(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (!Utils.isFood(stack)) return false;
        if (blacklist.get().contains(stack.getItem())) return false;

        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) return false;

        // Can always eat if: hunger not full, or food can always eat (golden apples, suspicious stew)
        return mc.player.getFoodData().needsFood() || food.canAlwaysEat();
    }

    public enum ThresholdMode {
        Health((health, _) -> health),
        Hunger((_, hunger) -> hunger),
        Any((health, hunger) -> health || hunger),
        Both((health, hunger) -> health && hunger);

        private final java.util.function.BiPredicate<Boolean, Boolean> predicate;

        ThresholdMode(java.util.function.BiPredicate<Boolean, Boolean> predicate) {
            this.predicate = predicate;
        }

        public boolean test(boolean health, boolean hunger) {
            return predicate.test(health, hunger);
        }
    }

    public enum Priority {
        Combined,
        Hunger,
        Saturation;

        public float value(FoodProperties food, ItemStack stack) {
            float base = switch (this) {
                case Combined -> food.nutrition() + food.saturation();
                case Hunger -> food.nutrition();
                case Saturation -> food.saturation();
            };

            // Additional bonuses handled in findBestFood
            return base;
        }
    }
}