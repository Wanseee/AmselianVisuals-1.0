package com.amselian.visuals.mixin;

import com.amselian.visuals.AspectRatio;
import com.amselian.visuals.Zoom;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererFovMixin {
    // Zoom: уменьшаем поле зрения мира (рука остаётся обычного размера).
    @Inject(method = "getFov(Lnet/minecraft/client/render/Camera;FZ)D", at = @At("RETURN"), cancellable = true, require = 0)
    private void amselian$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        AspectRatio.worldPass = changingFov; // следом строится проекция мира (true) или руки (false)
        if (!changingFov) return;
        Zoom.frame();
        double f = Zoom.factor();
        if (f < 0.999) cir.setReturnValue(cir.getReturnValue() * f);
    }
}
