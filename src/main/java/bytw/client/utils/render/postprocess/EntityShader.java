package bytw.client.utils.render.postprocess;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import bytw.client.mixininterface.ILevelRenderer;
import net.minecraft.world.entity.Entity;

import static bytw.client.BytwClient.mc;

public abstract class EntityShader extends PostProcessShader {
    protected EntityShader(RenderPipeline pipeline) {
        super(pipeline);
    }

    public abstract boolean shouldDraw(Entity entity);

    @Override
    protected void preDraw() {
        ((ILevelRenderer) mc.levelRenderer).bytw$pushEntityOutlineFramebuffer(framebuffer);
    }

    @Override
    protected void postDraw() {
        ((ILevelRenderer) mc.levelRenderer).bytw$popEntityOutlineFramebuffer();
    }

    public void submitVertices() {
    }
}
