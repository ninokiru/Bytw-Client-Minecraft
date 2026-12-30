/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.bytw.BytwGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.utils.AlignmentX;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.systems.modules.Module;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * Module tile: same sweep motion as the Meteor theme but with an ease-out curve,
 * an accent-tinted hover wash instead of plain grey, and a faster settle so the
 * list feels responsive rather than floaty.
 */
public class WBytwModule extends WPressable implements MeteorWidget {
    private final Module module;
    private final String title;

    private double titleWidth;

    private double hoverFill;
    private double activeFill;
    private double activeBar;

    public WBytwModule(Module module, String title) {
        this.module = module;
        this.title = title;
        this.tooltip = module.description;

        if (module.isActive()) {
            hoverFill = 1;
            activeFill = 1;
            activeBar = 1;
        }
    }

    @Override
    public double pad() {
        return theme.scale(4);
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

        // Frame-rate independent exponential ease-out
        double hoverTarget = mouseOver ? 1 : 0;
        double activeTarget = module.isActive() ? 1 : 0;

        hoverFill += (hoverTarget - hoverFill) * Math.min(1, delta / 45);
        activeFill += (activeTarget - activeFill) * Math.min(1, delta / 70);
        activeBar += (activeTarget - activeBar) * Math.min(1, delta / 60);

        // Active wash underneath everything (LiquidBounce: enabled = accent)
        if (activeFill > 0.01) {
            renderer.quad(x, y, width, height, theme.moduleBackground.get().copy().a((int) (46 * activeFill)));
        }

        // Hover wash sweeping in from the left, white like the LiquidBounce grid
        if (hoverFill > 0.01) {
            renderer.quad(x, y, width * hoverFill, height, theme.textColor.get().copy().a((int) (22 * hoverFill)));
        }

        // Active accent bar on the left edge
        if (activeBar > 0.01) {
            renderer.quad(x, y, theme.scale(2), height * activeBar, theme.accentColor.get().copy().a((int) (255 * activeBar)));
        }

        double pad = pad();
        double tx = x + pad;
        double w = width - pad * 2;

        if (theme.moduleAlignment.get() == AlignmentX.Center) {
            tx += w / 2 - titleWidth / 2;
        } else if (theme.moduleAlignment.get() == AlignmentX.Right) {
            tx += w - titleWidth;
        }

        renderer.text(title, tx, y + pad, theme.textColor.get(), false);
    }
}
