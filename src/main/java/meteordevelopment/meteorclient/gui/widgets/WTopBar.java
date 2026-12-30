/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.widgets;

import org.jspecify.annotations.Nullable;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.sdl.SDLMouse;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public abstract class WTopBar extends WHorizontalList {
    protected abstract Color getButtonColor(boolean pressed, boolean hovered);

    protected abstract Color getNameColor();

    // Active tab styling hooks
    protected Color getActiveButtonColor(boolean hovered) {
        return getButtonColor(false, hovered);
    }

    protected Color getActiveNameColor() {
        return getNameColor();
    }

    // Accent underline under the active tab, or null for none
    protected @Nullable Color getAccentColor() {
        return null;
    }

    public WTopBar() {
        spacing = 0;
    }

    @Override
    public void init() {
        for (Tab tab : Tabs.get()) {
            add(new WTopBarButton(tab)).expandCellX();
        }
    }

    protected class WTopBarButton extends WPressable {
        private final Tab tab;

        public WTopBarButton(Tab tab) {
            this.tab = tab;
        }

        @Override
        protected void onCalculateSize() {
            double pad = pad();

            width = pad + theme.textWidth(tab.name) + pad;
            height = pad + theme.textHeight() + pad;
        }

        @Override
        @SuppressWarnings("ReferenceEquality") // Registry singletons: identity comparison is intentional
        protected void onPressed(int button) {
            Screen screen = mc.gui.screen();

            if (!(screen instanceof TabScreen tabScreen) || tabScreen.tab != tab) {
                var window = mc.getWindow();
                double scaleX = window.getScreenWidth() / (double) window.getGuiScaledWidth();
                double scaleY = window.getScreenHeight() / (double) window.getGuiScaledHeight();
                double mouseX = mc.mouseHandler.getScaledXPos(window) * scaleX;
                double mouseY = mc.mouseHandler.getScaledYPos(window) * scaleY;

                tab.openScreen(theme);
                SDLMouse.SDL_WarpMouseInWindow(window.handle(), (float) mouseX, (float) mouseY);
            }
        }

        @Override
        @SuppressWarnings("ReferenceEquality") // Registry singletons: identity comparison is intentional
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            double pad = pad();
            boolean active = mc.gui.screen() instanceof TabScreen tabScreen && tabScreen.tab == tab;

            Color color = active ? getActiveButtonColor(mouseOver) : getButtonColor(pressed, mouseOver);
            renderer.quad(x, y, width, height, color);

            if (active) {
                Color accent = getAccentColor();
                if (accent != null) {
                    double s = theme.scale(2);
                    renderer.quad(x, y + height - s, width, s, accent);
                }
            }

            renderer.text(tab.name, x + width / 2 - theme.textWidth(tab.name) / 2, y + pad, active ? getActiveNameColor() : getNameColor(), false);
        }
    }
}
