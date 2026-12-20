package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Optimization: отбрасывает часть частиц и временно ставит более лёгкие настройки графики.
 * Режимы: 0 «Авто» (доля частиц растёт, пока FPS ниже 55, и падает, когда FPS выше 85), 1 «Мягко», 2 «Сильно», 3 «Максимум».
 * Исходные настройки запоминаются и возвращаются при выключении и при закрытии игры, в файл options.txt ничего лишнего не попадает.
 */
public final class Optimizer {
    private static boolean applied = false;
    private static int appliedMode = -1;
    private static GraphicsMode g0;
    private static CloudRenderMode c0;
    private static Boolean s0;
    private static Double e0;
    private static Integer b0, v0, sm0;
    private static float autoDrop = 0f;
    private static int ticks = 0;

    private Optimizer() {}

    public static void tick(MinecraftClient mc) {
        if (mc.options == null) return;
        if (AmselianConfig.optimization) {
            if (!applied) { save(mc.options); applied = true; appliedMode = -1; }
            if (appliedMode != AmselianConfig.optMode) { applyProfile(mc.options, AmselianConfig.optMode); appliedMode = AmselianConfig.optMode; }
            if (AmselianConfig.optMode == 0 && ++ticks % 20 == 0) {
                int fps = mc.getCurrentFps();
                if (fps < 55) autoDrop = Math.min(0.95f, autoDrop + 0.10f);
                else if (fps > 85) autoDrop = Math.max(0f, autoDrop - 0.05f);
            }
        } else if (applied) {
            restore(mc);
        }
    }

    /** Возвращает исходные настройки (вызывается при выключении и при закрытии игры). */
    public static void restore(MinecraftClient mc) {
        if (!applied || mc.options == null) return;
        GameOptions o = mc.options;
        set(o.getGraphicsMode(), g0);
        set(o.getCloudRenderMode(), c0);
        set(o.getEntityShadows(), s0);
        set(o.getEntityDistanceScaling(), e0);
        set(o.getBiomeBlendRadius(), b0);
        set(o.getViewDistance(), v0);
        set(o.getSimulationDistance(), sm0);
        applied = false;
        appliedMode = -1;
        autoDrop = 0f;
    }

    private static void save(GameOptions o) {
        g0 = o.getGraphicsMode().getValue();
        c0 = o.getCloudRenderMode().getValue();
        s0 = o.getEntityShadows().getValue();
        e0 = o.getEntityDistanceScaling().getValue();
        b0 = o.getBiomeBlendRadius().getValue();
        v0 = o.getViewDistance().getValue();
        sm0 = o.getSimulationDistance().getValue();
    }

    private static void applyProfile(GameOptions o, int mode) {
        set(o.getGraphicsMode(), GraphicsMode.FAST);
        set(o.getEntityShadows(), false);
        set(o.getEntityDistanceScaling(), mode >= 2 ? 0.5 : 0.75);
        set(o.getCloudRenderMode(), mode >= 2 ? CloudRenderMode.OFF : c0);
        set(o.getBiomeBlendRadius(), mode >= 2 ? Integer.valueOf(0) : b0);
        set(o.getViewDistance(), mode == 3 ? Integer.valueOf(Math.min(v0, 8)) : mode == 2 ? Integer.valueOf(Math.min(v0, 10)) : v0);
        set(o.getSimulationDistance(), mode == 3 ? Integer.valueOf(Math.min(sm0, 6)) : sm0);
    }

    private static <T> void set(SimpleOption<T> opt, T value) {
        if (value != null && !value.equals(opt.getValue())) opt.setValue(value);
    }

    /** Нужно ли отбросить частицу. Частицы самого мода (пыль) не трогаем. */
    public static boolean shouldDrop(ParticleEffect effect) {
        if (!AmselianConfig.optimization || effect instanceof DustParticleEffect) return false;
        float rate;
        switch (AmselianConfig.optMode) {
            case 0 -> rate = autoDrop;
            case 1 -> rate = 0.5f;
            case 2 -> rate = 0.8f;
            default -> rate = 0.95f;
        }
        return rate > 0f && ThreadLocalRandom.current().nextFloat() < rate;
    }
}
