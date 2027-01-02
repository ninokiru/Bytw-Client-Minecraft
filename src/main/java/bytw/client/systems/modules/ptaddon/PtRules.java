/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.Map;
import java.util.Set;

/**
 * Name-based mapping rules shared by the live adapters and the pure analysis
 * layer. Everything is keyed on registry paths ({@code stone}, {@code chest},
 * {@code block.chest.open}) so the rules survive Minecraft version bumps where
 * block fields get renamed or moved.
 *
 * Classification order matters — the first matching rule wins:
 * air -> bedrock -> debris -> storage -> spawner -> valuable -> redstone ->
 * farm -> trap -> fluid -> deepslate -> crafted -> natural -> other.
 */
public final class PtRules {
    private PtRules() {}

    private static final Set<String> NATURAL = Set.of(
        "stone", "granite", "diorite", "andesite", "tuff", "dirt", "grass_block", "gravel",
        "sand", "red_sand", "sandstone", "red_sandstone", "clay", "snow", "snow_block", "ice",
        "packed_ice", "blue_ice", "terracotta", "netherrack", "soul_sand", "soul_soil", "basalt",
        "blackstone", "end_stone", "cobblestone", "mossy_cobblestone", "moss_block", "mycelium",
        "podzol", "mud", "calcite", "dripstone_block", "pointed_dripstone", "amethyst_block",
        "budding_amethyst", "sculk", "mangrove_roots", "muddy_mangrove_roots", "suspicious_sand",
        "suspicious_gravel", "glowstone", "magma_block", "bone_block", "sea_lantern", "prismarine",
        "sponge", "crimson_nylium", "warped_nylium", "soul_fire", "fire", "air", "cave_air",
        "void_air", "deepslate", "infested_deepslate"
    );

    private static final Set<String> CRAFTED_EXACT = Set.of(
        "obsidian", "crying_obsidian", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks",
        "chiseled_stone_bricks", "bricks", "mud_bricks", "nether_bricks", "red_nether_bricks",
        "bookshelf", "crafting_table", "furnace", "blast_furnace", "smoker", "chest", "trapped_chest",
        "barrel", "ender_chest", "hopper", "dispenser", "dropper", "brewing_stand", "enchanting_table",
        "anvil", "chipped_anvil", "damaged_anvil", "beacon", "ladder", "torch", "wall_torch",
        "lantern", "soul_lantern", "iron_bars", "scaffolding", "campfire", "soul_campfire", "glass",
        "tinted_glass", "jack_o_lantern", "target", "lectern", "composter", "cauldron", "iron_block",
        "gold_block", "diamond_block", "emerald_block", "lapis_block", "netherite_block",
        "copper_block", "respawn_anchor", "lodestone", "conduit", "redstone_block", "redstone_lamp",
        "rail", "powered_rail", "detector_rail", "activator_rail", "iron_door", "iron_trapdoor",
        "note_block", "jukebox", "decorated_pot", "flower_pot", "armor_stand", "item_frame",
        "painting", "end_rod", "lightning_rod", "chain", "iron_chain", "crafter", "spawner",
        "trial_spawner", "vault"
    );

    private static final String[] CRAFTED_SUFFIXES = {
        "_planks", "_stairs", "_slab", "_wall", "_fence", "_fence_gate", "_door", "_trapdoor",
        "_sign", "_hanging_sign", "_bricks", "_brick", "_tiles", "_tile", "_concrete",
        "_concrete_powder", "_terracotta", "_glazed_terracotta", "_wool", "_carpet", "_glass",
        "_glass_pane", "_shulker_box", "_button", "_pressure_plate"
    };

    private static final String[] CRAFTED_PREFIXES = {
        "cobbled_", "polished_", "chiseled_", "cut_", "smooth_", "mossy_", "waxed_"
    };

    private static final Set<String> FARM = Set.of(
        "farmland", "wheat", "carrots", "potatoes", "beetroots", "nether_wart", "pumpkin_stem",
        "attached_pumpkin_stem", "melon_stem", "attached_melon_stem", "sugar_cane", "cocoa",
        "sweet_berry_bush", "kelp", "kelp_plant", "bamboo", "bamboo_sapling", "cactus", "pumpkin",
        "melon", "hay_block"
    );

    private static final Set<String> TRAP = Set.of(
        "tnt", "trapped_chest", "tripwire", "tripwire_hook", "cobweb", "powder_snow"
    );

    private static final Set<String> VALUABLE = Set.of(
        "diamond_block", "netherite_block", "emerald_block", "gold_block", "iron_block",
        "ancient_debris", "enchanting_table", "beacon", "ender_chest", "respawn_anchor",
        "crying_obsidian", "lodestone", "conduit", "chiseled_bookshelf"
    );

    private static final Set<String> SPAWNER = Set.of("spawner", "trial_spawner", "vault");

    private static final Set<String> STORAGE = Set.of(
        "chest", "trapped_chest", "ender_chest", "barrel", "hopper", "dispenser", "dropper",
        "furnace", "blast_furnace", "smoker", "brewing_stand", "crafter", "decorated_pot",
        "chiseled_bookshelf"
    );

    private static final Set<String> REDSTONE = Set.of(
        "redstone_wire", "redstone_block", "redstone_lamp", "redstone_torch", "redstone_wall_torch",
        "repeater", "comparator", "observer", "piston", "sticky_piston", "piston_head", "lever",
        "tripwire", "tripwire_hook", "daylight_detector", "target", "sculk_sensor",
        "calibrated_sculk_sensor", "sculk_shrieker", "note_block", "powered_rail", "detector_rail",
        "activator_rail", "rail", "crafter"
    );

    private static final Set<String> FLUIDS = Set.of("water", "lava", "bubble_column", "flowing_water", "flowing_lava");

    private static final Map<String, Integer> ITEM_VALUES = Map.ofEntries(
        Map.entry("diamond", 100), Map.entry("diamond_block", 900),
        Map.entry("emerald", 50), Map.entry("emerald_block", 450),
        Map.entry("gold_ingot", 20), Map.entry("gold_block", 180),
        Map.entry("iron_ingot", 5), Map.entry("iron_block", 45),
        Map.entry("netherite_ingot", 400), Map.entry("netherite_scrap", 150),
        Map.entry("netherite_block", 3600), Map.entry("netherite_upgrade_smithing_template", 600),
        Map.entry("ancient_debris", 120), Map.entry("elytra", 600),
        Map.entry("totem_of_undying", 500), Map.entry("enchanted_golden_apple", 800),
        Map.entry("enchanted_book", 150), Map.entry("beacon", 800), Map.entry("nether_star", 1000),
        Map.entry("shulker_box", 200), Map.entry("ender_chest", 80), Map.entry("obsidian", 3),
        Map.entry("ender_pearl", 10), Map.entry("blaze_rod", 15), Map.entry("gunpowder", 3),
        Map.entry("brewing_stand", 40), Map.entry("golden_apple", 60), Map.entry("lapis_lazuli", 2),
        Map.entry("redstone", 1), Map.entry("glowstone", 4), Map.entry("quartz", 3)
    );

    public static boolean isAirPath(String path) {
        return path.equals("air") || path.equals("cave_air") || path.equals("void_air");
    }

    public static boolean isStoragePath(String path) {
        return STORAGE.contains(path);
    }

    public static boolean isSpawnerPath(String path) {
        return SPAWNER.contains(path);
    }

    public static boolean isRedstonePath(String path) {
        return REDSTONE.contains(path)
            || path.endsWith("_button") || path.endsWith("_pressure_plate")
            || path.endsWith("_rail") || path.endsWith("_door");
    }

    public static boolean isFarmPath(String path) {
        return FARM.contains(path);
    }

    public static boolean isTrapPath(String path) {
        return TRAP.contains(path);
    }

    public static boolean isValuablePath(String path) {
        return VALUABLE.contains(path) || path.endsWith("shulker_box");
    }

    public static boolean isDeepslatePath(String path) {
        return path.equals("deepslate") || path.equals("infested_deepslate");
    }

    public static boolean isFluidPath(String path) {
        return FLUIDS.contains(path);
    }

    public static boolean isCraftedPath(String path) {
        if (CRAFTED_EXACT.contains(path)) return true;
        for (String prefix : CRAFTED_PREFIXES) {
            if (path.startsWith(prefix)) return true;
        }
        for (String suffix : CRAFTED_SUFFIXES) {
            if (path.endsWith(suffix)) return true;
        }
        return false;
    }

    public static boolean isNaturalPath(String path) {
        return NATURAL.contains(path) || path.endsWith("_ore");
    }

    /**
     * Classify a block path.
     *
     * @param axisCode deepslate axis: 0 = Y, 1 = X, 2 = Z (ignored for other blocks)
     */
    public static BlockKind classify(String path, int axisCode) {
        if (path.isEmpty() || isAirPath(path)) return BlockKind.AIR;
        if (path.equals("bedrock")) return BlockKind.BEDROCK;
        if (path.equals("ancient_debris")) return BlockKind.DEBRIS;
        if (isSpawnerPath(path)) return BlockKind.SPAWNER;
        if (isStoragePath(path)) return BlockKind.STORAGE;
        if (VALUABLE.contains(path)) return BlockKind.VALUABLE;
        if (isRedstonePath(path)) return BlockKind.REDSTONE;
        if (isFarmPath(path)) return BlockKind.FARM;
        if (isTrapPath(path)) return BlockKind.TRAP;
        if (isFluidPath(path)) return BlockKind.FLUID;
        if (isDeepslatePath(path)) {
            return switch (axisCode) {
                case 1 -> BlockKind.DEEPSLATE_X;
                case 2 -> BlockKind.DEEPSLATE_Z;
                default -> BlockKind.DEEPSLATE_Y;
            };
        }
        if (isCraftedPath(path)) return BlockKind.CRAFTED;
        if (isNaturalPath(path)) return BlockKind.NATURAL;
        return BlockKind.OTHER;
    }

    /** Relative item valuation — the ordering is what matters, not the absolute number. */
    public static int itemValue(String path) {
        Integer exact = ITEM_VALUES.get(path);
        if (exact != null) return exact;
        if (path.endsWith("shulker_box")) return 200;
        if (path.startsWith("netherite_")) return 400;
        if (path.startsWith("diamond_")) return 80;
        if (path.startsWith("iron_")) return 10;
        return 0;
    }

    /**
     * Map a sound identifier path ({@code block.chest.open}, {@code entity.generic.explode})
     * to a signal contribution. Returns {@code null} for sounds with no
     * structure-related meaning.
     */
    public static SignalHit soundSignal(String path) {
        if (path.contains("chest.open") || path.contains("chest.close")
            || path.contains("shulker_box.open") || path.contains("shulker_box.close")
            || path.contains("barrel.open") || path.contains("barrel.close")) {
            return new SignalHit(SignalType.CONTAINER_ACCESS, 0.15f);
        }
        if (path.contains("generic.explode") || path.contains("tnt.primed")) {
            return new SignalHit(SignalType.EXPLOSION_TRACE, 0.30f);
        }
        if (path.contains("piston.in") || path.contains("piston.out")
            || path.contains("lever.click") || path.contains("redstone_torch")
            || path.contains("repeater.click") || path.contains("comparator.click")
            || path.contains("button.click") || path.contains("note_block")) {
            return new SignalHit(SignalType.REDSTONE_BOUNDARY, 0.08f);
        }
        if (path.contains("furnace.fire_crackle") || path.contains("potion.break")
            || path.contains("bottle.fill") || path.contains("brewing_stand")) {
            return new SignalHit(SignalType.FARM_ACTIVITY, 0.05f);
        }
        if (path.contains(".break") || path.contains(".place") || path.contains(".hit")) {
            return new SignalHit(SignalType.PURE_BLOCK_UPDATE, 0.04f);
        }
        if (path.contains("experience_orb.pickup") || path.contains("player.attack")
            || path.contains("mob")) {
            return new SignalHit(SignalType.ENTITY_ACTIVITY, 0.03f);
        }
        return null;
    }

    /**
     * Map a particle type path ({@code flame}, {@code redstone}, {@code happy_villager})
     * to a signal contribution.
     */
    public static SignalHit particleSignal(String path) {
        return switch (path) {
            case "redstone", "dust" -> new SignalHit(SignalType.REDSTONE_BOUNDARY, 0.05f);
            case "flame", "smoke", "large_smoke", "campfire_cosy_smoke", "campfire_signal_smoke" ->
                new SignalHit(SignalType.FARM_ACTIVITY, 0.03f);
            case "happy_villager" -> new SignalHit(SignalType.FARM_ACTIVITY, 0.08f);
            case "enchanted_hit", "crit", "sweep_attack" -> new SignalHit(SignalType.ENTITY_ACTIVITY, 0.05f);
            case "portal" -> new SignalHit(SignalType.EXPLOSION_TRACE, 0.02f);
            default -> null;
        };
    }
}
