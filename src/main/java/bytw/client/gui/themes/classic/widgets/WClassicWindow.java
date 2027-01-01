/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.classic.widgets;

import bytw.client.gui.renderer.GuiRenderer;
import bytw.client.gui.themes.classic.ClassicWidget;
import bytw.client.gui.widgets.WWidget;
import bytw.client.gui.widgets.containers.WWindow;

public class WClassicWindow extends WWindow implements ClassicWidget {
    public WClassicWindow(WWidget icon, String title) {
        super(icon, title);
    }

    @Override
    protected WHeader header(WWidget icon) {
        return new WClassicHeader(icon);
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        if (expanded || animProgress > 0) {
            renderer.quad(x, y + header.height, width, height - header.height, theme().backgroundColor.get());
        }
    }

    private class WClassicHeader extends WHeader {
        public WClassicHeader(WWidget icon) {
            super(icon);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            renderer.quad(this, theme().accentColor.get());
        }
    }
}
