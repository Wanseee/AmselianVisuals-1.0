package com.amselian.visuals;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import org.joml.Quaternionf;

import java.util.Random;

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
    public static boolean useVanilla() {
        if (!AmselianConfig.itemPhysics || entity == null) return true;
        return AmselianConfig.itemPhysicsMode == 1 && !grounded();
    }

    public static void translate(MatrixStack m) {
        m.translate(0f, grounded() ? 0.06f : 0.22f, 0f);
    }

    public static void rotate(MatrixStack m) {
        ItemEntity e = entity;
        Random r = new Random(e.getUuid().getLeastSignificantBits());
        float a = r.nextFloat() * 6.2831855f, b = r.nextFloat() * 6.2831855f, c = r.nextFloat() * 6.2831855f;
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
