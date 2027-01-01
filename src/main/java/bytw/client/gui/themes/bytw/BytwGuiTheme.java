/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.bytw;

import bytw.client.gui.GuiTheme;
import bytw.client.gui.renderer.packer.GuiTexture;
import bytw.client.gui.themes.bytw.widgets.WBytwButton;
import bytw.client.gui.themes.bytw.widgets.WBytwModule;
import bytw.client.gui.themes.bytw.widgets.WBytwTopBar;
import bytw.client.gui.themes.bytw.widgets.WBytwTriangle;
import bytw.client.gui.themes.bytw.widgets.WBytwWindow;
import bytw.client.gui.themes.classic.ClassicGuiTheme;
import bytw.client.gui.widgets.WTopBar;
import bytw.client.gui.widgets.containers.WWindow;
import bytw.client.gui.widgets.pressable.WButton;
import bytw.client.gui.widgets.pressable.WTriangle;
import bytw.client.gui.widgets.WWidget;
import bytw.client.systems.modules.Module;
import bytw.client.utils.render.color.SettingColor;

/**
 * The Bytw theme.
 * <p>
 * Dark variant, 2026-27 look: neutral deep surfaces (a three-step ladder from
 * base to pressed, separation by contrast instead of outlines), a single
 * violet-indigo accent, soft accent-tinted hover states, no gradients and no
 * glass-everywhere - the restrained end of the modern client spectrum
 * (Rise / Novoline / LiquidBounce Nextgen territory, minus the slop patterns).
 */
public class BytwGuiTheme extends ClassicGuiTheme {
    // Primary accent: violet-indigo #7c5cff
    public static final SettingColor ACCENT = new SettingColor(124, 92, 255);
    // #4ade80
    public static final SettingColor SUCCESS = new SettingColor(74, 222, 128);
    // #f87171
    public static final SettingColor ERROR = new SettingColor(248, 113, 113);
    // #fbbf24
    public static final SettingColor WARNING = new SettingColor(251, 191, 36);
    // #9ca0ab
    public static final SettingColor TEXT_DIMMED = new SettingColor(156, 160, 171);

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

        // Text: near-white primary on the neutral ladder
        textColor.set(new SettingColor(235, 236, 242));
        textSecondaryColor.set(TEXT_DIMMED);
        textHighlightColor.set(new SettingColor(124, 92, 255, 90));
        titleTextColor.set(new SettingColor(245, 246, 250));
        loggedInColor.set(SUCCESS);
        placeholderColor.set(new SettingColor(235, 236, 242, 45));

        // Surfaces: three-step neutral ladder, hover and press are readable states
        backgroundColor.get().set(13, 14, 18, 230);
        backgroundColor.get(false, true).set(19, 21, 27, 236);
        backgroundColor.get(true, false).set(25, 27, 35, 242);

        // No visible outlines; separation is surface contrast, accents do the talking
        outlineColor.get().set(0, 0, 0, 30);
        outlineColor.get(false, true).set(0, 0, 0, 60);
        outlineColor.get(true, false).set(0, 0, 0, 90);

        // Enabled modules: accent at ~15%
        moduleBackground.set(new SettingColor(124, 92, 255, 40));

        // White separators/scrollbar, like the light-on-black grid of LiquidBounce
        separatorText.set(new SettingColor(255, 255, 255));
        separatorCenter.set(new SettingColor(255, 255, 255, 200));
        separatorEdges.set(new SettingColor(255, 255, 255, 70));
        scrollbarColor.get().set(255, 255, 255, 28);
        scrollbarColor.get(false, true).set(255, 255, 255, 48);
        scrollbarColor.get(true, false).set(255, 255, 255, 70);

        // Slider: accent fill on a neutral ghost track
        sliderHandle.get().set(ACCENT);
        sliderHandle.get(false, true).set(150, 124, 255, 255);
        sliderHandle.get(true, false).set(98, 72, 214, 255);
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
    public WWindow window(WWidget icon, String title) {
        return w(new WBytwWindow(icon, title));
    }

    @Override
    public WTriangle triangle() {
        return w(new WBytwTriangle());
    }

    @Override
    public WTopBar topBar() {
        return w(new WBytwTopBar());
    }
}
