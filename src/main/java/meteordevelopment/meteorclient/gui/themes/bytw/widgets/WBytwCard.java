/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.bytw.BytwGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.pressable.WMeteorCard;

/**
 * Card: hover lifts the surface with an eased accent wash and the left accent bar
 * brightens as the pointer arrives, matching the module tiles.
 */
public class WBytwCard extends WMeteorCard {
    private double hoverAnim;

    public WBytwCard(String title, String description) {
        super(title, description);
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        BytwGuiTheme theme = (BytwGuiTheme) theme();

        hoverAnim += ((mouseOver || pressed ? 1 : 0) - hoverAnim) * Math.min(1, delta / 55);

        super.onRender(renderer, mouseX, mouseY, delta);

        // Accent bar on the left edge, brightening on hover
        if (accentBar) {
            double s = theme.scale(2);
            renderer.quad(x, y, s, height, theme.accentColor.get().copy().a((int) (140 + 115 * hoverAnim)));
        }
    }
}
