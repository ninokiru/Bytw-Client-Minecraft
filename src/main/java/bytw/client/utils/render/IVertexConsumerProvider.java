/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.utils.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

public interface IVertexConsumerProvider {
    VertexConsumer getBuffer(RenderType layer);

    void setOffset(int offsetX, int offsetY, int offsetZ);
}
