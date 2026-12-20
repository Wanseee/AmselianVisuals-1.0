package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import com.amselian.visuals.AmselianTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    // require = 0: если метод не найден, мод просто не подменит экран (запасной вариант есть в AmselianVisuals)
    @ModifyVariable(method = "setScreen(Lnet/minecraft/client/gui/screen/Screen;)V", at = @At("HEAD"), argsOnly = true, require = 0)
    private Screen amselian$title(Screen screen) {
        if (AmselianConfig.titleScreen && screen != null && screen.getClass() == TitleScreen.class) {
            return new AmselianTitleScreen();
        }
        return screen;
    }
}
