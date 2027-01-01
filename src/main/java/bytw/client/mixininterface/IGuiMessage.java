/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixininterface;

import com.mojang.authlib.GameProfile;

public interface IGuiMessage {
    String bytw$getText();

    int bytw$getId();

    void bytw$setId(int id);

    GameProfile bytw$getSender();

    void bytw$setSender(GameProfile profile);
}
