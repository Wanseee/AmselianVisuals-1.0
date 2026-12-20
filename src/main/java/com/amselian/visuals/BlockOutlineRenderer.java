package com.amselian.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.List;
import java.util.Random;

/**
 * Block Outline: своя подсветка блока под прицелом (вместо чёрной рамки).
 * Режимы: 0 цвет, 1 пульс, 2 радуга, 3 космос (мерцающие звёзды), 4 плазма, 5 огонь.
 * Это не настоящие шейдеры: цвета считаются по координатам и времени и задаются в вершинах линий и граней, но выглядит так же, как анимированный шейдер.
 */
public final class BlockOutlineRenderer {
    private static final int K = 10, N = 4;
    private static final int[] FILL_ALPHA = {26, 30, 32, 55, 60, 50};

    private BlockOutlineRenderer() {}

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Цвет в точке мира (x, y, z) в момент t. */
    private static int color(int mode, double x, double y, double z, double t, int base) {
        switch (mode) {
            case 1: // пульс
                return mix(mix(base, 0x000000, 0.5f), mix(base, 0xFFFFFF, 0.35f), (float) (0.5 + 0.5 * Math.sin(t * 3)));
            case 2: { // радуга: оттенок бежит вдоль рёбер
                double h = (x + y + z) * 0.35 + t * 0.25;
                return MathHelper.hsvToRgb((float) (h - Math.floor(h)), 0.75f, 1f);
            }
            case 3: { // космос: глубокий фиолетовый, голубые туманности
                double v = 0.5 + 0.5 * Math.sin((x * 1.7 + y * 2.3 + z * 1.1) * 2.0 + t * 0.9);
                double w = 0.5 + 0.5 * Math.sin((x - z) * 3.0 - t * 0.6 + y * 1.5);
                return mix(mix(0x2A0F6B, 0x8D4DFF, (float) v), 0x4FD8FF, (float) (w * w * 0.8));
            }
            case 4: { // плазма: сумма синусов
                double p = x * 3.0 + Math.sin(y * 2.5 + t) * 1.6 + t * 1.3;
                double q = z * 3.0 + Math.sin(x * 2.0 - t * 0.8) * 1.6 - t * 1.1;
                double v = Math.sin(p) + Math.sin(q) + Math.sin((x + y + z) * 2.5 + t * 1.4)
                        + Math.sin(Math.hypot(x * 3 + Math.sin(t), z * 3 + Math.cos(t)) * 1.8);
                int r = (int) ((0.5 + 0.5 * Math.sin(v * 1.3)) * 255);
                int g = (int) ((0.5 + 0.5 * Math.sin(v * 1.3 + 2.1)) * 255);
                int b = (int) ((0.5 + 0.5 * Math.sin(v * 1.3 + 4.2)) * 255);
                return (r << 16) | (g << 8) | b;
            }
            case 5: { // огонь: языки бегут вверх
                double f = (0.5 + 0.5 * Math.sin(y * 7 - t * 5 + (x + z) * 3.5)) * (0.6 + 0.4 * Math.sin(t * 9 + x * 5));
                return mix(0xE01800, 0xFFD23A, (float) f);
            }
            default:
                return base;
        }
    }

    /** Дистанция, на которую обводка ищет блок (в блоках). */
    private static final double REACH = 5.0;

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.blockOutline || mc.world == null || mc.player == null || ctx.consumers() == null) return;
        // Луч строим от камеры вдоль её взгляда, а не берём прицел: обводка идёт по блоку, на который реально смотрят,
        // и пропадает, если взгляд направлен мимо блоков.
        Camera look0 = mc.gameRenderer.getCamera();
        Vec3d eye = look0.getPos();
        Vec3d dir = Vec3d.fromPolar(look0.getPitch(), look0.getYaw());
        HitResult hr = mc.world.raycast(new RaycastContext(eye, eye.add(dir.multiply(REACH)),
                RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, mc.player));
        if (!(hr instanceof BlockHitResult bhr) || hr.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = bhr.getBlockPos();
        BlockState st = mc.world.getBlockState(pos);
        if (st.isAir()) return;
        VoxelShape shape = st.getOutlineShape(mc.world, pos, ShapeContext.of(mc.player));
        if (shape.isEmpty()) return;

        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getPos();
        MatrixStack ms = new MatrixStack();
        ms.multiply(cam.getRotation().conjugate(new Quaternionf()));
        ms.translate(pos.getX() - cp.x, pos.getY() - cp.y, pos.getZ() - cp.z);
        VertexConsumerProvider vcp = ctx.consumers();
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        int mode = Math.max(0, Math.min(5, AmselianConfig.outlineMode));
        int base = AmselianConfig.outlineColor & 0xFFFFFF;

        List<Box> boxes = shape.getBoundingBoxes();
        for (Box b : boxes) draw(vcp, ms, b.expand(0.004), pos, t, mode, base);
    }

    private static void draw(VertexConsumerProvider vcp, MatrixStack ms, Box b, BlockPos pos, double t, int mode, int base) {
        MatrixStack.Entry en = ms.peek();
        Matrix4f m = en.getPositionMatrix();
        double x0 = b.minX, y0 = b.minY, z0 = b.minZ, x1 = b.maxX, y1 = b.maxY, z1 = b.maxZ;
        double ox = pos.getX(), oy = pos.getY(), oz = pos.getZ();
        double[][] face = { // origin, u, v
                {x0, y0, z0, x1 - x0, 0, 0, 0, 0, z1 - z0}, {x0, y1, z0, x1 - x0, 0, 0, 0, 0, z1 - z0},
                {x0, y0, z0, x1 - x0, 0, 0, 0, y1 - y0, 0}, {x0, y0, z1, x1 - x0, 0, 0, 0, y1 - y0, 0},
                {x0, y0, z0, 0, 0, z1 - z0, 0, y1 - y0, 0}, {x1, y0, z0, 0, 0, z1 - z0, 0, y1 - y0, 0}};

        // заливка граней: сетка N x N, цвет в каждой вершине
        VertexConsumer fill = vcp.getBuffer(RenderLayer.getLightning());
        int fa = (int) (FILL_ALPHA[mode] * (mode == 1 ? 0.6 + 0.4 * Math.sin(t * 3) : 1));
        for (double[] f : face) {
            for (int i = 0; i < N; i++) {
                for (int j = 0; j < N; j++) {
                    double[][] q = new double[4][];
                    int[][] ij = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                    for (int k = 0; k < 4; k++) {
                        double u = ij[k][0] / (double) N, v = ij[k][1] / (double) N;
                        q[k] = new double[]{f[0] + f[3] * u + f[6] * v, f[1] + f[4] * u + f[7] * v, f[2] + f[5] * u + f[8] * v};
                    }
                    for (int pass = 0; pass < 2; pass++) {
                        for (int k = 0; k < 4; k++) {
                            double[] p = q[pass == 0 ? k : 3 - k];
                            int c = color(mode, ox + p[0], oy + p[1], oz + p[2], t, base);
                            fill.vertex(m, (float) p[0], (float) p[1], (float) p[2]).color((c >> 16) & 255, (c >> 8) & 255, c & 255, fa);
                        }
                    }
                }
            }
        }

        // космос: мерцающие звёзды на гранях
        if (mode == 3) {
            for (int fi = 0; fi < face.length; fi++) {
                double[] f = face[fi];
                Random r = new Random(pos.asLong() * 31 + fi);
                double ul = Math.sqrt(f[3] * f[3] + f[4] * f[4] + f[5] * f[5]), vl = Math.sqrt(f[6] * f[6] + f[7] * f[7] + f[8] * f[8]);
                if (ul < 1e-6 || vl < 1e-6) continue;
                double[] uh = {f[3] / ul * 0.022, f[4] / ul * 0.022, f[5] / ul * 0.022}, vh = {f[6] / vl * 0.022, f[7] / vl * 0.022, f[8] / vl * 0.022};
                for (int s = 0; s < 5; s++) {
                    double u = r.nextDouble(), v = r.nextDouble(), sp = 2 + r.nextDouble() * 3, ph = r.nextDouble() * 6.28;
                    double tw = 0.5 + 0.5 * Math.sin(t * sp + ph);
                    if (tw < 0.35) continue;
                    double cx = f[0] + f[3] * u + f[6] * v, cy = f[1] + f[4] * u + f[7] * v, cz = f[2] + f[5] * u + f[8] * v;
                    int sc = s % 2 == 0 ? 0xFFFFFF : 0x9FE8FF, sa = (int) (255 * tw);
                    double[][] c = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
                    for (int pass = 0; pass < 2; pass++) {
                        for (int k = 0; k < 4; k++) {
                            double[] cc = c[pass == 0 ? k : 3 - k];
                            fill.vertex(m, (float) (cx + uh[0] * cc[0] + vh[0] * cc[1]), (float) (cy + uh[1] * cc[0] + vh[1] * cc[1]), (float) (cz + uh[2] * cc[0] + vh[2] * cc[1]))
                                    .color((sc >> 16) & 255, (sc >> 8) & 255, sc & 255, sa);
                        }
                    }
                }
            }
        }

        // рёбра: каждое делится на K частей, цвет считается в каждой точке
        VertexConsumer lines = vcp.getBuffer(RenderLayer.getLines());
        double[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] ed : edges) {
            double[] p = c[ed[0]], q = c[ed[1]];
            double dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2];
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1e-6) continue;
            float nx = (float) (dx / len), ny = (float) (dy / len), nz = (float) (dz / len);
            for (int i = 0; i < K; i++) {
                double a0 = i / (double) K, a1 = (i + 1) / (double) K;
                double[] pa = {p[0] + dx * a0, p[1] + dy * a0, p[2] + dz * a0}, pb = {p[0] + dx * a1, p[1] + dy * a1, p[2] + dz * a1};
                int ca = color(mode, ox + pa[0], oy + pa[1], oz + pa[2], t, base), cb = color(mode, ox + pb[0], oy + pb[1], oz + pb[2], t, base);
                lines.vertex(en, (float) pa[0], (float) pa[1], (float) pa[2]).color((ca >> 16) & 255, (ca >> 8) & 255, ca & 255, 255).normal(en, nx, ny, nz);
                lines.vertex(en, (float) pb[0], (float) pb[1], (float) pb[2]).color((cb >> 16) & 255, (cb >> 8) & 255, cb & 255, 255).normal(en, nx, ny, nz);
            }
        }
    }
}
