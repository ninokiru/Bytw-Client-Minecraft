/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixininterface;

public interface IGuiMessageVisible extends IGuiMessage {
    boolean bytw$isStartOfEntry();

    void bytw$setStartOfEntry(boolean start);
}
