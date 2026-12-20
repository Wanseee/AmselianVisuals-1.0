package com.amselian.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Custom Hitbox: хитбоксы игроков, мобов/животных и лежащих предметов своим цветом.
 * Режимы: рамка, заливка, углы. Рисуется в мире с проверкой глубины (как F3+B), поэтому стены хитбоксы закрывают.
 */
public final class HitboxRenderer {
    private static final double MAX_DIST = 96;
    private static final int[][] EDGES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private HitboxRenderer() {}

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || ctx.consumers() == null) return;
        if (!(AmselianConfig.hbPlayer || AmselianConfig.hbMob || AmselianConfig.hbItem)) return;

        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getPos();
        MatrixStack ms = ctx.matrixStack();
        ms.push();
        VertexConsumerProvider vcp = ctx.consumers();
        float td = mc.getRenderTickCounter().getTickDelta(false);
        boolean firstPerson = mc.options.getPerspective().isFirstPerson();

        for (Entity e : mc.world.getEntities()) {
            if (e.isInvisible() || e.isSpectator()) continue;
            if (e == mc.player && firstPerson) continue;
            int color, mode;
            if (e instanceof PlayerEntity) {
                if (!AmselianConfig.hbPlayer) continue;
                color = AmselianConfig.hbPlayerColor; mode = AmselianConfig.hbPlayerMode;
            } else if (e instanceof LivingEntity) {
                if (!AmselianConfig.hbMob) continue;
                color = AmselianConfig.hbMobColor; mode = AmselianConfig.hbMobMode;
            } else if (e instanceof ItemEntity) {
                if (!AmselianConfig.hbItem) continue;
                color = AmselianConfig.hbItemColor; mode = AmselianConfig.hbItemMode;
            } else continue;
            if (e.squaredDistanceTo(mc.player) > MAX_DIST * MAX_DIST) continue;
            Box box = e.getBoundingBox().offset(e.getLerpedPos(td).subtract(e.getPos()));
            draw(vcp, ms, box.offset(-cp.x, -cp.y, -cp.z), color, mode);
        }
        ms.pop();
    }

    private static void draw(VertexConsumerProvider vcp, MatrixStack ms, Box b, int rgb, int mode) {
        MatrixStack.Entry en = ms.peek();
        float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ, x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;
        float[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;

        if (mode == 1) { // заливка: полупрозрачные грани
            VertexConsumer fill = vcp.getBuffer(RenderLayer.getLightning());
            Matrix4f m = en.getPositionMatrix();
            int[][] faces = {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 2, 6, 7}, {0, 3, 7, 4}, {1, 2, 6, 5}};
            for (int[] f : faces) {
                for (int i = 0; i < 4; i++) fill.vertex(m, c[f[i]][0], c[f[i]][1], c[f[i]][2]).color(r, g, bl, 45);
                for (int i = 3; i >= 0; i--) fill.vertex(m, c[f[i]][0], c[f[i]][1], c[f[i]][2]).color(r, g, bl, 45);
            }
        }

        VertexConsumer lines = vcp.getBuffer(RenderLayer.getLines());
        float part = mode == 2 ? 0.28f : 1f; // «углы»: рисуем по краям каждого ребра
        for (int[] ed : EDGES) {
            float[] p = c[ed[0]], q = c[ed[1]];
            if (part >= 1f) {
                line(lines, en, p, q, r, g, bl);
            } else {
                float[] pm = {p[0] + (q[0] - p[0]) * part, p[1] + (q[1] - p[1]) * part, p[2] + (q[2] - p[2]) * part};
                float[] qm = {q[0] + (p[0] - q[0]) * part, q[1] + (p[1] - q[1]) * part, q[2] + (p[2] - q[2]) * part};
                line(lines, en, p, pm, r, g, bl);
                line(lines, en, q, qm, r, g, bl);
            }
        }
    }

    private static void line(VertexConsumer vc, MatrixStack.Entry en, float[] p, float[] q, int r, int g, int b) {
        float dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2];
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) return;
        dx /= len; dy /= len; dz /= len;
        vc.vertex(en, p[0], p[1], p[2]).color(r, g, b, 255).normal(en, dx, dy, dz);
        vc.vertex(en, q[0], q[1], q[2]).color(r, g, b, 255).normal(en, dx, dy, dz);
    }
}
