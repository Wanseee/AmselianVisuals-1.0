package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import com.amselian.visuals.AspectRatio;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererAspectMixin {
    // Растягиваем только проекцию мира: масштаб по горизонтали делим на k (как смена aspect у perspective-матрицы).
    @Inject(method = "getBasicProjectionMatrix(F)Lorg/joml/Matrix4f;", at = @At("RETURN"), require = 0)
    private void amselian$aspect(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (!AmselianConfig.aspect || !AspectRatio.worldPass) return;
        double k = AspectRatio.k();
        if (Math.abs(k - 1.0) < 1e-4) return;
        Matrix4f m = cir.getReturnValue();
        m.m00((float) (m.m00() / k));
    }
}
