/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets.pressable;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCard;
import meteordevelopment.meteorclient.utils.render.color.Color;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;

public class WMeteorCard extends WCard implements MeteorWidget {
    private static final Color STATUS_ON = new Color(80, 220, 100);
    private static final Color STATUS_OFF = new Color(120, 120, 120);
    private static final Color ICON_TILE = new Color(0, 0, 0, 60);

    public WMeteorCard(String title, String description) {
        super(title, description);
    }

    @Override
    public double pad() {
        return theme.scale(6);
    }

    @Override
    protected void onPressed(int button) {
        if (button == MOUSE_BUTTON_RIGHT && rightClickAction != null) rightClickAction.run();
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        MeteorGuiTheme theme = theme();
        double pad = pad();
        double accentWidth = accentBar ? theme.scale(2) : 0;

        renderBackground(renderer, this, pressed, mouseOver);

        double tx = x + accentWidth + pad;

        // Icon on a subtle dark tile
        if (icon != null && !icon.isEmpty()) {
            double tile = theme.scale(36);
            renderer.quad(tx, y + height / 2 - tile / 2, tile, tile, ICON_TILE);

            final double iconX = tx + theme.scale(2);
            final double widgetY = y, widgetHeight = height;
            renderer.post(() -> renderer.item(icon, (int) iconX, (int) (widgetY + widgetHeight / 2 - theme.scale(16)), (float) theme.scale(2), true));
        } else if (texture != null) {
            double ts = theme.textHeight(true) * 1.5;
            renderer.quad(tx, y + height / 2 - ts / 2, ts, ts, texture, theme.textColor.get());
        }

        tx += iconSpace;

        // Title
        double textY = y + pad;
        renderer.text(title, tx, textY, theme.titleTextColor.get(), true);
        textY += theme.textHeight(true);

        // Description
        if (description != null) {
            textY += theme.scale(2);
            renderer.text(description, tx, textY, theme.textSecondaryColor.get(), false);
            textY += theme.textHeight();
        }

        // Status indicator
        if (checked != null) {
            double s = theme.scale(6);
            double sx = x + width - pad - s;
            double sy = y + height / 2 - s / 2;

            renderer.quad(sx, sy, s, s, GuiRenderer.CIRCLE, checked.getAsBoolean() ? STATUS_ON : STATUS_OFF);
        }
    }
}
