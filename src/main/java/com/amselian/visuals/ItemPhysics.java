package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import org.joml.Quaternionf;

/**
 * Item Physics: выброшенные предметы лежат плашмя на земле под случайным углом, а в полёте кувыркаются
 * (вращение зависит от пройденного пути, поэтому замедляется вместе с предметом). В воде предмет плавно покачивается.
 * Режим «Только лёжа»: в воздухе остаётся обычная анимация, плашмя предмет лежит только на земле.
 */
public final class ItemPhysics {
    /** Предмет, который рисуется прямо сейчас (его запоминает миксин перед отрисовкой). */
    public static ItemEntity entity;
    public static float tickDelta;

    private ItemPhysics() {}

    private static boolean grounded() {
        return entity.isOnGround() && !entity.isTouchingWater();
    }

    /** true — выполнить обычную (ванильную) анимацию. */
    /** Дальше этого расстояния (в блоках) предметы рисуются ванильно: там физика всё равно не видна, а нагрузка большая. */
    private static final double MAX_DIST_SQ = 24.0 * 24.0;

    public static boolean useVanilla() {
        if (!AmselianConfig.itemPhysics || entity == null) return true;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || entity.squaredDistanceTo(mc.player) > MAX_DIST_SQ) return true;
        return AmselianConfig.itemPhysicsMode == 1 && !grounded();
    }

    /** Детерминированное псевдослучайное число в [0, 1) из UUID и номера — без создания объектов Random на каждый кадр. */
    private static float rnd(long seed, int k) {
        long x = seed + k * 0x9E3779B97F4A7C15L;
        x = (x ^ (x >>> 30)) * 0xBF58476D1CE4E5B9L;
        x = (x ^ (x >>> 27)) * 0x94D049BB133111EBL;
        x ^= x >>> 31;
        return (x >>> 40) * (1f / (1L << 24));
    }

    public static void translate(MatrixStack m) {
        m.translate(0f, grounded() ? 0.06f : 0.22f, 0f);
    }

    public static void rotate(MatrixStack m) {
        ItemEntity e = entity;
        long seed = e.getUuid().getLeastSignificantBits();
        float a = rnd(seed, 1) * 6.2831855f, b = rnd(seed, 2) * 6.2831855f, c = rnd(seed, 3) * 6.2831855f;
        Quaternionf q = new Quaternionf();
        if (grounded()) {
            q.rotateY(a).rotateX(-1.5707964f); // плашмя, случайный поворот
        } else if (e.isTouchingWater()) {
            float t = (e.age + tickDelta) * 0.06f;
            q.rotateY(a).rotateX(-1.5707964f + (float) Math.sin(t + b) * 0.35f).rotateZ((float) Math.sin(t * 0.8f + c) * 0.35f);
        } else {
            q.rotateY((float) (e.getZ() * 1.2 + a)).rotateX((float) (e.getX() * 2.6 + b)).rotateZ((float) (e.getY() * 1.9 + c));
        }
        m.multiply(q);
    }
}
