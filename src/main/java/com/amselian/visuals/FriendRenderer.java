package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Рисует кристаллик над головой друзей. Показывается только когда друга видно (без «просвечивания» сквозь стены). */
public final class FriendRenderer {
    private FriendRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.friends || FriendStore.names.isEmpty() || mc.player == null || mc.world == null || mc.options.hudHidden) return;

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
        float td = tick.getTickDelta(true);
        double bob = Math.sin(System.currentTimeMillis() / 400.0) * 0.06;

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !p.isAlive() || p.isInvisible()) continue;
            if (!FriendStore.isFriend(p.getName().getString())) continue;
            if (!mc.player.canSee(p)) continue;
            Vec3d pos = p.getLerpedPos(td);
            double dx = pos.x - cp.x, dy = pos.y + p.getHeight() + 0.55 + bob - cp.y, dz = pos.z - cp.z;
            double cz = dx * fx + dy * fy + dz * fz;
            if (cz <= 0.1) continue;
            double nx = (dx * rx + dy * ry + dz * rz) / (cz * tanX);
            double ny = (dx * ux + dy * uy + dz * uz) / (cz * tanY);
            if (Math.abs(nx) > 1.05 || Math.abs(ny) > 1.05) continue;
            int sx = (int) (w / 2.0 + nx * w / 2.0), sv = (int) (h / 2.0 - ny * h / 2.0);
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            int r = (int) Math.round(Math.max(4, Math.min(10, 70 / Math.max(dist, 1))));
            draw(ctx, sx, sv, r, AmselianConfig.friendColor, AmselianConfig.friendMode);
        }
    }

    private static int mix(int c, int to, float t) {
        int r = (int) (((c >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int g = (int) (((c >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int b = (int) ((c & 255) * (1 - t) + (to & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static void diamond(DrawContext c, int cx, int cy, int r, int argb) {
        for (int i = -r; i <= r; i++) {
            int half = r - Math.abs(i);
            c.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, argb);
        }
    }

    /** mode: 0 — кристалл с гранями, 1 — ромб, 2 — звезда. */
    private static void draw(DrawContext c, int cx, int cy, int r, int rgb, int mode) {
        int base = 0xFF000000 | rgb, light = 0xFF000000 | mix(rgb, 0xFFFFFF, 0.55f), dark = 0xFF000000 | mix(rgb, 0x000000, 0.35f);
        diamond(c, cx, cy, r + 3, 0x30000000 | rgb); // мягкое свечение
        switch (mode) {
            case 1 -> diamond(c, cx, cy, r, base);
            case 2 -> {
                for (int i = -r; i <= r; i++) {
                    int half = Math.max(0, (r - Math.abs(i)) / 3);
                    c.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, base);
                    c.fill(cx + i, cy - half, cx + i + 1, cy + half + 1, base);
                }
                c.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
            }
            default -> {
                int hgt = (int) (r * 1.5);
                for (int i = -hgt; i <= hgt; i++) {
                    int half = (int) Math.round(r * (1 - Math.abs(i) / (double) hgt));
                    if (i <= 0) {
                        c.fill(cx - half, cy + i, cx, cy + i + 1, light);
                        c.fill(cx, cy + i, cx + half + 1, cy + i + 1, base);
                    } else {
                        c.fill(cx - half, cy + i, cx, cy + i + 1, base);
                        c.fill(cx, cy + i, cx + half + 1, cy + i + 1, dark);
                    }
                }
                c.fill(cx - r / 2, cy - hgt / 2, cx - r / 2 + 2, cy - hgt / 2 + 2, 0xFFFFFFFF); // блик
            }
        }
    }
}
