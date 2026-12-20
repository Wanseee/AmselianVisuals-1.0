package com.amselian.visuals;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.util.math.MathHelper;

/**
 * Hand Glow: свечение вокруг предмета в руке (вид от первого лица).
 * Перед самим предметом рисуются его увеличенные силуэты выбранного цвета: слой без записи глубины,
 * поэтому настоящий предмет закрывает силуэт, а снаружи остаётся мягкая светящаяся кромка.
 */
public final class HandGlow {
    /** Защита от рекурсии: свечение рисуется тем же методом, что и предмет. */
    public static boolean busy = false;

    // Несколько увеличенных копий с убывающей прозрачностью: получается мягкий ореол, повторяющий форму предмета.
    private static final float[] SCALES = {1.02f, 1.045f, 1.075f, 1.11f, 1.15f};
    private static final int[] ALPHAS = {190, 140, 95, 55, 25};
    private static final int FULL_LIGHT = 0xF000F0;

    private HandGlow() {}

    private static final class Tint implements VertexConsumer {
        private final VertexConsumer d;
        private final int tr, tg, tb, ta;

        Tint(VertexConsumer d, int tr, int tg, int tb, int ta) { this.d = d; this.tr = tr; this.tg = tg; this.tb = tb; this.ta = ta; }

        @Override public VertexConsumer vertex(float x, float y, float z) { d.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { d.color(tr, tg, tb, ta); return this; }
        @Override public VertexConsumer texture(float u, float v) { d.texture(u, v); return this; }
        @Override public VertexConsumer overlay(int u, int v) { d.overlay(u, v); return this; }
        @Override public VertexConsumer light(int u, int v) { d.light(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { d.normal(x, y, z); return this; }
    }

    public static void render(HeldItemRenderer renderer, LivingEntity entity, ItemStack stack, ModelTransformationMode mode,
                              boolean left, MatrixStack matrices, VertexConsumerProvider consumers) {
        int rgb = AmselianConfig.handGlowMode == 1
                ? MathHelper.hsvToRgb((System.currentTimeMillis() % 4000L) / 4000f, 0.65f, 1f)
                : AmselianConfig.handGlowColor;
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        for (int i = 0; i < SCALES.length; i++) {
            final int alpha = ALPHAS[i];
            // Берём слой, который запросил сам предмет (его текстуру), а не сплошной фон: иначе выходят квадраты.
            VertexConsumerProvider tinted = layer -> new Tint(consumers.getBuffer(layer), r, g, b, alpha);
            matrices.push();
            matrices.scale(SCALES[i], SCALES[i], SCALES[i]);
            renderer.renderItem(entity, stack, mode, left, matrices, tinted, FULL_LIGHT);
            matrices.pop();
        }
    }
}
