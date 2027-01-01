/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.LastSeenMessagesTracker;
import net.minecraft.network.chat.SignedMessageChain;
import net.minecraft.world.flag.FeatureFlagSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPacketListener.class)
public interface ClientPacketListenerAccessor {
    @Accessor("serverChunkRadius")
    int bytw$getServerChunkRadius();

    @Accessor("signedMessageEncoder")
    SignedMessageChain.Encoder bytw$getSignedMessageEncoder();

    @Accessor("lastSeenMessages")
    LastSeenMessagesTracker bytw$getLastSeenMessages();

    @Accessor("enabledFeatures")
    FeatureFlagSet bytw$getEnabledFeatures();
}
