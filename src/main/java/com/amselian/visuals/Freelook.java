package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

/** Свободная камера: в виде от третьего лица (F5) камера вращается вокруг игрока, а сам игрок продолжает смотреть и идти как раньше. */
public final class Freelook {
    public static boolean active = false;
    public static float yaw, pitch;
    private static boolean toggled = false;

    private Freelook() {}

    public static void tick(MinecraftClient mc, KeyBinding key) {
        boolean third = mc.options != null && !mc.options.getPerspective().isFirstPerson();
        boolean want;
        if (AmselianConfig.freelookMode == 1) { // переключатель
            while (key.wasPressed()) toggled = !toggled;
            if (!third) toggled = false;
            want = toggled;
        } else { // удержание
            while (key.wasPressed()) { /* сбрасываем накопленные нажатия */ }
            want = key.isPressed();
        }
        boolean now = AmselianConfig.freelook && want && third && mc.player != null && mc.currentScreen == null;
        if (now && !active) { yaw = mc.player.getYaw(); pitch = mc.player.getPitch(); }
        active = now;
    }
}
