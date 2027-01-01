/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.MixinPlugin;
import meteordevelopment.meteorclient.events.render.RenderBlockEntityEvent;
import meteordevelopment.meteorclient.events.world.AmbientOcclusionEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.ChunkOcclusionEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.mixin.BlockEntityRenderStateAccessor;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidIds;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.*;

public class Xray extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgCategories = settings.createGroup("Block Categories");
    private final SettingGroup sgAntiXray = settings.createGroup("Anti-Xray Bypass");

    public static final List<Block> ORES = List.of(
        Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
        Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
        Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE,
        Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
        Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
        Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
        Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
        Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
        Blocks.NETHER_GOLD_ORE, Blocks.NETHER_QUARTZ_ORE, Blocks.ANCIENT_DEBRIS
    );

    private static final Map<String, List<Block>> ORE_CATEGORIES = new LinkedHashMap<>();

    static {
        ORE_CATEGORIES.put("Vanilla Ores", List.of(
            Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
            Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
            Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE,
            Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
            Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
            Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
            Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
            Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE
        ));

        ORE_CATEGORIES.put("Rare & Valuable", List.of(
            Blocks.ANCIENT_DEBRIS,
            Blocks.NETHERITE_BLOCK,
            Blocks.NETHER_GOLD_ORE,
            Blocks.NETHER_QUARTZ_ORE,
            Blocks.GILDED_BLACKSTONE
        ));

        ORE_CATEGORIES.put("Nether Resources", List.of(
            Blocks.NETHER_GOLD_ORE,
            Blocks.NETHER_QUARTZ_ORE,
            Blocks.ANCIENT_DEBRIS,
            Blocks.NETHERITE_BLOCK,
            Blocks.GILDED_BLACKSTONE,
            Blocks.BLACKSTONE,
            Blocks.BASALT,
            Blocks.SOUL_SAND,
            Blocks.SOUL_SOIL,
            Blocks.NETHERRACK,
            Blocks.MAGMA_BLOCK
        ));

        ORE_CATEGORIES.put("End Resources", List.of(
            Blocks.END_STONE,
            Blocks.PURPUR_BLOCK,
            Blocks.END_STONE_BRICKS,
            Blocks.CHORUS_PLANT,
            Blocks.CHORUS_FLOWER,
            Blocks.END_ROD
        ));

        ORE_CATEGORIES.put("Storage & Containers", List.of(
            Blocks.CHEST, Blocks.TRAPPED_CHEST,
            Blocks.ENDER_CHEST,
            Blocks.BARREL,
            Blocks.SHULKER_BOX,
            Blocks.HOPPER,
            Blocks.DISPENSER,
            Blocks.DROPPER
        ));

        ORE_CATEGORIES.put("Spawners", List.of(
            Blocks.SPAWNER
        ));

        ORE_CATEGORIES.put("Special", List.of(
            Blocks.ENCHANTING_TABLE,
            Blocks.BEACON,
            Blocks.END_PORTAL_FRAME,
            Blocks.END_GATEWAY,
            Blocks.DRAGON_EGG,
            Blocks.COMMAND_BLOCK,
            Blocks.CHAIN_COMMAND_BLOCK,
            Blocks.REPEATING_COMMAND_BLOCK,
            Blocks.STRUCTURE_BLOCK,
            Blocks.JIGSAW,
            Blocks.END_PORTAL,
            Blocks.BEDROCK,
            Blocks.OBSIDIAN,
            Blocks.CRYING_OBSIDIAN,
            Blocks.RESPAWN_ANCHOR,
            Blocks.LODESTONE,
            Blocks.TARGET
        ));

        ORE_CATEGORIES.put("Storage Blocks", List.of(
            Blocks.DIAMOND_BLOCK, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK,
            Blocks.COAL_BLOCK, Blocks.REDSTONE_BLOCK,
            Blocks.LAPIS_BLOCK, Blocks.EMERALD_BLOCK, Blocks.NETHERITE_BLOCK,
            Blocks.QUARTZ_BLOCK,
            Blocks.HAY_BLOCK,
            Blocks.WET_SPONGE, Blocks.SPONGE,
            Blocks.MOSS_BLOCK,
            Blocks.COPPER_BLOCK.weathering().oxidized(),
            Blocks.COPPER_BLOCK.waxed().unaffected(),
            Blocks.COPPER_BLOCK.waxed().oxidized(),
            Blocks.CUT_COPPER.weathering().oxidized(),
            Blocks.CUT_COPPER.waxed().oxidized(),
            Blocks.COPPER_BULB.waxed().unaffected()
        ));
    }

    private final Setting<XrayPreset> preset = sgGeneral.add(new EnumSetting.Builder<XrayPreset>()
        .name("preset")
        .description("Quick configuration presets. Custom keeps your own settings.")
        .defaultValue(XrayPreset.Custom)
        .onChanged(p -> {
            if (p != XrayPreset.Custom) applyPreset(p);
        })
        .build()
    );

    private final Setting<List<Block>> blocks = sgGeneral.add(new BlockListSetting.Builder()
        .name("whitelist")
        .description("Which blocks to show x-rayed. Combined with enabled categories.")
        .defaultValue(ORES)
        .onChanged(_ -> refresh())
        .build()
    );

    public final Setting<Integer> opacity = sgGeneral.add(new IntSetting.Builder()
        .name("opacity")
        .description("The opacity for all other blocks.")
        .defaultValue(25)
        .range(0, 255)
        .sliderMax(255)
        .onChanged(_ -> {
            if (isActive()) {
                mc.levelExtractor.allChanged();
            }
        })
        .build()
    );

    private final Setting<FluidOpacity> fluidOpacity = sgGeneral.add(new EnumSetting.Builder<FluidOpacity>()
        .name("fluid-opacity")
        .description("Which fluids should use xray opacity.")
        .defaultValue(FluidOpacity.Both)
        .onChanged(_ -> {
            if (isActive()) {
                mc.levelExtractor.allChanged();
            }
        })
        .build()
    );

    private final Setting<Boolean> exposedOnly = sgGeneral.add(new BoolSetting.Builder()
        .name("exposed-only")
        .description("Show only exposed ores. Lower render load; ores the anti-xray left exposed are always real.")
        .defaultValue(false)
        .onChanged(_ -> refresh())
        .build());

    // Anti-xray bypass (KingMC.vn): obfuscated chunks only hide ores on initial send.
    // Block updates (pistons, explosions, neighbor changes, player edits) force the
    // server to send the real state - catch those and keep them highlighted.
    private final Setting<Boolean> updateReveal = sgAntiXray.add(new BoolSetting.Builder()
        .name("update-reveal")
        .description("Detects ores revealed by block updates. Anti-xray only obfuscates the initial chunk send - updates leak the real blocks.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> revealNotify = sgAntiXray.add(new BoolSetting.Builder()
        .name("reveal-notify")
        .description("Prints a chat message when an update reveals a tracked block.")
        .defaultValue(true)
        .visible(() -> updateReveal.get())
        .build()
    );

    private final Setting<Integer> revealTimeout = sgAntiXray.add(new IntSetting.Builder()
        .name("reveal-timeout")
        .description("Seconds a revealed block stays counted in the HUD.")
        .defaultValue(120)
        .range(10, 1200)
        .sliderMax(600)
        .visible(() -> updateReveal.get())
        .build()
    );

    private final Setting<Integer> maxReveals = sgAntiXray.add(new IntSetting.Builder()
        .name("max-reveals")
        .description("Maximum tracked revealed blocks before the oldest entries are dropped.")
        .defaultValue(128)
        .range(16, 512)
        .sliderMax(256)
        .visible(() -> updateReveal.get())
        .build()
    );

    private final Setting<Boolean> chunkRefresh = sgAntiXray.add(new BoolSetting.Builder()
        .name("chunk-refresh")
        .description("Periodically re-processes chunks so corrected block states from the server get rendered.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> refreshInterval = sgAntiXray.add(new IntSetting.Builder()
        .name("refresh-interval")
        .description("Seconds between chunk refreshes.")
        .defaultValue(15)
        .range(5, 120)
        .sliderMax(60)
        .visible(() -> chunkRefresh.get())
        .build()
    );

    private final Setting<Boolean> distanceBasedOpacity = sgAntiXray.add(new BoolSetting.Builder()
        .name("distance-based-opacity")
        .description("Fades dimmed blocks out with distance so the view stays clean at range.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> fadeStart = sgAntiXray.add(new IntSetting.Builder()
        .name("fade-start")
        .description("Distance in blocks where fading begins.")
        .defaultValue(32)
        .range(8, 256)
        .sliderMax(128)
        .visible(() -> distanceBasedOpacity.get())
        .build()
    );

    private final Setting<Integer> maxDistance = sgAntiXray.add(new IntSetting.Builder()
        .name("max-distance")
        .description("Distance in blocks where dimmed blocks become fully invisible.")
        .defaultValue(128)
        .range(16, 512)
        .sliderMax(256)
        .visible(() -> distanceBasedOpacity.get())
        .build()
    );

    private final Map<String, Setting<Boolean>> categoryToggles = new LinkedHashMap<>();

    private volatile Set<Block> effectiveBlocks = new HashSet<>();

    private final LinkedHashMap<BlockPos, Long> revealed = new LinkedHashMap<>();
    private int refreshTimer;

    public Xray() {
        super(Categories.Render, "xray", "Only renders specified blocks. Good for mining.");

        for (Map.Entry<String, List<Block>> entry : ORE_CATEGORIES.entrySet()) {
            String category = entry.getKey();
            categoryToggles.put(category, sgCategories.add(new BoolSetting.Builder()
                .name(settingName(category))
                .description("Adds " + category + " blocks to the x-ray list.")
                .defaultValue(false)
                .onChanged(_ -> refresh())
                .build()
            ));
        }

        rebuildEffective();
    }

    private static String settingName(String category) {
        return category.toLowerCase(Locale.ROOT)
            .replace(" & ", " and ")
            .replace(' ', '-')
            .replace("/", "");
    }

    private void refresh() {
        rebuildEffective();
        if (isActive()) {
            mc.levelExtractor.allChanged();
        }
    }

    private void rebuildEffective() {
        Set<Block> set = new HashSet<>(blocks.get());
        for (Map.Entry<String, Setting<Boolean>> entry : categoryToggles.entrySet()) {
            if (entry.getValue().get()) {
                set.addAll(ORE_CATEGORIES.get(entry.getKey()));
            }
        }
        effectiveBlocks = set;
    }

    private void applyPreset(XrayPreset preset) {
        switch (preset) {
            case Mining -> {
                setCategories("Vanilla Ores", "Storage Blocks");
                blocks.set(joinBlocks("Vanilla Ores"));
                opacity.set(25);
                exposedOnly.set(false);
            }
            case Nether -> {
                setCategories("Nether Resources", "Rare & Valuable");
                blocks.set(joinBlocks("Nether Resources", "Rare & Valuable"));
                opacity.set(25);
                exposedOnly.set(false);
            }
            case End -> {
                setCategories("End Resources", "Storage & Containers");
                blocks.set(joinBlocks("End Resources", "Storage & Containers"));
                opacity.set(25);
                exposedOnly.set(false);
            }
            case BaseHunting -> {
                setCategories("Storage & Containers", "Spawners", "Special");
                blocks.set(joinBlocks("Storage & Containers", "Spawners", "Special"));
                opacity.set(0);
                exposedOnly.set(false);
            }
            case Full -> {
                setCategories(ORE_CATEGORIES.keySet().toArray(new String[0]));
                blocks.set(joinBlocks(ORE_CATEGORIES.keySet().toArray(new String[0])));
                opacity.set(100);
                exposedOnly.set(false);
            }
            case Custom -> {}
        }
    }

    private void setCategories(String... enabled) {
        Set<String> enabledSet = Set.of(enabled);
        categoryToggles.forEach((name, setting) -> setting.set(enabledSet.contains(name)));
    }

    private static List<Block> joinBlocks(String... names) {
        LinkedHashSet<Block> set = new LinkedHashSet<>();
        for (String name : names) {
            set.addAll(ORE_CATEGORIES.get(name));
        }
        return new ArrayList<>(set);
    }

    @Override
    public void onActivate() {
        rebuildEffective();
        mc.levelExtractor.allChanged();
    }

    @Override
    public void onDeactivate() {
        mc.levelExtractor.allChanged();
    }

    @Override
    public WWidget getWidget(GuiTheme theme) {
        if (MixinPlugin.isIrisPresent && IrisApi.getInstance().isShaderPackInUse())
            return theme.label("Warning: Due to shaders in use, opacity is overridden to 0.");

        return null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (updateReveal.get() && !revealed.isEmpty()) {
            pruneReveals(System.currentTimeMillis());
        }

        if (chunkRefresh.get()) {
            if (++refreshTimer >= refreshInterval.get() * 20) {
                refreshTimer = 0;
                mc.levelExtractor.allChanged();
            }
        } else {
            refreshTimer = 0;
        }
    }

    @EventHandler
    private void onBlockUpdate(BlockUpdateEvent event) {
        if (!isActive() || !updateReveal.get()) return;

        Block block = event.newState.getBlock();
        if (!effectiveBlocks.contains(block)) return;
        if (exposedOnly.get() && !BlockUtils.isExposed(event.pos)) return;

        BlockPos pos = event.pos.immutable();
        long now = System.currentTimeMillis();

        synchronized (revealed) {
            if (revealed.put(pos, now) == null) {
                pruneReveals(now);
                if (revealNotify.get()) {
                    info("Revealed %s at %d %d %d.",
                        BuiltInRegistries.BLOCK.getKey(block).getPath(),
                        pos.getX(), pos.getY(), pos.getZ());
                }
            }
        }
    }

    private void pruneReveals(long now) {
        long timeout = revealTimeout.get() * 1000L;
        revealed.entrySet().removeIf(entry -> now - entry.getValue() > timeout);

        int max = maxReveals.get();
        while (revealed.size() > max) {
            Iterator<Map.Entry<BlockPos, Long>> it = revealed.entrySet().iterator();
            if (!it.hasNext()) break;
            it.next();
            it.remove();
        }
    }

    @EventHandler
    private void onRenderBlockEntity(RenderBlockEntityEvent event) {
        BlockState state = ((BlockEntityRenderStateAccessor) event.blockEntityState).meteor$getBlockState();
        if (getAlpha(state, event.blockEntityState.blockPos) == 0) event.cancel();
    }

    @EventHandler
    private void onChunkOcclusion(ChunkOcclusionEvent event) {
        event.cancel();
    }

    @EventHandler
    private void onAmbientOcclusion(AmbientOcclusionEvent event) {
        event.lightLevel = 1;
    }

    @SuppressWarnings({"ReferenceEquality", "EqualsGetClass"}) // Registry singletons / value-based equals: identity or instanceof-safe comparison is intentional here
    public boolean modifyDrawSide(BlockState state, BlockGetter view, BlockPos pos, Direction facing, boolean returns) {
        if (!returns && !isBlocked(state.getBlock(), pos)) {
            BlockPos adjPos = pos.relative(facing);
            BlockState adjState = view.getBlockState(adjPos);
            return adjState.getFaceOcclusionShape(facing.getOpposite()) != Shapes.block() || adjState.getBlock() != state.getBlock() || !adjState.isSolidRender() || isBlocked(adjState.getBlock(), adjPos);
        }

        return returns;
    }

    public boolean isBlocked(Block block, BlockPos blockPos) {
        if (!effectiveBlocks.contains(block)) return true;
        return exposedOnly.get() && blockPos != null && !BlockUtils.isExposed(blockPos);
    }

    private int fadedOpacity(BlockPos pos) {
        int base = opacity.get();

        if (!distanceBasedOpacity.get() || pos == null) return base;

        double start = fadeStart.get();
        double end = maxDistance.get();
        if (end <= start) return 0;

        var cam = mc.gameRenderer.mainCamera().position();
        double dx = cam.x - (pos.getX() + 0.5);
        double dy = cam.y - (pos.getY() + 0.5);
        double dz = cam.z - (pos.getZ() + 0.5);
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (dist <= start) return base;
        if (dist >= end) return 0;

        double t = 1.0 - (dist - start) / (end - start);
        return (int) Math.round(base * t);
    }

    public static int getAlpha(BlockState state, BlockPos pos) {
        WallHack wallHack = Modules.get().get(WallHack.class);
        Xray xray = Modules.get().get(Xray.class);
        Block block = state.getBlock();

        if (wallHack.isActive() && wallHack.blocks.get().contains(block)) {
            if (MixinPlugin.isIrisPresent && IrisApi.getInstance().isShaderPackInUse()) return 0;

            int alpha;

            if (xray.isActive()) alpha = xray.opacity.get();
            else alpha = wallHack.opacity.get();

            return alpha;
        } else if (xray.isActive() && !wallHack.isActive() && xray.isBlocked(block, pos)) {
            return (MixinPlugin.isIrisPresent && IrisApi.getInstance().isShaderPackInUse()) ? 0 : xray.fadedOpacity(pos);
        }

        return -1;
    }

    public static int getFluidAlpha(FluidState state, BlockPos pos) {
        WallHack wallHack = Modules.get().get(WallHack.class);
        Xray xray = Modules.get().get(Xray.class);
        Block fluidBlock = state.createLegacyBlock().getBlock();

        if (wallHack.isActive() && wallHack.blocks.get().contains(fluidBlock)) {
            if (MixinPlugin.isIrisPresent && IrisApi.getInstance().isShaderPackInUse()) return 0;

            return xray.isActive() ? xray.opacity.get() : wallHack.opacity.get();
        } else if (xray.isActive() && !wallHack.isActive() && xray.shouldApplyFluidOpacity(state) && xray.isBlocked(fluidBlock, pos)) {
            return (MixinPlugin.isIrisPresent && IrisApi.getInstance().isShaderPackInUse()) ? 0 : xray.fadedOpacity(pos);
        }

        return -1;
    }

    private boolean shouldApplyFluidOpacity(FluidState state) {
        return switch (fluidOpacity.get()) {
            case None -> false;
            case Water -> state.is(FluidIds.WATER);
            case Lava -> state.is(FluidIds.LAVA);
            case Both -> state.is(FluidIds.WATER) || state.is(FluidIds.LAVA);
        };
    }

    @Override
    public String getInfoString() {
        if (updateReveal.get() && !revealed.isEmpty()) return revealed.size() + " revealed";
        return null;
    }

    public enum FluidOpacity {
        None,
        Water,
        Lava,
        Both
    }
}
