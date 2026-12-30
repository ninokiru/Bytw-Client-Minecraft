/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.gui.themes.bytw.widgets.WBytwButton;
import meteordevelopment.meteorclient.gui.themes.bytw.widgets.WBytwCard;
import meteordevelopment.meteorclient.gui.themes.bytw.widgets.WBytwModule;
import meteordevelopment.meteorclient.gui.themes.bytw.widgets.WBytwTopBar;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WTopBar;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCard;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

/**
 * The Bytw theme.
 * <p>
 * A dark, flat, low-chrome visual language compiled from what modern utility clients do well:
 * deep charcoal surfaces instead of translucent grey, a single restrained teal accent used
 * sparingly (active states and thin bars only), and short eased motion on hover instead of
 * instant color swaps. Deliberately avoids the gradient-everything look.
 */
public class BytwGuiTheme extends MeteorGuiTheme {
    public static final SettingColor ACCENT = new SettingColor(0, 214, 196);

    public BytwGuiTheme() {
        super("Bytw");

        applyPalette();
    }

    private void applyPalette() {
        // Accent
        accentColor.set(ACCENT);
        checkboxColor.set(ACCENT);
        favoriteColor.set(new SettingColor(255, 184, 64));

        // Text hierarchy: bright primary, muted secondary
        textColor.set(new SettingColor(235, 235, 240));
        textSecondaryColor.set(new SettingColor(140, 142, 152));
        titleTextColor.set(new SettingColor(250, 250, 255));
        placeholderColor.set(new SettingColor(235, 235, 240, 30));

        // Surfaces: deep charcoal, barely lifted on hover
        backgroundColor.get().set(14, 14, 18, 228);
        backgroundColor.get(false, true).set(21, 22, 28, 236);
        backgroundColor.get(true, false).set(26, 27, 34, 240);

        // Outlines stay near-invisible; separation comes from surface contrast
        outlineColor.get().set(0, 0, 0, 160);
        outlineColor.get(false, true).set(6, 6, 9, 180);
        outlineColor.get(true, false).set(10, 10, 14, 200);

        // Active module fill: a dim accent wash, not grey
        moduleBackground.set(new SettingColor(0, 214, 196, 36));

        // Slider follows the accent
        sliderHandle.get().set(ACCENT);
        sliderHandle.get(false, true).set(40, 226, 208, 255);
        sliderHandle.get(true, false).set(70, 234, 218, 255);
        sliderLeft.set(new SettingColor(0, 160, 148));

        // Scrollbar blends into the surface
        scrollbarColor.get().set(28, 29, 36, 200);
        scrollbarColor.get(false, true).set(38, 39, 48, 210);
        scrollbarColor.get(true, false).set(46, 47, 58, 220);
    }

    // Widgets with motion

    @Override
    protected WButton button(String text, GuiTexture texture) {
        return w(new WBytwButton(text, texture));
    }

    @Override
    public WWidget module(Module module, String title) {
        return w(new WBytwModule(module, title));
    }

    @Override
    public WCard card(String title, String description) {
        return w(new WBytwCard(title, description));
    }

    @Override
    public WTopBar topBar() {
        return w(new WBytwTopBar());
    }
}
