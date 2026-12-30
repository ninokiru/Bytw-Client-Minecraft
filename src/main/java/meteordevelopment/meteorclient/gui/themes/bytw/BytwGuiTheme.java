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
 * Dark variant. The palette is lifted from LiquidBounce's published theme
 * colors (src-theme/src/colors.scss in CCBlueX/LiquidBounce): pure black
 * surfaces under pure white text with a #4677FF accent, and the client's own
 * success/error/warning colors for plus/minus/favorite. One accent, thin
 * bars, no gradients.
 */
public class BytwGuiTheme extends MeteorGuiTheme {
    // LiquidBounce --accent-color: #4677ff
    public static final SettingColor ACCENT = new SettingColor(70, 119, 255);
    // LiquidBounce --success-color: #4dac68
    public static final SettingColor SUCCESS = new SettingColor(77, 172, 104);
    // LiquidBounce --error-color: #fc4130
    public static final SettingColor ERROR = new SettingColor(252, 65, 48);
    // LiquidBounce --warning-color: #efbf04
    public static final SettingColor WARNING = new SettingColor(239, 191, 4);
    // LiquidBounce --text-dimmed-color: #d3d3d3
    public static final SettingColor TEXT_DIMMED = new SettingColor(211, 211, 211);

    public BytwGuiTheme() {
        this("Bytw");
    }

    public BytwGuiTheme(String name) {
        super(name);

        applyPalette();
    }

    protected void applyPalette() {
        // Accent
        accentColor.set(ACCENT);
        checkboxColor.set(ACCENT);
        plusColor.set(SUCCESS);
        minusColor.set(ERROR);
        favoriteColor.set(WARNING);

        // Text: pure white primary, LiquidBounce #d3d3d3 secondary
        textColor.set(new SettingColor(255, 255, 255));
        textSecondaryColor.set(TEXT_DIMMED);
        textHighlightColor.set(new SettingColor(70, 119, 255, 90));
        titleTextColor.set(new SettingColor(255, 255, 255));
        loggedInColor.set(SUCCESS);
        placeholderColor.set(new SettingColor(255, 255, 255, 45));

        // Surfaces: black glass; hovering goes darker like LiquidBounce (base-85 over base-80)
        backgroundColor.get().set(10, 10, 12, 228);
        backgroundColor.get(false, true).set(5, 5, 7, 236);
        backgroundColor.get(true, false).set(2, 2, 4, 242);

        // No visible outlines; separation is surface contrast, accents do the talking
        outlineColor.get().set(0, 0, 0, 30);
        outlineColor.get(false, true).set(0, 0, 0, 60);
        outlineColor.get(true, false).set(0, 0, 0, 90);

        // Enabled modules: LiquidBounce tab-active = accent at ~14%
        moduleBackground.set(new SettingColor(70, 119, 255, 46));

        // White separators/scrollbar, like the light-on-black grid of LiquidBounce
        separatorText.set(new SettingColor(255, 255, 255));
        separatorCenter.set(new SettingColor(255, 255, 255, 200));
        separatorEdges.set(new SettingColor(255, 255, 255, 70));
        scrollbarColor.get().set(255, 255, 255, 28);
        scrollbarColor.get(false, true).set(255, 255, 255, 48);
        scrollbarColor.get(true, false).set(255, 255, 255, 70);

        // Slider: accent fill on a white ghost track
        sliderHandle.get().set(ACCENT);
        sliderHandle.get(false, true).set(96, 141, 255, 255);
        sliderHandle.get(true, false).set(52, 93, 214, 255);
        sliderLeft.set(ACCENT);
        sliderRight.set(new SettingColor(255, 255, 255, 30));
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
