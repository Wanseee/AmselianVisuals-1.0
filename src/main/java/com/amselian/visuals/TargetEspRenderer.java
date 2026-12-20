package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Target ESP: когда прицел наведён на игрока, животное или моба, на нём появляется вращающийся маркер
 * из четырёх скруглённых уголков со свечением (повёрнутый на 45° он выглядит как ромб).
 * Показывается только для цели под прицелом, то есть сквозь стены ничего не видно.
 */
public final class TargetEspRenderer {
    private static final double TAU = Math.PI * 2;
    private static int lastId = -1;
    private static long since = 0;

    private TargetEspRenderer() {}

    private static int mix(int c, int to, float t) {
        int r = (int) (((c >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int g = (int) (((c >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int b = (int) ((c & 255) * (1 - t) + (to & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.targetEsp || mc.player == null || mc.world == null || mc.options.hudHidden) return;
        if (!(mc.targetedEntity instanceof LivingEntity e) || !e.isAlive() || e.isInvisible() || e == mc.player) {
            lastId = -1;
            return;
        }
        long now = System.currentTimeMillis();
        if (e.getId() != lastId) { lastId = e.getId(); since = now; }
        float fade = Math.min(1f, (now - since) / 180f);

        float td = tick.getTickDelta(true);
        Vec3d p = e.getLerpedPos(td).add(0, e.getHeight() * 0.6, 0);

        // проекция центра цели на экран
        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getPos();
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cpt = Math.cos(pitch), spt = Math.sin(pitch);
        double fx = -sy * cpt, fy = -spt, fz = cy * cpt;
        double rx = -cy, ry = 0, rz = -sy;
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        double fov = Math.toRadians(mc.options.getFov().getValue() * Zoom.factor());
        double tanY = Math.tan(fov / 2), tanX = tanY * w / (double) h * AspectRatio.k();
        double dx = p.x - cp.x, dy = p.y - cp.y, dz = p.z - cp.z;
        double z = dx * fx + dy * fy + dz * fz;
        if (z <= 0.1) return;
        double nx = (dx * rx + dy * ry + dz * rz) / (z * tanX), ny = (dx * ux + dy * uy + dz * uz) / (z * tanY);
        if (Math.abs(nx) > 1.2 || Math.abs(ny) > 1.2) return;
        double sx0 = w / 2.0 + nx * w / 2.0, sy0 = h / 2.0 - ny * h / 2.0;

        // размер зависит от ширины цели и расстояния, лёгкая «пульсация»
        double pxPerUnit = (h / 2.0) / (z * tanY);
        double half = MathHelper.clamp(Math.max(0.3, e.getWidth() * 0.6) * pxPerUnit, 7, 80);
        half *= 1 + 0.06 * Math.sin(now / 160.0);
        double ang = (now % 2400L) / 2400.0 * TAU;                         // полный оборот за 2,4 с
        int rgb = AmselianConfig.targetEspMode == 1
                ? MathHelper.hsvToRgb((now % 3000L) / 3000f, 0.6f, 1f)
                : AmselianConfig.targetEspColor;
        brackets(ctx, sx0, sy0, half, ang, rgb, fade);
    }

    private static void brackets(DrawContext c, double cx, double cy, double s, double ang, int rgb, float fade) {
        double len = s * 0.55, rad = s * 0.28;
        int core = mix(rgb, 0xFFFFFF, 0.55f);
        int[] thick = {7, 4, 2};                // широкое свечение, среднее свечение, ядро
        int[] alpha = {0x28, 0x66, 0xFF};
        double ca = Math.cos(ang), sa = Math.sin(ang);
        for (int pass = 0; pass < 3; pass++) {
            int col = ((int) (alpha[pass] * fade) << 24) | (pass == 2 ? core : rgb);
            for (int q = 0; q < 4; q++) {
                int sgx = (q & 1) == 0 ? 1 : -1, sgy = (q & 2) == 0 ? 1 : -1;
                double[][] pts = new double[7][];
                pts[0] = new double[]{sgx * (s - len), sgy * s};
                for (int k = 0; k <= 4; k++) {
                    double a = (Math.PI / 2) * (1 - k / 4.0);
                    pts[1 + k] = new double[]{sgx * (s - rad) + sgx * rad * Math.cos(a), sgy * (s - rad) + sgy * rad * Math.sin(a)};
                }
                pts[6] = new double[]{sgx * s, sgy * (s - len)};
                double px = 0, py = 0;
                for (int i = 0; i < pts.length; i++) {
                    double x = cx + pts[i][0] * ca - pts[i][1] * sa, y = cy + pts[i][0] * sa + pts[i][1] * ca;
                    if (i > 0) seg(c, px, py, x, y, thick[pass], col);
                    px = x; py = y;
                }
            }
        }
    }

    private static void seg(DrawContext c, double x0, double y0, double x1, double y1, int t, int col) {
        int n = (int) Math.ceil(Math.hypot(x1 - x0, y1 - y0));
        for (int i = 0; i <= n; i++) {
            double f = n == 0 ? 0 : i / (double) n;
            int x = (int) Math.round(x0 + (x1 - x0) * f - t / 2.0), y = (int) Math.round(y0 + (y1 - y0) * f - t / 2.0);
            c.fill(x, y, x + t, y + t, col);
        }
    }
}
