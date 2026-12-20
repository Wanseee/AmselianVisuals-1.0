package com.amselian.visuals.mixin;

import com.amselian.visuals.Freelook;
import com.amselian.visuals.Zoom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
    // Пока включён freelook, мышь вращает камеру, а не игрока.
    @Inject(method = "changeLookDirection(DD)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void amselian$look(double dx, double dy, CallbackInfo ci) {
        if (Freelook.active && (Object) this == MinecraftClient.getInstance().player) {
            Freelook.yaw += (float) dx * 0.15f;
            Freelook.pitch = MathHelper.clamp(Freelook.pitch + (float) dy * 0.15f, -90f, 90f);
            ci.cancel();
        }
    }

    // Zoom: чем сильнее приближение, тем ниже чувствительность мыши.
    @ModifyVariable(method = "changeLookDirection(DD)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private double amselian$sensX(double v) {
        return (Object) this == MinecraftClient.getInstance().player ? v * Zoom.sens() : v;
    }

    @ModifyVariable(method = "changeLookDirection(DD)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private double amselian$sensY(double v) {
        return (Object) this == MinecraftClient.getInstance().player ? v * Zoom.sens() : v;
    }
}
