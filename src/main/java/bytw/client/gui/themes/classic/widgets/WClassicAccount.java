/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.gui.themes.classic.widgets;

import bytw.client.gui.WidgetScreen;
import bytw.client.gui.themes.classic.ClassicWidget;
import bytw.client.gui.widgets.WAccount;
import bytw.client.systems.accounts.Account;
import bytw.client.utils.render.color.Color;

public class WClassicAccount extends WAccount implements ClassicWidget {
    public WClassicAccount(WidgetScreen screen, Account<?> account) {
        super(screen, account);
    }

    @Override
    protected Color loggedInColor() {
        return theme().loggedInColor.get();
    }

    @Override
    protected Color accountTypeColor() {
        return theme().textSecondaryColor.get();
    }
}
