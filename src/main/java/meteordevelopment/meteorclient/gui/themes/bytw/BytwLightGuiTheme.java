/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw;

import meteordevelopment.meteorclient.utils.render.color.SettingColor;

/**
 * Bytw Light. The white-dominant variant of the Bytw theme, in the spirit of
 * the light themes shipped by clients like Rise: near-white surfaces, black
 * text, the same #4677FF accent. The motion system is shared with the dark
 * theme; only the palette differs.
 */
public class BytwLightGuiTheme extends BytwGuiTheme {
    public BytwLightGuiTheme() {
        super("Bytw Light");
    }

    @Override
    protected void applyPalette() {
        // Accent stays LiquidBounce blue; the surfaces go white
        accentColor.set(ACCENT);
        checkboxColor.set(ACCENT);
        plusColor.set(SUCCESS);
        minusColor.set(ERROR);
        favoriteColor.set(WARNING);

        // Text: near-black primary, grey secondary (inverted from dark variant)
        textColor.set(new SettingColor(16, 16, 20));
        textSecondaryColor.set(new SettingColor(94, 96, 106));
        textHighlightColor.set(new SettingColor(70, 119, 255, 70));
        titleTextColor.set(new SettingColor(10, 10, 14));
        loggedInColor.set(new SettingColor(34, 130, 62));
        placeholderColor.set(new SettingColor(16, 16, 20, 55));

        // Surfaces: white glass, hovering darkens slightly (light-theme convention)
        backgroundColor.get().set(248, 248, 251, 238);
        backgroundColor.get(false, true).set(240, 241, 246, 242);
        backgroundColor.get(true, false).set(228, 230, 238, 246);

        // Hairline outlines, barely visible
        outlineColor.get().set(16, 16, 20, 40);
        outlineColor.get(false, true).set(16, 16, 20, 70);
        outlineColor.get(true, false).set(16, 16, 20, 100);

        // Enabled modules: accent wash on white
        moduleBackground.set(new SettingColor(70, 119, 255, 38));

        // Dark separators/scrollbar for the light surface
        separatorText.set(new SettingColor(16, 16, 20));
        separatorCenter.set(new SettingColor(16, 16, 20, 170));
        separatorEdges.set(new SettingColor(16, 16, 20, 50));
        scrollbarColor.get().set(16, 16, 20, 45);
        scrollbarColor.get(false, true).set(16, 16, 20, 70);
        scrollbarColor.get(true, false).set(16, 16, 20, 100);

        // Slider: accent fill on a dark ghost track
        sliderHandle.get().set(ACCENT);
        sliderHandle.get(false, true).set(96, 141, 255, 255);
        sliderHandle.get(true, false).set(52, 93, 214, 255);
        sliderLeft.set(ACCENT);
        sliderRight.set(new SettingColor(16, 16, 20, 26));
    }
}
