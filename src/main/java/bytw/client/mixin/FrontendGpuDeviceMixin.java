/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixin;

import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;
import bytw.client.mixininterface.IGpuDevice;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(FrontendGpuDevice.class)
public abstract class FrontendGpuDeviceMixin implements IGpuDevice {
    @Shadow
    @Final
    private GpuDeviceBackend backend;

    @Override
    public void bytw$pushScissor(int x, int y, int width, int height) {
        ((IGpuDevice) backend).bytw$pushScissor(x, y, width, height);
    }

    @Override
    public void bytw$popScissor() {
        ((IGpuDevice) backend).bytw$popScissor();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void bytw$onCreateRenderPass(RenderPassBackend backend) {
        ((IGpuDevice) this.backend).bytw$onCreateRenderPass(backend);
    }
}
