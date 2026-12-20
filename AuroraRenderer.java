package com.amselian.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Северное сияние (режим «Северное сияние» у модуля Custom Sky).
 * Несколько лент-«занавесов» над игроком: вертикальные лучи, плавные складки, пульсация яркости,
 * яркая нижняя кромка и растворение к верху. Рисуется только ночью, слабее в дождь. Цвет берётся из настроек Custom Sky.
 */
public final class AuroraRenderer {
    private static final int RIBBONS = 4, STRIPS = 140;
    private static final double TAU = Math.PI * 2;

    private AuroraRenderer() {}

    private static int mix(int c, int to, float t) {
        int r = (int) (((c >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int g = (int) (((c >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int b = (int) ((c & 255) * (1 - t) + (to & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static void vtx(VertexConsumer b, Matrix4f m, double x, double y, double z, int rgb, int a) {
        b.vertex(m, (float) x, (float) y, (float) z)
                .color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, Math.max(0, Math.min(255, a)));
    }

    /** Четырёхугольник между двумя соседними столбцами ленты; рисуется с двух сторон. */
    private static void quad(VertexConsumer b, Matrix4f m,
                             double x0, double z0, double ya0, double yb0, int ca, int aa0, int cb, int ab0,
                             double x1, double z1, double ya1, double yb1, int aa1, int ab1) {
        vtx(b, m, x0, ya0, z0, ca, aa0); vtx(b, m, x1, ya1, z1, ca, aa1); vtx(b, m, x1, yb1, z1, cb, ab1); vtx(b, m, x0, yb0, z0, cb, ab0);
        vtx(b, m, x0, yb0, z0, cb, ab0); vtx(b, m, x1, yb1, z1, cb, ab1); vtx(b, m, x1, ya1, z1, ca, aa1); vtx(b, m, x0, ya0, z0, ca, aa0);
    }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.sky || AmselianConfig.skyMode != 3 || mc.world == null || ctx.consumers() == null) return;
        if (AmselianConfig.optimization && AmselianConfig.optMode == 3) return; // в режиме «Максимум» сияние не рисуется
        if (!mc.world.getDimension().hasSkyLight()) return;

        float td = mc.getRenderTickCounter().getTickDelta(false);
        double sun = Math.cos(mc.world.getSkyAngle(td) * TAU);       // 1 — полдень, -1 — полночь
        float night = (float) MathHelper.clamp((-sun + 0.15) / 0.6, 0, 1);
        float vis = night * (1f - mc.world.getRainGradient(td) * 0.85f);
        if (vis <= 0.02f) return;

        Camera cam = mc.gameRenderer.getCamera();
        Matrix4f view = new Matrix4f().rotation(cam.getRotation().conjugate(new Quaternionf()));
        VertexConsumer buf = ctx.consumers().getBuffer(RenderLayer.getLightning());
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        int base = AmselianConfig.skyColor;

        double[] x = new double[STRIPS + 1], z = new double[STRIPS + 1], yb = new double[STRIPS + 1],
                hh = new double[STRIPS + 1];
        int[] a = new int[STRIPS + 1];

        for (int k = 0; k < RIBBONS; k++) {
            double baseR = 110 + k * 16, span = Math.toRadians(150 + k * 25);
            double start = k * 1.7 + t * (0.012 + 0.004 * k);          // медленный дрейф
            double height = 70 + k * 12;
            int tint = mix(base, 0xE57BD8, 0.22f * k / (RIBBONS - 1));   // лёгкий сдвиг оттенка между лентами
            int low = mix(tint, 0xFFFFFF, 0.35f);                        // яркая нижняя кромка

            for (int i = 0; i <= STRIPS; i++) {
                double u = i / (double) STRIPS, th = start + u * span;
                double r = baseR + 14 * Math.sin(3 * th + t * 0.15 + k) + 6 * Math.sin(8 * th - t * 0.1);
                x[i] = Math.cos(th) * r;
                z[i] = Math.sin(th) * r;
                yb[i] = 45 + k * 8 + 10 * Math.sin(2.2 * th + t * 0.2 + k * 2) + 4 * Math.sin(9 * th + t * 0.3);
                hh[i] = height * (0.75 + 0.25 * Math.sin(5 * th + t * 0.13 + k));
                double env = Math.pow(Math.sin(Math.PI * u), 0.6);          // мягкие края ленты
                double ray = 0.55 + 0.45 * Math.sin(th * 55 + k * 3 + 2 * Math.sin(t * 0.3 + th * 4)); // вертикальные лучи
                double pulse = 0.7 + 0.3 * Math.sin(t * 0.22 + k * 1.3);
                double inten = env * (0.35 + 0.65 * Math.max(0, ray)) * pulse;
                a[i] = (int) (Math.min(1, inten) * 150 * vis);
            }
            for (int i = 0; i < STRIPS; i++) {
                int j = i + 1;
                // нижний мягкий край -> яркая кромка
                quad(buf, view, x[i], z[i], yb[i] - 8, yb[i], low, 0, low, a[i],
                        x[j], z[j], yb[j] - 8, yb[j], 0, a[j]);
                // кромка -> середина занавеса
                quad(buf, view, x[i], z[i], yb[i], yb[i] + 0.35 * hh[i], low, a[i], tint, (int) (a[i] * 0.55),
                        x[j], z[j], yb[j], yb[j] + 0.35 * hh[j], a[j], (int) (a[j] * 0.55));
                // середина -> растворение вверху
                quad(buf, view, x[i], z[i], yb[i] + 0.35 * hh[i], yb[i] + hh[i], tint, (int) (a[i] * 0.55), tint, 0,
                        x[j], z[j], yb[j] + 0.35 * hh[j], yb[j] + hh[j], (int) (a[j] * 0.55), 0);
            }
        }
    }
}
