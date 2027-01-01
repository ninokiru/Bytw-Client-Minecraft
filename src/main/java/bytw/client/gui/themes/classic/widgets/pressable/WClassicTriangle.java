/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.classic.widgets.pressable;

import bytw.client.gui.renderer.GuiRenderer;
import bytw.client.gui.themes.classic.ClassicWidget;
import bytw.client.gui.widgets.pressable.WTriangle;

public class WClassicTriangle extends WTriangle implements ClassicWidget {
    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        renderer.rotatedQuad(x, y, width, height, rotation, GuiRenderer.TRIANGLE, theme().backgroundColor.get(pressed, mouseOver));
    }
}
