/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.classic.widgets.pressable;

import bytw.client.gui.themes.classic.ClassicWidget;
import bytw.client.gui.widgets.pressable.WFavorite;
import bytw.client.utils.render.color.Color;

public class WClassicFavorite extends WFavorite implements ClassicWidget {
    public WClassicFavorite(boolean checked) {
        super(checked);
    }

    @Override
    protected Color getColor() {
        return theme().favoriteColor.get();
    }
}
