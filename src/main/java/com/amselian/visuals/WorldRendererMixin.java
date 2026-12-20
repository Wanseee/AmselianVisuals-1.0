package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    // Block Outline: прячем стандартную рамку блока, чтобы она не мешала своей. require = 0: если сигнатура другая, останется обычная рамка.
    @Inject(method = "renderTargetBlockOutline(Lnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/util/math/MatrixStack;Z)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void amselian$outline(Camera camera, VertexConsumerProvider.Immediate consumers, MatrixStack matrices, boolean translucent, CallbackInfo ci) {
        if (AmselianConfig.blockOutline) ci.cancel();
    }
}
