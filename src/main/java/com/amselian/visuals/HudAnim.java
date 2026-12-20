package com.amselian.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Плавные появления и исчезновения элементов HUD: масштаб, лёгкий сдвиг, и плавное смещение соседних элементов. */
public final class HudAnim {
    private static final Map<String, Float> PRESENCE = new HashMap<>();
    private static final float SPEED = 10f;
    private static long lastNanos = 0L;
    private static float dt = 0f;

    /** Последние известные данные: чтобы элемент можно было плавно убрать, даже когда сама цель уже пропала. */
    public static LivingEntity lastTarget;
    public static List<StatusEffectInstance> lastEffects;
    public static List<PlayerEntity> lastMates;

    private HudAnim() {}

    /** Вызывается раз в кадр, чтобы посчитать время между кадрами. */
    public static void frame() {
        long now = System.nanoTime();
        dt = lastNanos == 0L ? 0f : Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
    }

    /** Плавная видимость элемента: от 0 (скрыт) до 1 (показан). */
    public static float p(String key, boolean want) {
        float cur = PRESENCE.getOrDefault(key, 0f);
        float target = want ? 1f : 0f;
        float k = 1f - (float) Math.exp(-SPEED * dt);
        cur += (target - cur) * k;
        if (Math.abs(target - cur) < 0.002f) cur = target;
        PRESENCE.put(key, cur);
        return cur;
    }

    /** Начало анимации элемента: масштаб вокруг центра и сдвиг. Обязательно парный вызов end(). */
    public static void begin(DrawContext c, float t, int x, int y, int w, int h) {
        float e = t * t * (3 - 2 * t);
        float s = 0.92f + 0.08f * e;
        double cx = x + w / 2.0, cy = y + h / 2.0;
        c.getMatrices().push();
        c.getMatrices().translate(cx, cy + (1 - e) * 6.0, 0.0);
        c.getMatrices().scale(s, s, 1f);
        c.getMatrices().translate(-cx, -cy, 0.0);
    }

    public static void end(DrawContext c) {
        c.getMatrices().pop();
    }
}
