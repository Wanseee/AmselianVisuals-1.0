package com.amselian.visuals.mixin;

import com.amselian.visuals.Streamer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.DebugHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugHud.class)
public abstract class DebugHudMixin {
    // Streamer Mode: экран отладки (F3) показывает координаты, поэтому при скрытых координатах он не рисуется.
    @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void amselian$hide(DrawContext context, CallbackInfo ci) {
        if (Streamer.hideCoords()) ci.cancel();
    }
}
