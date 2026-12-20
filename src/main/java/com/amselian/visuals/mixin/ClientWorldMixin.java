package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
    // Лавандовый оттенок неба. Если в версии другая сигнатура, мод просто пропустит эту замену (require = 0).
    @Inject(method = "getSkyColor(Lnet/minecraft/util/math/Vec3d;F)I", at = @At("RETURN"), cancellable = true, require = 0)
    private void amselian$sky(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        if (!AmselianConfig.sky) return;
        int c = cir.getReturnValue();
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        float k = Math.min(1f, Math.max(r, Math.max(g, b)) / 200f);
        float t = new float[]{0.3f, 0.5f, 0.8f, 0.35f}[Math.max(0, Math.min(3, AmselianConfig.skyMode))];
        int tc = AmselianConfig.skyColor;
        int nr = (int) (r * (1 - t) + ((tc >> 16) & 255) * k * t);
        int ng = (int) (g * (1 - t) + ((tc >> 8) & 255) * k * t);
        int nb = (int) (b * (1 - t) + (tc & 255) * k * t);
        cir.setReturnValue((nr << 16) | (ng << 8) | nb);
    }
}
