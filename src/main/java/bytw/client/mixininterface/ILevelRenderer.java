/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixininterface;

import com.mojang.blaze3d.pipeline.RenderTarget;

public interface ILevelRenderer {
    void bytw$pushEntityOutlineFramebuffer(RenderTarget framebuffer);

    void bytw$popEntityOutlineFramebuffer();
}
