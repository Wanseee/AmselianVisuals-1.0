package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import com.amselian.visuals.HandGlow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    // require = 0: если сигнатура в версии другая, свечение просто не включится
    @Inject(method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), require = 0)
    private void amselian$glow(LivingEntity entity, ItemStack stack, ModelTransformationMode mode, boolean left,
                               MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (!AmselianConfig.handGlow || HandGlow.busy || stack.isEmpty()) return;
        if (entity != MinecraftClient.getInstance().player) return;
        if (mode != ModelTransformationMode.FIRST_PERSON_LEFT_HAND && mode != ModelTransformationMode.FIRST_PERSON_RIGHT_HAND) return;
        HandGlow.busy = true;
        try {
            HandGlow.render((HeldItemRenderer) (Object) this, entity, stack, mode, left, matrices, consumers);
        } finally {
            HandGlow.busy = false;
        }
    }
}
