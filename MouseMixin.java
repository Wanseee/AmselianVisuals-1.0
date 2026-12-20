package com.amselian.visuals.mixin;

import com.amselian.visuals.Keystrokes;
import com.amselian.visuals.Zoom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseMixin {
    // Во время зума колесо мыши меняет силу приближения, а не слот в панели предметов.
    @Inject(method = "onMouseScroll(JDD)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void amselian$scroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (Zoom.active && vertical != 0) {
            Zoom.scroll(vertical);
            ci.cancel();
        }
    }

    // Keystrokes: считаем клики для CPS (action 1 — кнопка нажата).
    @Inject(method = "onMouseButton(JIII)V", at = @At("HEAD"), require = 0)
    private void amselian$click(long window, int button, int action, int mods, CallbackInfo ci) {
        if (action == 1 && MinecraftClient.getInstance().currentScreen == null) Keystrokes.click(button);
    }
}
