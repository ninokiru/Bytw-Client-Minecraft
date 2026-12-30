/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.addons;

import meteordevelopment.meteorclient.utils.render.color.Color;
import org.jspecify.annotations.Nullable;

public abstract class MeteorAddon {
    /** This field is automatically assigned from fabric.mod.json file. */
    @SuppressWarnings("NullAway") // Assigned by AddonManager after construction
    public String name;

    /** This field is automatically assigned from fabric.mod.json file. */
    @SuppressWarnings("NullAway") // Assigned by AddonManager after construction
    public String[] authors;

    /** This field is automatically assigned from the meteor-client:color property in fabric.mod.json file. */
    public final Color color = new Color(255, 255, 255);

    public abstract void onInitialize();

    public void onRegisterCategories() {}

    public abstract String getPackage();

    public @Nullable String getWebsite() {
        return null;
    }

    public @Nullable GithubRepo getRepo() {
        return null;
    }

    public @Nullable String getCommit() {
        return null;
    }
}
