/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.widgets.pressable;

import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * A modern card widget with an icon, a title, a short description and an optional status indicator.
 * Clicking the card activates {@link #action}, right clicking runs {@link #rightClickAction}.
 */
public abstract class WCard extends WPressable {
    public @Nullable ItemStack icon;
    public @Nullable GuiTexture texture;
    public String title, description;
    public @Nullable BooleanSupplier checked;
    public @Nullable Runnable rightClickAction;
    public boolean accentBar = true;

    protected double iconSpace;

    public WCard(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public WCard icon(ItemStack icon) {
        this.icon = icon;
        return this;
    }

    public WCard texture(GuiTexture texture) {
        this.texture = texture;
        return this;
    }

    public WCard checked(BooleanSupplier checked) {
        this.checked = checked;
        return this;
    }

    public WCard rightClickAction(Runnable action) {
        this.rightClickAction = action;
        return this;
    }

    public WCard accentBar(boolean accentBar) {
        this.accentBar = accentBar;
        return this;
    }

    @Override
    protected void onCalculateSize() {
        double pad = pad();
        double accentWidth = accentBar ? theme.scale(3) : 0;

        iconSpace = icon != null ? theme.scale(36) + pad : 0;

        double textWidth = theme.textWidth(title, title.length(), true);
        if (description != null) textWidth = Math.max(textWidth, theme.textWidth(description, description.length(), false));
        if (checked != null) textWidth += theme.scale(16);

        width = accentWidth + pad + iconSpace + textWidth + pad;
        height = pad + theme.textHeight(true) + (description != null ? theme.scale(2) + theme.textHeight() : 0) + pad;
    }
}
