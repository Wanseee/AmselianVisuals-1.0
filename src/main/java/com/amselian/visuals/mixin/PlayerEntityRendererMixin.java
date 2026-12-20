package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import com.amselian.visuals.ChinaHat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    // Шляпа рисуется только на твоём игроке (виден в виде от третьего лица).
    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("TAIL"), require = 0)
    private void amselian$hat(LivingEntityRenderState living, MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (!AmselianConfig.chinaHat || !(living instanceof PlayerEntityRenderState state)) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || state.invisible) return;
        Vec3d p = mc.player.getLerpedPos(mc.getRenderTickCounter().getTickDelta(false));
        if (Math.abs(state.x - p.x) > 0.05 || Math.abs(state.y - p.y) > 0.05 || Math.abs(state.z - p.z) > 0.05) return;
        ChinaHat.render(matrices, consumers, state.height);
    }
}
