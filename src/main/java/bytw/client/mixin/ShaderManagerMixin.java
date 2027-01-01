/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.PipelineCache;
import bytw.client.MixinPlugin;
import bytw.client.renderer.BytwRenderPipelines;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {
    @ModifyExpressionValue(
        method = "loadShader",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;")
    )
    private static String bytw$terrainAlpha(String source, Identifier location) {
        if (!location.equals(Identifier.withDefaultNamespace("shaders/core/terrain.vsh")) || MixinPlugin.isIndigoPresent)
            return source;

        String original = "vec4(unpackUnorm(colorPacked).yzw * brightness, 1.0f)";

        if (!source.contains(original))
            throw new RuntimeException("shaders/core/terrain.vsh - failed to find color unpacking, shader was modified");

        return source.replace(original, "vec4(unpackUnorm(colorPacked).yzw * brightness, unpackUnorm(colorPacked).x)");
    }

    @Inject(method = "apply", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setCurrentPipelineCache(Lcom/mojang/blaze3d/pipeline/PipelineCache;)Lcom/mojang/blaze3d/pipeline/PipelineCache;"))
    private void bytw$reloadPipelines(CallbackInfo ci, @Local(name = "pipelineCache") PipelineCache pipelineCache) {
        BytwRenderPipelines.precompile(pipelineCache);
    }
}
