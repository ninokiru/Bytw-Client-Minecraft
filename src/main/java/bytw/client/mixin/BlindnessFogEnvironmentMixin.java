/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import bytw.client.systems.modules.Modules;
import bytw.client.systems.modules.render.NoRender;
import net.minecraft.client.renderer.fog.environment.BlindnessFogEnvironment;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlindnessFogEnvironment.class)
public abstract class BlindnessFogEnvironmentMixin {
    @ModifyExpressionValue(method = "getModifiedDarkness", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getEffect(Lnet/minecraft/core/Holder;)Lnet/minecraft/world/effect/MobEffectInstance;"))
    private MobEffectInstance getModifiedDarkness$noRender(MobEffectInstance original) {
        if (Modules.get().get(NoRender.class).noBlindness()) return null;
        return original;
    }
}
