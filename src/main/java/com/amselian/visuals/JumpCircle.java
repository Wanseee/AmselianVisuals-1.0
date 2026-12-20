package com.amselian.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * Jump Circle: при прыжке под ногами расходится светящийся круг, который гаснет за секунду.
 * Режимы: 0 кольцо, 1 двойное, 2 волна, 3 сегменты (вращающийся пунктир), 4 диск.
 * Цвет из палитры или радуга (jumpColor == -1).
 */
public final class JumpCircle {
    private static final long LIFE = 1000;
    private static final double TAU = Math.PI * 2;

    private static final class Ring {
        final double x, y, z;
        final long start;
        Ring(double x, double y, double z, long start) { this.x = x; this.y = y; this.z = z; this.start = start; }
    }

    private static final List<Ring> rings = new ArrayList<>();
    private static boolean wasGround = true;
    private static float hueShift = 0f;

    private JumpCircle() {}

    /** Вызывается каждый тик: замечает начало прыжка. */
    public static void tick(MinecraftClient mc) {
        if (mc.player == null) { rings.clear(); return; }
        boolean ground = mc.player.isOnGround();
        if (AmselianConfig.jumpCircle && wasGround && !ground && mc.player.getVelocity().y > 0.1
                && !mc.player.isTouchingWater() && !mc.player.hasVehicle() && !mc.player.isClimbing()
                && !mc.player.getAbilities().flying) {
            rings.add(new Ring(mc.player.getX(), mc.player.getY(), mc.player.getZ(), System.currentTimeMillis()));
        }
        wasGround = ground;
        long now = System.currentTimeMillis();
        rings.removeIf(r -> now - r.start > LIFE);
    }

    private static int color(double angle) {
        if (AmselianConfig.jumpColor == -1) {
            return MathHelper.hsvToRgb((float) (((angle / TAU) + hueShift) % 1.0 + 1.0) % 1f, 0.6f, 1f);
        }
        return AmselianConfig.jumpColor & 0xFFFFFF;
    }

    private static void vtx(VertexConsumer b, Matrix4f m, double x, double y, double z, int rgb, int a) {
        b.vertex(m, (float) x, (float) y, (float) z).color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, Math.max(0, Math.min(255, a)));
    }

    /** Кольцо (или диск при r0 = 0) от радиуса r0 до r1; aIn и aOut — прозрачность у внутреннего и внешнего края. */
    private static void annulus(VertexConsumer b, Matrix4f m, Ring r, Vec3d cp, double r0, double r1, int segs,
                                int aIn, int aOut, double rot, int dashLen) {
        double y = r.y + 0.03 - cp.y, cx = r.x - cp.x, cz = r.z - cp.z;
        for (int i = 0; i < segs; i++) {
            if (dashLen > 0 && (i / dashLen) % 2 != 0) continue;
            double a0 = rot + i * TAU / segs, a1 = rot + (i + 1) * TAU / segs;
            int c0 = color(a0), c1 = color(a1);
            double x00 = cx + Math.cos(a0) * r0, z00 = cz + Math.sin(a0) * r0, x01 = cx + Math.cos(a0) * r1, z01 = cz + Math.sin(a0) * r1;
            double x10 = cx + Math.cos(a1) * r0, z10 = cz + Math.sin(a1) * r0, x11 = cx + Math.cos(a1) * r1, z11 = cz + Math.sin(a1) * r1;
            vtx(b, m, x00, y, z00, c0, aIn); vtx(b, m, x10, y, z10, c1, aIn); vtx(b, m, x11, y, z11, c1, aOut); vtx(b, m, x01, y, z01, c0, aOut);
            vtx(b, m, x01, y, z01, c0, aOut); vtx(b, m, x11, y, z11, c1, aOut); vtx(b, m, x10, y, z10, c1, aIn); vtx(b, m, x00, y, z00, c0, aIn);
        }
    }

    private static double ease(double t) { return 1 - (1 - t) * (1 - t); }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.jumpCircle || rings.isEmpty() || mc.world == null || ctx.consumers() == null) return;
        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getPos();
        Matrix4f view = new Matrix4f(ctx.matrixStack().peek().getPositionMatrix());
        VertexConsumer buf = ctx.consumers().getBuffer(RenderLayer.getLightning());
        long now = System.currentTimeMillis();
        hueShift = (now % 3000L) / 3000f;

        for (Ring r : rings) {
            double t = (now - r.start) / (double) LIFE;
            if (t < 0 || t > 1) continue;
            double e = ease(t);
            int a = (int) (210 * (1 - t));
            switch (AmselianConfig.jumpMode) {
                case 1 -> { // двойное кольцо
                    double R = 0.25 + 1.75 * e;
                    annulus(buf, view, r, cp, R - 0.14 * (1 - 0.5 * t), R, 56, (int) (a * 0.3), a, 0, 0);
                    double e2 = ease(Math.max(0, t - 0.15) / 0.85), R2 = 0.2 + 1.4 * e2;
                    annulus(buf, view, r, cp, R2 - 0.09, R2, 56, (int) (a * 0.25), (int) (a * 0.8), 0, 0);
                }
                case 2 -> { // волна: широкая полоса, ярче к внешнему краю
                    double R = 0.3 + 2.2 * e;
                    annulus(buf, view, r, cp, R * 0.35, R, 56, 0, (int) (a * 0.9), 0, 0);
                }
                case 3 -> { // сегменты: вращающийся пунктир
                    double R = 0.35 + 1.6 * e;
                    annulus(buf, view, r, cp, R - 0.16, R, 36, (int) (a * 0.4), a, t * Math.PI, 3);
                }
                case 4 -> // диск: заливка, гаснущая к краю
                    annulus(buf, view, r, cp, 0, 0.2 + 1.8 * e, 56, (int) (a * 0.8), 0, 0, 0);
                default -> { // одно кольцо
                    double R = 0.25 + 1.75 * e;
                    annulus(buf, view, r, cp, R - 0.14 * (1 - 0.5 * t), R, 56, (int) (a * 0.3), a, 0, 0);
                }
            }
        }
    }
}
