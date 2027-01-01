/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.classic.widgets;

import bytw.client.gui.renderer.GuiRenderer;
import bytw.client.gui.themes.classic.ClassicWidget;
import bytw.client.gui.widgets.WTooltip;
import bytw.client.renderer.text.TextRenderer;
import bytw.client.renderer.text.VanillaTextRenderer;

public class WClassicTooltip extends WTooltip implements ClassicWidget {
    public WClassicTooltip(String text) {
        super(text);
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        if (TextRenderer.get() == VanillaTextRenderer.INSTANCE) {
            renderer.fill(this, theme().backgroundColor.get());
        } else {
            renderer.quad(this, theme().backgroundColor.get());
        }
    }
}
