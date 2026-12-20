package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    // require = 0: если сигнатура в другой версии отличается, мод просто пропустит замену прицела
    @Inject(method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void amselian$crosshair(DrawContext ctx, RenderTickCounter tick, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.crosshair || !mc.options.getPerspective().isFirstPerson()) return;
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int c = mc.targetedEntity != null ? 0xFFFF8AE6 : (0xFF000000 | AmselianConfig.crossColor);
        switch (AmselianConfig.crossMode) {
            case 1 -> ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, c); // точка
            case 2 -> { // полный крест
                ctx.fill(cx - 7, cy - 1, cx + 7, cy + 1, c);
                ctx.fill(cx - 1, cy - 7, cx + 1, cy + 7, c);
            }
            default -> { // крест с зазором
                ctx.fill(cx - 1, cy - 7, cx + 1, cy - 3, c);
                ctx.fill(cx - 1, cy + 3, cx + 1, cy + 7, c);
                ctx.fill(cx - 7, cy - 1, cx - 3, cy + 1, c);
                ctx.fill(cx + 3, cy - 1, cx + 7, cy + 1, c);
                ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
            }
        }
        ci.cancel();
    }
}
