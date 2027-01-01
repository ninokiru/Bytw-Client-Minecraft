/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.bytw.widgets;

import meteordevelopment.meteorclient.gui.themes.bytw.BytwGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.WMeteorTopBar;
import meteordevelopment.meteorclient.utils.render.color.Color;

/**
 * Top bar tabs. The active tab (WTopBar passes it as "pressed") gets a soft
 * accent wash on the surface ladder; hover lifts to the next step. The text
 * stays primary - the wash is the selection indicator.
 */
public class WBytwTopBar extends WMeteorTopBar {
    @Override
    protected Color getButtonColor(boolean pressed, boolean hovered) {
        BytwGuiTheme t = (BytwGuiTheme) theme();

        if (pressed) return t.accentColor.get().copy().a(46);
        if (hovered) return t.backgroundColor.get(false, true);
        return t.backgroundColor.get();
    }
}
