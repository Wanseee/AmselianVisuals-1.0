package com.amselian.visuals.mixin;

import com.amselian.visuals.ItemPhysics;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    // Запоминаем предмет: следом за этим вызовом игра рисует тот же предмет.
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V",
            at = @At("HEAD"), require = 0)
    private void amselian$entity(ItemEntity entity, ItemEntityRenderState state, float tickDelta, CallbackInfo ci) {
        ItemPhysics.entity = entity;
        ItemPhysics.tickDelta = tickDelta;
    }

    // Ванильное покачивание вверх-вниз заменяем фиксированной высотой над землёй.
    @Redirect(method = RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V"), require = 0)
    private void amselian$translate(MatrixStack m, float x, float y, float z) {
        if (ItemPhysics.useVanilla()) m.translate(x, y, z);
        else ItemPhysics.translate(m);
    }

    // Ванильное вращение вокруг вертикали заменяем лежанием или кувырканием.
    @Redirect(method = RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionf;)V"), require = 0)
    private void amselian$rotate(MatrixStack m, Quaternionf q) {
        if (ItemPhysics.useVanilla()) m.multiply(q);
        else ItemPhysics.rotate(m);
    }
}
