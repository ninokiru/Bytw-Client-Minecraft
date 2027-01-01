/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixin;

import com.mojang.authlib.GameProfile;
import bytw.client.mixininterface.IGuiMessageVisible;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiMessage.Line.class)
public abstract class GuiMessageVisibleMixin implements IGuiMessageVisible {
    @Shadow
    @Final
    private FormattedCharSequence content;
    @Unique
    private int id;
    @Unique
    private GameProfile sender;
    @Unique
    private boolean startOfEntry;

    @Override
    public String bytw$getText() {
        StringBuilder sb = new StringBuilder();

        content.accept((_, _, codePoint) -> {
            sb.appendCodePoint(codePoint);
            return true;
        });

        return sb.toString();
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

    @Override
    public boolean bytw$isStartOfEntry() {
        return startOfEntry;
    }

    @Override
    public void bytw$setStartOfEntry(boolean start) {
        startOfEntry = start;
    }
}
