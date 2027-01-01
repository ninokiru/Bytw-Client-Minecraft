/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.commands.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import bytw.client.commands.Command;
import bytw.client.renderer.Fonts;
import bytw.client.systems.Systems;
import bytw.client.systems.friends.Friend;
import bytw.client.systems.friends.Friends;
import bytw.client.utils.network.Capes;
import bytw.client.utils.network.BytwExecutor;
import net.minecraft.commands.suggestions.SuggestionContext;

public class ReloadCommand extends Command {
    public ReloadCommand() {
        super("reload", "Reloads many systems.");
    }

    @Override
    public void build(LiteralArgumentBuilder<SuggestionContext> builder) {
        builder.executes(_ -> {
            warning("Reloading systems, this may take a while.");

            Systems.load();
            Capes.init();
            Fonts.refresh();
            BytwExecutor.execute(() -> Friends.get().forEach(Friend::updateInfo));

            return SINGLE_SUCCESS;
        });
    }
}
