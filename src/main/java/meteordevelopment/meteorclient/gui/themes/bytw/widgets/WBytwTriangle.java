/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.bytw.BytwGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.pressable.WTriangle;

/**
 * Expand toggle in the Rise style: two 2px bars, collapsed = plus (+),
 * expanded = minus (-). WWindow drives rotation from 0 (expanded) to -90
 * (collapsed), so the vertical bar shrinks as the panel opens.
 */
public class WBytwTriangle extends WTriangle implements MeteorWidget {
    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        BytwGuiTheme t = (BytwGuiTheme) theme();

        double s = Math.min(width, height);
        double th = Math.max(1, theme.scale(2));
        double cx = x + width / 2;
        double cy = y + height / 2;

        renderer.quad(cx - s / 2, cy - th / 2, s, th, t.textColor.get());

        double f = Math.min(1, Math.abs(rotation) / 90);
        if (f > 0.05) {
            double h = s * f;
            renderer.quad(cx - th / 2, cy - h / 2, th, h, t.textColor.get());
        }
    }
}
