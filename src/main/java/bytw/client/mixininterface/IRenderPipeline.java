/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixininterface;

public interface IRenderPipeline {
    void bytw$setLineSmooth(boolean lineSmooth);

    boolean bytw$getLineSmooth();
}
