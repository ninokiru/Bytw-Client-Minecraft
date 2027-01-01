/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.bytw.BytwGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * Module row styled after the Rise client click GUI:
 * - title centered in the row, dimmed grey while off
 * - enabled: accent colored text with a soft glow (Rise text-shadow)
 * - hover: slightly lighter row background, text brightens
 * - left click toggles, right click opens the module settings screen
 */
public class WBytwModule extends WPressable implements MeteorWidget {
    // Rise: dimmed module text (#d3d3d3)
    private static final Color TEXT_OFF = new Color(211, 211, 211);

    private final Module module;
    private final String title;

    private double titleWidth;

    private double hoverFill;
    private double activeFill;

    public WBytwModule(Module module, String title) {
        this.module = module;
        this.title = title;
        this.tooltip = module.description;

        if (module.isActive()) {
            hoverFill = 1;
            activeFill = 1;
        }
    }

    @Override
    public double pad() {
        return theme.scale(6);
    }

    @Override
    protected void onCalculateSize() {
        double pad = pad();

        if (titleWidth == 0) titleWidth = theme.textWidth(title);

        width = pad + titleWidth + pad;
        height = pad + theme.textHeight() + pad;
    }

    @Override
    protected void onPressed(int button) {
        if (button == MOUSE_BUTTON_LEFT) module.toggle();
        else if (button == MOUSE_BUTTON_RIGHT) mc.gui.setScreen(theme.moduleScreen(module));
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        BytwGuiTheme theme = (BytwGuiTheme) theme();

        double hoverTarget = mouseOver ? 1 : 0;
        double activeTarget = module.isActive() ? 1 : 0;

        hoverFill += (hoverTarget - hoverFill) * Math.min(1, delta / 45);
        activeFill += (activeTarget - activeFill) * Math.min(1, delta / 70);

        // Hover: slightly lighter surface step (Rise: base at 85% opacity)
        if (hoverFill > 0.01) {
            renderer.quad(x, y, width, height, theme.backgroundColor.get(true, false).copy().a((int) (200 * hoverFill)));
        }

        double pad = pad();
        double tx = x + width / 2 - titleWidth / 2;
        double ty = y + pad;

        // Active glow: soft accent halo behind the text (Rise text-shadow accent 0 8px)
        if (activeFill > 0.01) {
            Color glow = theme.accentColor.get().copy().a((int) (70 * activeFill));
            double d = Math.max(1, theme.scale(1));
            renderer.text(title, tx - d, ty, glow, false);
            renderer.text(title, tx + d, ty, glow, false);
            renderer.text(title, tx, ty - d, glow, false);
            renderer.text(title, tx, ty + d, glow, false);
        }

        // Label: accent when enabled, dimmed grey when off, brighter on hover
        Color label;
        if (activeFill > 0.01) {
            label = theme.accentColor.get().copy().a(255);
            label.r = (int) (TEXT_OFF.r + (theme.accentColor.get().r - TEXT_OFF.r) * activeFill);
            label.g = (int) (TEXT_OFF.g + (theme.accentColor.get().g - TEXT_OFF.g) * activeFill);
            label.b = (int) (TEXT_OFF.b + (theme.accentColor.get().b - TEXT_OFF.b) * activeFill);
        } else {
            label = TEXT_OFF.copy();
            if (hoverFill > 0.01) {
                Color hover = theme.textColor.get();
                label.r = (int) (TEXT_OFF.r + (hover.r - TEXT_OFF.r) * hoverFill);
                label.g = (int) (TEXT_OFF.g + (hover.g - TEXT_OFF.g) * hoverFill);
                label.b = (int) (TEXT_OFF.b + (hover.b - TEXT_OFF.b) * hoverFill);
            }
        }
        label.a = 255;

        renderer.text(title, tx, ty, label, false);
    }
}
