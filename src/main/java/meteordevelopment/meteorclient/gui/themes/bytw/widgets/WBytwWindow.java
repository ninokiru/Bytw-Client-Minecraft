/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.bytw.BytwGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WWindow;

/**
 * Category panel styled after the Rise client click GUI (as reimplemented in
 * liquidbounce / RiseLB): dark header over a slightly darker body, separated
 * by a 2px accent underline instead of the Meteor solid-accent header.
 * Dragging, collapsing and the expand toggle all stay in WWindow.
 */
public class WBytwWindow extends WWindow implements MeteorWidget {
    public WBytwWindow(WWidget icon, String title) {
        super(icon, title);
    }

    @Override
    protected WHeader header(WWidget icon) {
        return new WBytwHeader(icon);
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        if (expanded || animProgress > 0) {
            BytwGuiTheme t = (BytwGuiTheme) theme();
            renderer.quad(x, y + header.height, width, height - header.height, t.backgroundColor.get(false, true));
        }
    }

    private class WBytwHeader extends WHeader {
        public WBytwHeader(WWidget icon) {
            super(icon);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            BytwGuiTheme t = (BytwGuiTheme) theme();

            // Header surface
            renderer.quad(x, y, width, height, t.backgroundColor.get());
            // 2px accent underline (Rise: border-bottom: 2px solid accent)
            double border = theme.scale(2);
            renderer.quad(x, y + height - border, width, border, t.accentColor.get());
        }
    }
}
