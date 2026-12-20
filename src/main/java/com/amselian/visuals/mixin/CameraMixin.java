package com.amselian.visuals.mixin;

import com.amselian.visuals.Freelook;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    // Камера каждый кадр вызывает setRotation(yaw, pitch). Подменяем углы на углы свободной камеры,
    // пока freelook включён. Подключаемся напрямую к setRotation: это надёжнее, чем цепляться к update().
    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private float amselian$yaw(float yaw) {
        return Freelook.active ? Freelook.yaw : yaw;
    }

    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private float amselian$pitch(float pitch) {
        return Freelook.active ? Freelook.pitch : pitch;
    }
}
