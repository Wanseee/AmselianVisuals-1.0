package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

/**
 * Auto Sprint: пока зажата клавиша «вперёд», клавиша бега считается нажатой, как у переключателя бега в настройках.
 * Условия бега (голод, ослепление, использование предмета и т. д.) проверяет сама игра.
 */
public final class AutoSprint {
    private static boolean forced = false;

    private AutoSprint() {}

    public static void tick(MinecraftClient mc) {
        boolean want = AmselianConfig.autoSprint && mc.player != null && mc.currentScreen == null
                && mc.options.forwardKey.isPressed() && !mc.options.sneakKey.isPressed();
        if (want) {
            mc.options.sprintKey.setPressed(true);
            forced = true;
        } else if (forced) {
            KeyBinding.updatePressedStates(); // вернуть реальное состояние клавиш
            forced = false;
        }
    }
}
