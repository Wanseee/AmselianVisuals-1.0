package com.amselian.visuals;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/** Китайская шляпа: конус над головой. Цвет задаётся в меню, либо «Радуга» (цвета плавно бегут по кругу). */
public final class ChinaHat {
    private ChinaHat() {}

    private static int mix(int c, int to, float t) {
        int r = (int) (((c >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int g = (int) (((c >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int b = (int) ((c & 255) * (1 - t) + (to & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static void v(VertexConsumer b, Matrix4f m, float x, float y, float z, int rgb, int a) {
        b.vertex(m, x, y, z).color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, a);
    }

    /** Рисует шляпу в системе координат сущности (начало координат — у ног), height — рост игрока. */
    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, float height) {
        VertexConsumer buf = consumers.getBuffer(RenderLayer.getLightning());
        Matrix4f m = matrices.peek().getPositionMatrix();
        float y0 = height + 0.02f, y1 = y0 + 0.32f, radius = 0.52f;
        int n = 36;
        float t = (System.currentTimeMillis() % 6000L) / 6000f;
        boolean rainbow = AmselianConfig.chinaMode == 1;
        int base = AmselianConfig.chinaColor;
        int apex = rainbow ? MathHelper.hsvToRgb(t, 0.35f, 1f) : mix(base, 0xFFFFFF, 0.35f);
        for (int i = 0; i < n; i++) {
            double a0 = i * 2 * Math.PI / n, a1 = (i + 1) * 2 * Math.PI / n;
            float x0 = (float) Math.cos(a0) * radius, z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius, z1 = (float) Math.sin(a1) * radius;
            int c0 = rainbow ? MathHelper.hsvToRgb(((float) i / n + t) % 1f, 0.75f, 1f) : base;
            int c1 = rainbow ? MathHelper.hsvToRgb(((float) (i + 1) / n + t) % 1f, 0.75f, 1f) : base;
            // обе стороны, чтобы шляпа была видна и снизу
            v(buf, m, x0, y0, z0, c0, 200); v(buf, m, x1, y0, z1, c1, 200); v(buf, m, 0, y1, 0, apex, 230); v(buf, m, 0, y1, 0, apex, 230);
            v(buf, m, x1, y0, z1, c1, 200); v(buf, m, x0, y0, z0, c0, 200); v(buf, m, 0, y1, 0, apex, 230); v(buf, m, 0, y1, 0, apex, 230);
        }
    }
}
