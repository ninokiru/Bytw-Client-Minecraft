/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.bytw.widgets;

import bytw.client.gui.themes.bytw.BytwGuiTheme;
import bytw.client.gui.themes.classic.widgets.WClassicTopBar;
import bytw.client.utils.render.color.Color;

/**
 * Top bar tabs. The active tab (WTopBar passes it as "pressed") gets a soft
 * accent wash on the surface ladder; hover lifts to the next step. The text
 * stays primary - the wash is the selection indicator.
 */
public class WBytwTopBar extends WClassicTopBar {
    @Override
    protected Color getButtonColor(boolean pressed, boolean hovered) {
        BytwGuiTheme t = (BytwGuiTheme) theme();

        if (pressed) return t.accentColor.get().copy().a(46);
        if (hovered) return t.backgroundColor.get(false, true);
        return t.backgroundColor.get();
    }
}
