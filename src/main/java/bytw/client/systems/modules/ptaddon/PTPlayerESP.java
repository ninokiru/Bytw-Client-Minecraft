/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import bytw.client.events.render.Render3DEvent;
import bytw.client.renderer.ShapeMode;
import bytw.client.settings.*;
import bytw.client.systems.modules.Categories;
import bytw.client.systems.modules.Module;
import bytw.client.systems.modules.render.Nametags;
import bytw.client.utils.entity.EntityUtils;
import bytw.client.utils.render.color.Color;
import bytw.client.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PT Player ESP - Enhanced player ESP with threat assessment,
 * gear inspection, and advanced tracking.
 */
public class PTPlayerESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgThreat = settings.createGroup("Threat Assessment");
    private final SettingGroup sgGear = settings.createGroup("Gear Inspection");
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgTracking = settings.createGroup("Tracking");

    // General
    private final Setting<Boolean> replaceVanillaNametags = sgGeneral.add(new BoolSetting.Builder()
        .name("replace-vanilla-nametags")
        .description("Replace vanilla Nametags module with enhanced version.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Double> maxDistance = sgGeneral.add(new DoubleSetting.Builder()
        .name("max-distance")
        .description("Maximum distance to render player ESP.")
        .defaultValue(200)
        .min(20)
        .sliderMax(500)
        .build()
    );

    private final Setting<Boolean> showThroughWalls = sgGeneral.add(new BoolSetting.Builder()
        .name("show-through-walls")
        .description("Show players through walls.")
        .defaultValue(true)
        .build()
    );

    // Threat Assessment
    private final Setting<Boolean> enableThreatAssessment = sgThreat.add(new BoolSetting.Builder()
        .name("enable-threat-assessment")
        .description("Calculate and display threat level for each player.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ThreatMode> threatMode = sgThreat.add(new EnumSetting.Builder<ThreatMode>()
        .name("threat-mode")
        .description("How to calculate threat level.")
        .defaultValue(ThreatMode.Composite)
        .visible(enableThreatAssessment::get)
        .build()
    );

    private final Setting<Boolean> showThreatLevel = sgThreat.add(new BoolSetting.Builder()
        .name("show-threat-level")
        .description("Display threat level above player.")
        .defaultValue(true)
        .visible(enableThreatAssessment::get)
        .build()
    );

    private final Setting<SettingColor> lowThreatColor = sgThreat.add(new ColorSetting.Builder()
        .name("low-threat-color")
        .description("Color for low threat players.")
        .defaultValue(new SettingColor(0, 255, 0, 200))
        .visible(enableThreatAssessment::get)
        .build()
    );

    private final Setting<SettingColor> mediumThreatColor = sgThreat.add(new ColorSetting.Builder()
        .name("medium-threat-color")
        .description("Color for medium threat players.")
        .defaultValue(new SettingColor(255, 165, 0, 200))
        .visible(enableThreatAssessment::get)
        .build()
    );

    private final Setting<SettingColor> highThreatColor = sgThreat.add(new ColorSetting.Builder()
        .name("high-threat-color")
        .description("Color for high threat players.")
        .defaultValue(new SettingColor(255, 0, 0, 200))
        .visible(enableThreatAssessment::get)
        .build()
    );

    private final Setting<SettingColor> extremeThreatColor = sgThreat.add(new ColorSetting.Builder()
        .name("extreme-threat-color")
        .description("Color for extreme threat players (full netherite, etc.)")
        .defaultValue(new SettingColor(255, 0, 255, 200))
        .visible(enableThreatAssessment::get)
        .build()
    );

    // Gear Inspection
    private final Setting<Boolean> inspectArmor = sgGear.add(new BoolSetting.Builder()
        .name("inspect-armor")
        .description("Show armor durability and enchantments.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> inspectMainHand = sgGear.add(new BoolSetting.Builder()
        .name("inspect-main-hand")
        .description("Show main hand item.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> inspectOffHand = sgGear.add(new BoolSetting.Builder()
        .name("inspect-off-hand")
        .description("Show offhand item (totem, shield, etc.)")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> highlightTotems = sgGear.add(new BoolSetting.Builder()
        .name("highlight-totems")
        .description("Highlight players holding totems.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> highlightNetherite = sgGear.add(new BoolSetting.Builder()
        .name("highlight-netherite")
        .description("Highlight players with netherite gear.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> highlightGodArmor = sgGear.add(new BoolSetting.Builder()
        .name("highlight-god-armor")
        .description("Highlight players with max enchantment armor.")
        .defaultValue(true)
        .build()
    );

    // Render
    private final Setting<Boolean> renderBox = sgRender.add(new BoolSetting.Builder()
        .name("render-box")
        .description("Render bounding box around players.")
        .defaultValue(true)
        .build()
    );

    private final Setting<ShapeMode> boxShapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("box-shape-mode")
        .description("How to render player boxes.")
        .defaultValue(ShapeMode.Both)
        .visible(renderBox::get)
        .build()
    );

    private final Setting<SettingColor> friendColor = sgRender.add(new ColorSetting.Builder()
        .name("friend-color")
        .description("Color for friends.")
        .defaultValue(new SettingColor(0, 255, 255, 150))
        .visible(renderBox::get)
        .build()
    );

    private final Setting<SettingColor> neutralColor = sgRender.add(new ColorSetting.Builder()
        .name("neutral-color")
        .description("Color for neutral players.")
        .defaultValue(new SettingColor(255, 255, 255, 150))
        .visible(renderBox::get)
        .build()
    );

    private final Setting<SettingColor> enemyColor = sgRender.add(new ColorSetting.Builder()
        .name("enemy-color")
        .description("Color for enemies.")
        .defaultValue(new SettingColor(255, 100, 100, 150))
        .visible(renderBox::get)
        .build()
    );

    private final Setting<Boolean> showHealth = sgRender.add(new BoolSetting.Builder()
        .name("show-health")
        .description("Show health bar.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showArmorDurability = sgRender.add(new BoolSetting.Builder()
        .name("show-armor-durability")
        .description("Show armor durability bars.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> showPotionEffects = sgRender.add(new BoolSetting.Builder()
        .name("show-potion-effects")
        .description("Show active potion effects.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Double> textScale = sgRender.add(new DoubleSetting.Builder()
        .name("text-scale")
        .description("Scale of info text.")
        .defaultValue(1.0)
        .min(0.5)
        .sliderMax(2)
        .build()
    );

    // Tracking
    private final Setting<Boolean> trackPlayers = sgTracking.add(new BoolSetting.Builder()
        .name("track-players")
        .description("Track player positions over time.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> trackDuration = sgTracking.add(new IntSetting.Builder()
        .name("track-duration")
        .description("How long to track players (minutes).")
        .defaultValue(30)
        .min(1)
        .sliderMax(120)
        .visible(trackPlayers::get)
        .build()
    );

    private final Setting<Boolean> showLastSeen = sgTracking.add(new BoolSetting.Builder()
        .name("show-last-seen")
        .description("Show last seen position for tracked players.")
        .defaultValue(true)
        .visible(trackPlayers::get)
        .build()
    );

    private final Setting<SettingColor> trailColor = sgTracking.add(new ColorSetting.Builder()
        .name("trail-color")
        .description("Color for player movement trails.")
        .defaultValue(new SettingColor(255, 255, 0, 100))
        .visible(trackPlayers::get)
        .build()
    );

    // Internal
    private final Map<UUID, PlayerTrackData> playerTracks = new ConcurrentHashMap<>();

    public PTPlayerESP() {
        super(Categories.Render, "pt-player-esp", "Enhanced player ESP with threat assessment, gear inspection, and tracking.");
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        for (Player player : mc.level.players()) {
            if (player == mc.player) continue;
            if (!player.isAlive()) continue;
            
            double dx = player.getX() - mc.player.getX();
            double dy = player.getY() - mc.player.getY();
            double dz = player.getZ() - mc.player.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            
            if (dist > maxDistance.get()) continue;
            
            if (!showThroughWalls.get() && !mc.player.hasLineOfSight(player)) continue;
            
            renderPlayerESP(event, player, dist);
            
            if (trackPlayers.get()) {
                updateTrackData(player);
            }
        }
    }

    private void renderPlayerESP(Render3DEvent event, Player player, double distance) {
        // Calculate threat level
        ThreatLevel threat = ThreatLevel.NONE;
        if (enableThreatAssessment.get()) {
            threat = calculateThreat(player);
        }
        
        // Determine color
        SettingColor color = getPlayerColor(player, threat);
        
        // Render box
        if (renderBox.get()) {
            AABB box = player.getBoundingBox().inflate(0.1);
            event.renderer.box(box, color, color, boxShapeMode.get(), 0);
        }
        
        // Render threat level
        if (enableThreatAssessment.get() && showThreatLevel.get() && threat != ThreatLevel.NONE) {
            // Render threat indicator above player
        }
        
        // Render gear info
        if (inspectArmor.get() || inspectMainHand.get() || inspectOffHand.get()) {
            renderGearInfo(event, player);
        }
        
        // Render health
        if (showHealth.get()) {
            renderHealthBar(event, player);
        }
        
        // Render trail
        if (trackPlayers.get()) {
            renderTrail(event, player);
        }
    }

    private SettingColor getPlayerColor(Player player, ThreatLevel threat) {
        // Check friend status first
        // (Would check Friends system)
        
        // Then threat level
        if (enableThreatAssessment.get()) {
            return switch (threat) {
                case LOW -> lowThreatColor.get();
                case MEDIUM -> mediumThreatColor.get();
                case HIGH -> highThreatColor.get();
                case EXTREME -> extremeThreatColor.get();
                default -> neutralColor.get();
            };
        }
        
        return neutralColor.get();
    }

    private ThreatLevel calculateThreat(Player player) {
        int score = 0;
        
        // Armor score - iterate through armor slots
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            
            if (stack.getItem().toString().contains("netherite")) score += 10;
            if (stack.getItem().toString().contains("diamond")) score += 5;
            if (stack.getItem().toString().contains("iron")) score += 2;
            
            // Enchantments would add more score
        }
        
        // Weapon score
        ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.isEmpty()) {
            if (mainHand.getItem().toString().contains("netherite")) score += 15;
            if (mainHand.getItem().toString().contains("diamond")) score += 8;
        }
        
        // Totem check
        ItemStack offHand = player.getOffhandItem();
        if (offHand.getItem() == net.minecraft.world.item.Items.TOTEM_OF_UNDYING) score += 20;
        
        // Health
        float health = player.getHealth() + player.getAbsorptionAmount();
        if (health > 20) score += 10;
        else if (health > 15) score += 5;
        
        // Potion effects
        if (!player.getActiveEffects().isEmpty()) score += 5;
        
        return switch (threatMode.get()) {
            case Composite -> {
                if (score >= 60) yield ThreatLevel.EXTREME;
                if (score >= 40) yield ThreatLevel.HIGH;
                if (score >= 20) yield ThreatLevel.MEDIUM;
                if (score >= 10) yield ThreatLevel.LOW;
                yield ThreatLevel.NONE;
            }
            case ArmorOnly -> {
                // Simplified armor-only calculation
                int armorScore = 0;
                for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack stack = player.getItemBySlot(slot);
                    if (stack.getItem().toString().contains("netherite")) armorScore += 3;
                    else if (stack.getItem().toString().contains("diamond")) armorScore += 2;
                    else if (stack.getItem().toString().contains("iron")) armorScore += 1;
                }
                if (armorScore >= 10) yield ThreatLevel.EXTREME;
                if (armorScore >= 6) yield ThreatLevel.HIGH;
                if (armorScore >= 3) yield ThreatLevel.MEDIUM;
                if (armorScore >= 1) yield ThreatLevel.LOW;
                yield ThreatLevel.NONE;
            }
            case WeaponOnly -> {
                // Weapon-based only
                int weaponScore = 0;
                if (!player.getMainHandItem().isEmpty() && 
                    player.getMainHandItem().getItem().toString().contains("netherite")) weaponScore = 10;
                else if (!player.getMainHandItem().isEmpty() && 
                         player.getMainHandItem().getItem().toString().contains("diamond")) weaponScore = 5;
                
                if (weaponScore >= 10) yield ThreatLevel.EXTREME;
                if (weaponScore >= 5) yield ThreatLevel.HIGH;
                yield ThreatLevel.LOW;
            }
        };
    }

    private void renderGearInfo(Render3DEvent event, Player player) {
        // Gear info renders as text above player - use render2D in a mixin or separate handler
        // For now, the threat level color on the box conveys the assessment
    }

    private void renderHealthBar(Render3DEvent event, Player player) {
        double x = player.getX();
        double y = player.getY() + player.getBbHeight() + 0.5;
        double z = player.getZ();
        float health = player.getHealth() + player.getAbsorptionAmount();
        float maxHealth = player.getMaxHealth() + player.getAbsorptionAmount();
        float pct = Math.max(0, Math.min(1, health / maxHealth));

        double barWidth = 1.0;
        double barHeight = 0.1;
        double x1 = x - barWidth * 0.5;
        double x2 = x + barWidth * 0.5;
        double y1 = y;
        double y2 = y + barHeight;

        Color bg = new Color(0, 0, 0, 180);
        Color fg = pct > 0.6 ? new Color(0, 200, 0, 220) : pct > 0.3 ? new Color(220, 180, 0, 220) : new Color(220, 0, 0, 220);
        event.renderer.box(new AABB(x1, y1, z - 0.05, x2, y2, z + 0.05), bg, bg, ShapeMode.Both, 0);
        event.renderer.box(new AABB(x1, y1, z - 0.05, x1 + barWidth * pct, y2, z + 0.05), fg, fg, ShapeMode.Both, 0);
    }

    private void renderTrail(Render3DEvent event, Player player) {
        PlayerTrackData track = playerTracks.get(player.getUUID());
        if (track == null || track.positions.size() < 2) return;

        SettingColor color = trailColor.get();
        if (color == null) return;

        for (int i = 1; i < track.positions.size(); i++) {
            PlayerTrackData.Position a = track.positions.get(i - 1);
            PlayerTrackData.Position b = track.positions.get(i);
            event.renderer.line(a.x, a.y + 0.5, a.z, b.x, b.y + 0.5, b.z, color, color);
        }
    }

    private void updateTrackData(Player player) {
        PlayerTrackData data = playerTracks.computeIfAbsent(player.getUUID(), 
            k -> new PlayerTrackData(player.getUUID(), player.getName().getString()));
        data.addPosition(player.getX(), player.getY(), player.getZ());
    }

    public enum ThreatMode {
        Composite("Composite", "Combined armor, weapon, health, and effects"),
        ArmorOnly("Armor Only", "Based only on armor quality"),
        WeaponOnly("Weapon Only", "Based only on weapon quality");

        private final String name;
        private final String description;

        ThreatMode(String name, String description) {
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

    public enum ThreatLevel {
        NONE("None", "No significant threat"),
        LOW("Low", "Basic gear, low threat"),
        MEDIUM("Medium", "Decent gear, moderate threat"),
        HIGH("High", "Good gear, high threat"),
        EXTREME("Extreme", "Full netherite/god gear, extreme threat");

        private final String name;
        private final String description;

        ThreatLevel(String name, String description) {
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

    public static class PlayerTrackData {
        public final UUID uuid;
        public final String name;
        public final List<Position> positions = new ArrayList<>();
        public long lastSeen;
        public ThreatLevel lastThreat;

        public PlayerTrackData(UUID uuid, String name) {
            this.uuid = uuid;
            this.name = name;
        }

        public void addPosition(double x, double y, double z) {
            positions.add(new Position(x, y, z, System.currentTimeMillis()));
            
            // Limit track length
            long cutoff = System.currentTimeMillis() - 30 * 60 * 1000; // 30 minutes
            positions.removeIf(p -> p.timestamp < cutoff);
        }

        public static class Position {
            public final double x, y, z;
            public final long timestamp;

            public Position(double x, double y, double z, long timestamp) {
                this.x = x;
                this.y = y;
                this.z = z;
                this.timestamp = timestamp;
            }
        }
    }
}