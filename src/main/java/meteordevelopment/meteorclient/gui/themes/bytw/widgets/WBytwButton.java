/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.gui.themes.bytw.BytwGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.pressable.WMeteorButton;

/**
 * Button with eased hover motion: the surface lifts and a thin accent underline
 * grows in from the left, the same motion language the module tiles use.
 */
public class WBytwButton extends WMeteorButton implements MeteorWidget {
    private double hoverAnim;
    private double underlineAnim;

    public WBytwButton(String text, GuiTexture texture) {
        super(text, texture);
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        BytwGuiTheme theme = (BytwGuiTheme) theme();
        double pad = pad();

        // Ease-out hover progress (~140ms)
        double target = (mouseOver || pressed) ? 1 : 0;
        hoverAnim += (target - hoverAnim) * Math.min(1, delta / 50);
        underlineAnim += (target - underlineAnim) * Math.min(1, delta / 90);

        renderBackground(renderer, this, pressed, mouseOver);

        // Soft accent glow while hovered - tinted, not a white flash
        if (hoverAnim > 0.01) {
            renderer.quad(x + 1, y + 1, width - 2, height - 2, theme.accentColor.get().copy().a((int) (30 * hoverAnim)));
        }

        // Accent underline growing from the left
        if (underlineAnim > 0.01) {
            double s = theme.scale(2);
            renderer.quad(x, y + height - s, width * underlineAnim, s, theme.accentColor.get().copy().a((int) (200 * underlineAnim)));
        }

        if (text != null) {
            renderer.text(text, x + width / 2 - textWidth / 2, y + pad, theme.textColor.get(), false);
        } else {
            double ts = theme.textHeight();
            renderer.quad(x + width / 2 - ts / 2, y + pad, ts, ts, texture, theme.textColor.get());
        }
    }
}
