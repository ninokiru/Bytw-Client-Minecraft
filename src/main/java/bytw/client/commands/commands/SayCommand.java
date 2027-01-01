/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.commands.commands;

import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import bytw.client.commands.Command;
import bytw.client.mixin.ClientPacketListenerAccessor;
import bytw.client.utils.misc.BytwStarscript;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.LastSeenMessagesTracker;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.SignedMessageBody;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.util.crypto.SigningCryptoUtils;
import org.meteordev.starscript.Script;

import java.time.Instant;
import java.util.Optional;

public class SayCommand extends Command {
    public SayCommand() {
        super("say", "Sends messages in chat.");
    }

    @Override
    public void build(LiteralArgumentBuilder<SuggestionContext> builder) {
        builder.then(argument("message", StringArgument.greedyString()).executes(context -> {
            String msg = context.getArgument("message", String.class);
            Script script = BytwStarscript.compile(msg);

            if (script != null) {
                String message = BytwStarscript.run(script);

                if (message != null) {
                    Instant instant = Instant.now();
                    long l = SigningCryptoUtils.SaltSupplier.getLong();
                    ClientPacketListener handler = mc.getConnection();
                    LastSeenMessagesTracker.Update lastSeenMessages = ((ClientPacketListenerAccessor) handler).bytw$getLastSeenMessages().generateAndApplyUpdate();
                    MessageSignature messageSignatureData = ((ClientPacketListenerAccessor) handler).bytw$getSignedMessageEncoder().pack(new SignedMessageBody(message, instant, l, lastSeenMessages.lastSeen()));
                    handler.send(new ServerboundChatPacket(message, instant, l, Optional.ofNullable(messageSignatureData), lastSeenMessages.update()));
                }
            }

            return SINGLE_SUCCESS;
        }));
    }
}
