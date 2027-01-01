/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.addons;

import bytw.client.BytwClient;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;

import java.util.ArrayList;
import java.util.List;

public class AddonManager {
    public static final List<BytwAddon> ADDONS = new ArrayList<>();

    public static void init() {
        // Bytw pseudo addon
        {
            BytwClient.ADDON = new BytwAddon() {
                @Override
                public void onInitialize() {}

                @Override
                public String getPackage() {
                    return "bytw.client";
                }

                @Override
                public String getWebsite() {
                    return "https://github.com/ninokiru/Bytw-Client-Minecraft";
                }

                @Override
                public GithubRepo getRepo() {
                    return new GithubRepo("ninokiru", "Bytw-Client-Minecraft");
                }

                @Override
                public String getCommit() {
                    String commit = BytwClient.MOD_META.getCustomValue(BytwClient.MOD_ID + ":commit").getAsString();
                    return commit.isEmpty() ? null : commit;
                }
            };

            ModMetadata metadata = FabricLoader.getInstance().getModContainer(BytwClient.MOD_ID).get().getMetadata();

            BytwClient.ADDON.name = metadata.getName();
            BytwClient.ADDON.authors = new String[metadata.getAuthors().size()];
            if (metadata.containsCustomValue(BytwClient.MOD_ID + ":color")) {
                BytwClient.ADDON.color.parse(metadata.getCustomValue(BytwClient.MOD_ID + ":color").getAsString());
            }

            int i = 0;
            for (Person author : metadata.getAuthors()) {
                BytwClient.ADDON.authors[i++] = author.getName();
            }

            ADDONS.add(BytwClient.ADDON);
        }

        // Addons
        for (EntrypointContainer<BytwAddon> entrypoint : FabricLoader.getInstance().getEntrypointContainers("bytw", BytwAddon.class)) {
            ModMetadata metadata = entrypoint.getProvider().getMetadata();
            BytwAddon addon;
            try {
                addon = entrypoint.getEntrypoint();
            } catch (Throwable throwable) {
                throw new RuntimeException("Exception during addon init \"%s\".".formatted(metadata.getName()), throwable);
            }

            addon.name = metadata.getName();

            if (metadata.getAuthors().isEmpty()) throw new RuntimeException("Addon \"%s\" requires at least 1 author to be defined in it's fabric.mod.json. See https://fabricmc.net/wiki/documentation:fabric_mod_json_spec".formatted(addon.name));
            addon.authors = new String[metadata.getAuthors().size()];

            if (metadata.containsCustomValue(BytwClient.MOD_ID + ":color")) {
                addon.color.parse(metadata.getCustomValue(BytwClient.MOD_ID + ":color").getAsString());
            }

            int i = 0;
            for (Person author : metadata.getAuthors()) {
                addon.authors[i++] = author.getName();
            }

            ADDONS.add(addon);
        }
    }
}
