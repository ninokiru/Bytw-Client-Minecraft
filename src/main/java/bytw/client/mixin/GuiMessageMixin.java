/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixin;

import com.mojang.authlib.GameProfile;
import bytw.client.mixininterface.IGuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiMessage.class)
public abstract class GuiMessageMixin implements IGuiMessage {
    @Shadow
    @Final
    private Component content;
    @Unique
    private int id;
    @Unique
    private GameProfile sender;

    @Override
    public String bytw$getText() {
        return content.getString();
    }

    @Override
    public int bytw$getId() {
        return id;
    }

    @Override
    public void bytw$setId(int id) {
        this.id = id;
    }

    @Override
    public GameProfile bytw$getSender() {
        return sender;
    }

    @Override
    public void bytw$setSender(GameProfile profile) {
        sender = profile;
    }
}
