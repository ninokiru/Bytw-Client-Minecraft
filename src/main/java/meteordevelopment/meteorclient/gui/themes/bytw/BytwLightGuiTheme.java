/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw;

import meteordevelopment.meteorclient.utils.render.color.SettingColor;

/**
 * Bytw Light. The white-dominant variant of the Bytw theme: near-white
 * neutral surfaces, near-black text, the shared violet accent darkened for
 * contrast on white. The motion system is shared with the dark theme; only
 * the palette differs.
 */
public class BytwLightGuiTheme extends BytwGuiTheme {
    // Darkened accent for contrast on white surfaces: #634ade
    public static final SettingColor ACCENT_LIGHT = new SettingColor(99, 74, 222);

    public BytwLightGuiTheme() {
        super("Bytw Light");
    }

    @Override
    protected void applyPalette() {
        // Accent darkened for the light surface; states follow
        accentColor.set(ACCENT_LIGHT);
        checkboxColor.set(ACCENT_LIGHT);
        plusColor.set(SUCCESS);
        minusColor.set(ERROR);
        favoriteColor.set(WARNING);

        // Text: near-black primary, neutral grey secondary
        textColor.set(new SettingColor(24, 25, 32));
        textSecondaryColor.set(new SettingColor(96, 98, 110));
        textHighlightColor.set(new SettingColor(124, 92, 255, 70));
        titleTextColor.set(new SettingColor(16, 17, 22));
        loggedInColor.set(new SettingColor(22, 148, 84));
        placeholderColor.set(new SettingColor(24, 25, 32, 55));

        // Surfaces: off-white ladder, hovering darkens slightly (light-theme convention)
        backgroundColor.get().set(249, 249, 252, 238);
        backgroundColor.get(false, true).set(241, 242, 247, 242);
        backgroundColor.get(true, false).set(230, 231, 239, 246);

        // Hairline outlines, barely visible
        outlineColor.get().set(24, 25, 32, 40);
        outlineColor.get(false, true).set(24, 25, 32, 70);
        outlineColor.get(true, false).set(24, 25, 32, 100);

        // Enabled modules: accent wash on white
        moduleBackground.set(new SettingColor(124, 92, 255, 34));

        // Dark separators/scrollbar for the light surface
        separatorText.set(new SettingColor(24, 25, 32));
        separatorCenter.set(new SettingColor(24, 25, 32, 170));
        separatorEdges.set(new SettingColor(24, 25, 32, 50));
        scrollbarColor.get().set(24, 25, 32, 45);
        scrollbarColor.get(false, true).set(24, 25, 32, 70);
        scrollbarColor.get(true, false).set(24, 25, 32, 100);

        // Slider: accent fill on a dark ghost track
        sliderHandle.get().set(ACCENT_LIGHT);
        sliderHandle.get(false, true).set(120, 96, 240, 255);
        sliderHandle.get(true, false).set(80, 58, 190, 255);
        sliderLeft.set(ACCENT_LIGHT);
        sliderRight.set(new SettingColor(24, 25, 32, 26));
    }
}
