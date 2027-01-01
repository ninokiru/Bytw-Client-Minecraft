/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.classic.widgets;

import bytw.client.gui.renderer.GuiRenderer;
import bytw.client.gui.themes.classic.ClassicWidget;
import bytw.client.gui.widgets.containers.WView;

public class WClassicView extends WView implements ClassicWidget {
    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        if (canScroll && hasScrollBar) {
            renderer.quad(handleX(), handleY(), handleWidth(), handleHeight(), theme().scrollbarColor.get(focused, handleMouseOver));
        }
    }
}
