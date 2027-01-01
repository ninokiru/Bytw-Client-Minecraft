/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixininterface;

import net.minecraft.network.chat.Component;

public interface IChatHud {
    void bytw$add(Component message, int id);
}
