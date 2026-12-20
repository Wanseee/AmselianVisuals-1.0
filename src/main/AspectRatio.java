package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;

/**
 * Aspect Ratio: меняет соотношение сторон картинки мира (растяг в стиле 4:3 и т. д.).
 * Меняется только проекция мира. Проекция руки (предмет, меч, тотем) и интерфейс остаются обычными, поэтому не растягиваются и не двигаются.
 */
public final class AspectRatio {
    public static final String[] NAMES = {"4:3", "5:4", "3:2", "16:10", "1:1", "21:9", "32:9", "Своё"};
    private static final double[] RATIOS = {4 / 3.0, 5 / 4.0, 3 / 2.0, 16 / 10.0, 1.0, 21 / 9.0, 32 / 9.0};

    /** true, если сейчас строится проекция мира (а не руки); выставляет миксин FOV. */
    public static boolean worldPass = true;

    private AspectRatio() {}

    /** Своё соотношение из настроек: «1.5», «3:2» или «16/9». Неверная запись даёт 1.5, значение ограничено от 0.3 до 6. */
    public static double custom() {
        String s = AmselianConfig.aspectCustom == null ? "" : AmselianConfig.aspectCustom.trim().replace(',', '.');
        try {
            int c = Math.max(s.indexOf(':'), s.indexOf('/'));
            double v = c > 0 ? Double.parseDouble(s.substring(0, c)) / Double.parseDouble(s.substring(c + 1)) : Double.parseDouble(s);
            if (Double.isNaN(v) || Double.isInfinite(v)) return 1.5;
            return Math.max(0.3, Math.min(6.0, v));
        } catch (Exception e) {
            return 1.5;
        }
    }

    /** Во сколько раз эффективное соотношение сторон отличается от реального (1.0 — без изменений). */
    public static double k() {
        if (!AmselianConfig.aspect) return 1.0;
        Window w = MinecraftClient.getInstance().getWindow();
        if (w == null || w.getFramebufferHeight() == 0) return 1.0;
        double actual = (double) w.getFramebufferWidth() / w.getFramebufferHeight();
        int i = Math.max(0, Math.min(NAMES.length - 1, AmselianConfig.aspectMode));
        double target = i >= RATIOS.length ? custom() : RATIOS[i];
        return target / actual;
    }
}
