package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    // Сила ночного зрения при Fullbright всегда максимальная (без мерцания перед окончанием эффекта).
    @Inject(method = "getNightVisionStrength(Lnet/minecraft/entity/LivingEntity;F)F", at = @At("HEAD"), cancellable = true, require = 0)
    private static void amselian$nightVision(LivingEntity entity, float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (AmselianConfig.fullbright && entity == MinecraftClient.getInstance().player) cir.setReturnValue(1.0f);
    }
}
