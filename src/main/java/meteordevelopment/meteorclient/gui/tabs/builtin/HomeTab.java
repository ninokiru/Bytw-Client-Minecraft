/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.gui.screens.CosmeticsScreen;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.tabs.WindowTabScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCard;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.swarm.Swarm;
import meteordevelopment.meteorclient.systems.modules.movement.SafeWalk;
import meteordevelopment.meteorclient.systems.modules.movement.Sprint;
import meteordevelopment.meteorclient.systems.modules.render.Fullbright;
import meteordevelopment.meteorclient.systems.modules.render.WaypointsModule;
import meteordevelopment.meteorclient.systems.modules.render.Zoom;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class HomeTab extends Tab {
    public HomeTab() {
        super("Home");
    }

    @Override
    public TabScreen createScreen(GuiTheme theme) {
        return new HomeScreen(theme, this);
    }

    @Override
    public boolean isScreen(Screen screen) {
        return screen instanceof HomeScreen;
    }

    private static class HomeScreen extends WindowTabScreen {
        public HomeScreen(GuiTheme theme, Tab tab) {
            super(theme, tab);
        }

        @Override
        public void initWidgets() {
            WTable root = add(theme.table()).expandX().minWidth(440).widget();

            // Features
            addSectionTitle(root, "Features");

            navCard(root, "Profiles", "Save and load module & HUD setups", Items.WRITABLE_BOOK, () ->
                Tabs.get(ProfilesTab.class).openScreen(theme)
            );

            navCard(root, "Waypoints", "Mark and manage important locations", Items.RECOVERY_COMPASS, () ->
                mc.gui.setScreen(theme.moduleScreen(Modules.get().get(WaypointsModule.class)))
            );

            root.row();

            navCard(root, "Cosmetics", "Capes and cosmetic extras", Items.ELYTRA, () ->
                mc.gui.setScreen(new CosmeticsScreen(theme))
            );

            navCard(root, "HUD Editor", "Keystrokes, FPS, Coordinates and more", Items.ITEM_FRAME, () ->
                Tabs.get(HudTab.class).openScreen(theme)
            );

            root.row();

            // Quick modules
            addSectionTitle(root, "Quick Modules");

            quickCard(root, "Zoom", "Zoom in and see further", Items.SPYGLASS, Zoom.class);
            quickCard(root, "Fullbright", "Never see the dark again", Items.GLOWSTONE, Fullbright.class);
            root.row();
            quickCard(root, "Sprint", "Toggle sprint while playing", Items.SUGAR, Sprint.class);
            quickCard(root, "SafeWalk", "Never walk off edges again", Items.FEATHER, SafeWalk.class);
            root.row();

            // More
            addSectionTitle(root, "More");

            navCard(root, "All Modules", "Browse every module by category", Items.BOOKSHELF, () ->
                Tabs.get(ModulesTab.class).openScreen(theme)
            );

            navCard(root, "Settings", "Client, GUI and render settings", Items.COMPARATOR, () ->
                Tabs.get(ConfigTab.class).openScreen(theme)
            );

            root.row();

            navCard(root, "Accounts", "Manage Minecraft accounts", Items.PLAYER_HEAD, () ->
                mc.gui.setScreen(theme.accountsScreen())
            );

            navCard(root, "Swarm", "Control multiple clients at once", Items.LEAD, () ->
                mc.gui.setScreen(theme.moduleScreen(Modules.get().get(Swarm.class)))
            );

            root.row();
        }

        private void addSectionTitle(WTable root, String title) {
            root.add(theme.label(title)).top().pad(1);
            root.row();
        }

        private void navCard(WTable root, String title, String description, Item item, Runnable action) {
            WCard card = theme.card(title, description).icon(item.getDefaultInstance());
            card.action = action;
            root.add(card).expandCellX();
        }

        private void quickCard(WTable root, String title, String description, Item item, Class<? extends Module> moduleClass) {
            Module module = Modules.get().get(moduleClass);

            WCard card = theme.card(title, description).icon(item.getDefaultInstance()).checked(module::isActive);
            card.action = module::toggle;
            card.rightClickAction = () -> mc.gui.setScreen(theme.moduleScreen(module));
            card.tooltip = "Click to toggle, right click for settings.";
            root.add(card).expandCellX();
        }

        @Override
        public boolean toClipboard() {
            return false;
        }

        @Override
        public boolean fromClipboard() {
            return false;
        }
    }
}
