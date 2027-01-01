/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.classic.widgets.pressable;

import bytw.client.gui.renderer.GuiRenderer;
import bytw.client.gui.themes.classic.ClassicGuiTheme;
import bytw.client.gui.themes.classic.ClassicWidget;
import bytw.client.gui.widgets.pressable.WPlus;

public class WClassicPlus extends WPlus implements ClassicWidget {
    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        ClassicGuiTheme theme = theme();
        double pad = pad();
        double s = theme.scale(3);

        renderBackground(renderer, this, pressed, mouseOver);
        renderer.quad(x + pad, y + height / 2 - s / 2, width - pad * 2, s, theme.plusColor.get());
        renderer.quad(x + width / 2 - s / 2, y + pad, s, height - pad * 2, theme.plusColor.get());
    }
}
