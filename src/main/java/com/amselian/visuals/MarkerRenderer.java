package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.Vec3d;

/** Рисует метки поверх экрана: значок, название и расстояние; за краем экрана показывает стрелку-ориентир. */
public final class MarkerRenderer {
    private static final int TEXT = 0xFFF1EBFF, SOFT = 0xFFCDBCFF, PANEL = 0xB8181034;

    private MarkerRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.markers || mc.player == null || mc.world == null || mc.options.hudHidden) return;
        if (MarkerStore.markers.isEmpty()) return;

        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getPos();
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cpt = Math.cos(pitch), spt = Math.sin(pitch);
        // базис камеры: вперёд, вправо, вверх
        double fx = -sy * cpt, fy = -spt, fz = cy * cpt;
        double rx = -cy, ry = 0, rz = -sy;
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;

        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        double fov = Math.toRadians(mc.options.getFov().getValue() * Zoom.factor());
        double tanY = Math.tan(fov / 2), tanX = tanY * w / (double) h * AspectRatio.k();
        String dim = mc.world.getRegistryKey().getValue().toString();
        TextRenderer tr = mc.textRenderer;

        for (MarkerStore.Marker m : MarkerStore.markers) {
            if (!m.visible || !dim.equals(m.dim)) continue;
            double dx = m.x + 0.5 - cp.x, dy = m.y + 0.5 - cp.y, dz = m.z + 0.5 - cp.z;
            double cx = dx * rx + dy * ry + dz * rz;
            double cv = dx * ux + dy * uy + dz * uz;
            double cz = dx * fx + dy * fy + dz * fz;
            double nx, ny;
            boolean edge;
            if (cz > 0.1) {
                nx = cx / (cz * tanX);
                ny = cv / (cz * tanY);
                edge = Math.abs(nx) > 0.92 || Math.abs(ny) > 0.88;
            } else { // метка позади: показываем направление на краю экрана
                nx = cx; ny = cv; edge = true;
                double len = Math.max(Math.abs(nx), Math.abs(ny));
                if (len < 1e-6) { nx = 0; ny = -1; len = 1; }
                nx /= len; ny /= len;
            }
            if (edge) {
                double s = Math.max(Math.abs(nx) / 0.92, Math.abs(ny) / 0.88);
                nx /= s; ny /= s;
            }
            int sx = (int) (w / 2.0 + nx * w / 2.0), sv = (int) (h / 2.0 - ny * h / 2.0);
            int col = 0xFF000000 | m.color;
            String dist = (int) Math.sqrt(dx * dx + dy * dy + dz * dz) + " м";

            diamond(ctx, sx, sv, 4, 0x90000000);
            diamond(ctx, sx, sv, 3, col);
            if (!edge) {
                int nw = tr.getWidth(m.name);
                ctx.fill(sx - nw / 2 - 4, sv - 22, sx + nw / 2 + 4, sv - 10, PANEL);
                ctx.fill(sx - nw / 2 - 4, sv - 10, sx + nw / 2 + 4, sv - 9, col);
                ctx.drawText(tr, m.name, sx - nw / 2, sv - 19, TEXT, true);
                ctx.drawText(tr, dist, sx - tr.getWidth(dist) / 2, sv + 8, SOFT, true);
            } else {
                int tx = sx < w / 2 ? sx + 8 : sx - 8 - tr.getWidth(dist);
                ctx.drawText(tr, dist, tx, sv - 4, SOFT, true);
            }
        }
    }

    private static void diamond(DrawContext c, int cx, int cy, int r, int col) {
        for (int i = -r; i <= r; i++) {
            int half = r - Math.abs(i);
            c.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, col);
        }
    }
}
