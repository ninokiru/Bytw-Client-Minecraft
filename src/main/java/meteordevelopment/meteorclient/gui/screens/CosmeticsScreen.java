/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens;

import com.mojang.blaze3d.Blaze3D;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;

import java.net.URI;

public class CosmeticsScreen extends WindowScreen {
    public CosmeticsScreen(GuiTheme theme) {
        super(theme, "Cosmetics");
    }

    @Override
    public void initWidgets() {
        WTable root = add(theme.table()).expandX().minWidth(400).widget();

        root.add(theme.label("Personalise how you show up in game.", true)).top();
        root.row();
        root.add(theme.horizontalSeparator()).expandX();
        root.row();

        // Capes
        root.add(theme.label("Capes", true)).top();
        root.row();
        root.add(theme.label("Meteor capes are shown in game for donors.")).top().pad(4);
        root.row();
        root.add(theme.label("Support the project on the website to get one.")).top().pad(4);
        root.row();

        WHorizontalList capeButtons = root.add(theme.horizontalList()).expandX().pad(4).widget();

        WButton donate = capeButtons.add(theme.button("Get a cape")).widget();
        donate.action = () -> Blaze3D.openUri(URI.create("https://meteorclient.com/donate"));

        WButton link = capeButtons.add(theme.button("Link accounts")).widget();
        link.action = () -> Blaze3D.openUri(URI.create("https://meteorclient.com/account"));

        root.row();
        root.add(theme.horizontalSeparator()).expandX();
        root.row();

        // Coming soon
        root.add(theme.label("Coming soon", true)).top();
        root.row();

        comingSoon(root, "Hats", "Wear a hat on top of your head.");
        comingSoon(root, "Emotes", "Express yourself with animations.");

        root.row();

        root.add(theme.label("Cosmetics are cosmetic only - they never touch gameplay.")).pad(4).top();
        root.row();
    }

    private void comingSoon(WTable root, String title, String description) {
        WHorizontalList l = root.add(theme.horizontalList()).expandX().pad(2).widget();
        l.add(theme.label(title)).widget().tooltip = description;
        l.add(theme.label("(soon)")).widget().tooltip = description;
        root.row();
    }
}
