/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw.widgets;

import meteordevelopment.meteorclient.gui.themes.bytw.BytwGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.WMeteorTopBar;
import meteordevelopment.meteorclient.utils.render.color.Color;

/**
 * Top bar tabs: active tab gets the teal accent and a thin underline that reads
 * as a selection indicator rather than decoration.
 */
public class WBytwTopBar extends WMeteorTopBar {
    @Override
    protected Color getActiveNameColor() {
        return theme().accentColor.get();
    }

    @Override
    protected Color getAccentColor() {
        return BytwGuiTheme.ACCENT;
    }
}
