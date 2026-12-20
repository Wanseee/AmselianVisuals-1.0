package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

/**
 * Zoom: плавное приближение. Две клавиши (меняются в настройках управления): «Zoom» работает пока зажата,
 * «Zoom (переключатель)» включает и выключает приближение одним нажатием. Колесо мыши во время зума меняет силу приближения.
 * Чувствительность мыши при зуме снижается пропорционально.
 */
public final class Zoom {
    public static boolean active = false;
    private static boolean toggled = false;
    private static boolean dirty = false;
    private static double current = 1.0;
    private static long last = System.nanoTime();

    private Zoom() {}

    public static void tick(MinecraftClient mc, KeyBinding hold, KeyBinding toggle) {
        boolean screen = mc.currentScreen != null;
        while (toggle.wasPressed()) { if (!screen) toggled = !toggled; }
        while (hold.wasPressed()) { /* сбрасываем накопленные нажатия */ }
        if (screen) toggled = false;
        boolean now = AmselianConfig.zoom && mc.player != null && !screen && (hold.isPressed() || toggled);
        if (active && !now && dirty) { AmselianConfig.save(); dirty = false; } // запомнить силу, выбранную колесом
        active = now;
    }

    /** Вызывается раз в кадр из миксина FOV: плавно двигает текущий коэффициент к целевому. */
    public static void frame() {
        long n = System.nanoTime();
        double dt = Math.min(0.25, (n - last) / 1e9);
        last = n;
        double target = active ? AmselianConfig.zoomFactor : 1.0;
        if (AmselianConfig.zoomMode == 1) current = target;
        else current += (target - current) * (1 - Math.exp(-dt * 14));
        if (Math.abs(current - 1.0) < 0.0005 && !active) current = 1.0;
    }

    /** Во сколько раз умножается FOV (1.0 — зума нет). */
    public static double factor() { return current; }

    /** Множитель чувствительности мыши. */
    public static double sens() { return Math.max(0.15, Math.min(1.0, current)); }

    public static void scroll(double vertical) {
        double f = AmselianConfig.zoomFactor * (vertical > 0 ? 0.88 : 1 / 0.88);
        AmselianConfig.zoomFactor = (float) Math.max(0.04, Math.min(0.8, f));
        dirty = true;
    }
}
