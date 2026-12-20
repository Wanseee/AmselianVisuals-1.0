package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Prediction: рисует траекторию стрел, снежков, яиц, жемчуга, зелий и т. д.
 * Режим «Мои»: предпросмотр для предмета в руке. Режим «Все»: ещё и путь летящих снарядов.
 * Линия рисуется поверх экрана по проекции точек траектории.
 */
public final class PredictionRenderer {
    private static final int MAX_TICKS = 160;

    private PredictionRenderer() {}

    /** Проекция точек мира на экран (та же математика, что у меток). */
    private static final class Projector {
        final double cx, cy, cz, fx, fy, fz, rx, ry, rz, ux, uy, uz, tanX, tanY;
        final int w, h;

        Projector(MinecraftClient mc, DrawContext ctx) {
            Camera cam = mc.gameRenderer.getCamera();
            Vec3d cp = cam.getPos();
            cx = cp.x; cy = cp.y; cz = cp.z;
            double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
            double c = Math.cos(yaw), s = Math.sin(yaw), cpt = Math.cos(pitch), spt = Math.sin(pitch);
            fx = -s * cpt; fy = -spt; fz = c * cpt;
            rx = -c; ry = 0; rz = -s;
            ux = ry * fz - rz * fy; uy = rz * fx - rx * fz; uz = rx * fy - ry * fx;
            w = ctx.getScaledWindowWidth(); h = ctx.getScaledWindowHeight();
            double fov = Math.toRadians(mc.options.getFov().getValue() * Zoom.factor());
            tanY = Math.tan(fov / 2); tanX = tanY * w / (double) h * AspectRatio.k();
        }

        int[] project(Vec3d v) {
            double dx = v.x - cx, dy = v.y - cy, dz = v.z - cz;
            double z = dx * fx + dy * fy + dz * fz;
            if (z <= 0.05) return null;
            double nx = (dx * rx + dy * ry + dz * rz) / (z * tanX);
            double ny = (dx * ux + dy * uy + dz * uz) / (z * tanY);
            if (Math.abs(nx) > 4 || Math.abs(ny) > 4) return null;
            return new int[]{(int) (w / 2.0 + nx * w / 2.0), (int) (h / 2.0 - ny * h / 2.0)};
        }
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.prediction || mc.player == null || mc.world == null || mc.options.hudHidden) return;
        float td = tick.getTickDelta(true);
        Projector pj = new Projector(mc, ctx);
        int rgb = AmselianConfig.predColor;

        // 1) предпросмотр для предмета в руке: {скорость, гравитация, угол добавки, сопротивление в воде}
        double[] h = held(mc);
        if (h != null) {
            Vec3d start = mc.player.getCameraPosVec(td).add(0, -0.1, 0);
            trace(mc, ctx, pj, start, launchVelocity(mc, td, h), h[1], h[3], rgb, mc.player);
        }

        // 2) снаряды в полёте
        if (AmselianConfig.predMode == 1) {
            for (Entity e : mc.world.getEntities()) {
                double[] p = flying(e);
                if (p == null) continue;
                Vec3d v = e.getVelocity();
                if (v.lengthSquared() < 0.01) continue;
                trace(mc, ctx, pj, e.getPos(), v, p[0], p[1], rgb, e);
            }
        }
    }

    /** Параметры снаряда из предмета в руке или null. */
    private static double[] held(MinecraftClient mc) {
        if (mc.player.isUsingItem()) {
            ItemStack a = mc.player.getActiveItem();
            if (a.isOf(Items.BOW)) {
                float pull = BowItem.getPullProgress(mc.player.getItemUseTime());
                if (pull < 0.1f) return null;
                return new double[]{pull * 3.0, 0.05, 0, 0.6};
            }
            if (a.isOf(Items.TRIDENT)) return new double[]{2.5, 0.05, 0, 0.6};
        }
        for (ItemStack s : new ItemStack[]{mc.player.getMainHandStack(), mc.player.getOffHandStack()}) {
            if (s.isOf(Items.CROSSBOW) && CrossbowItem.isCharged(s)) return new double[]{3.15, 0.05, 0, 0.6};
            if (s.isOf(Items.SNOWBALL) || s.isOf(Items.EGG) || s.isOf(Items.ENDER_PEARL)) return new double[]{1.5, 0.03, 0, 0.8};
            if (s.isOf(Items.SPLASH_POTION) || s.isOf(Items.LINGERING_POTION)) return new double[]{0.5, 0.05, -20, 0.8};
            if (s.isOf(Items.EXPERIENCE_BOTTLE)) return new double[]{0.7, 0.07, -20, 0.8};
        }
        return null;
    }

    /** {гравитация, сопротивление в воде} для летящего снаряда или null. */
    private static double[] flying(Entity e) {
        EntityType<?> t = e.getType();
        if (t == EntityType.ARROW || t == EntityType.SPECTRAL_ARROW || t == EntityType.TRIDENT) return new double[]{0.05, 0.6};
        if (t == EntityType.SNOWBALL || t == EntityType.EGG || t == EntityType.ENDER_PEARL) return new double[]{0.03, 0.8};
        if (t == EntityType.POTION) return new double[]{0.05, 0.8};
        if (t == EntityType.EXPERIENCE_BOTTLE) return new double[]{0.07, 0.8};
        return null;
    }

    private static Vec3d launchVelocity(MinecraftClient mc, float td, double[] h) {
        double yaw = Math.toRadians(mc.player.getYaw(td)), pitch = Math.toRadians(mc.player.getPitch(td)), roll = Math.toRadians(h[2]);
        Vec3d dir = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch + roll), Math.cos(yaw) * Math.cos(pitch));
        Vec3d v = dir.normalize().multiply(h[0]);
        Vec3d pv = mc.player.getVelocity();
        return v.add(pv.x, mc.player.isOnGround() ? 0 : pv.y, pv.z);
    }

    private static void trace(MinecraftClient mc, DrawContext ctx, Projector pj, Vec3d start, Vec3d vel,
                              double gravity, double waterDrag, int rgb, Entity ignore) {
        List<Vec3d> pts = new ArrayList<>();
        Vec3d pos = start, end = null;
        boolean entityHit = false;
        pts.add(pos);
        for (int i = 0; i < MAX_TICKS; i++) {
            Vec3d next = pos.add(vel);
            BlockHitResult bh = mc.world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, mc.player));
            Vec3d stop = bh.getType() != HitResult.Type.MISS ? bh.getPos() : null;
            double best = stop != null ? stop.squaredDistanceTo(pos) : Double.MAX_VALUE;
            Vec3d hitE = null;
            Box box = new Box(pos, next).expand(1.0);
            for (Entity e : mc.world.getOtherEntities(ignore, box, en -> en.isAlive() && en.isAttackable() && !en.isSpectator())) {
                Optional<Vec3d> r = e.getBoundingBox().expand(0.3).raycast(pos, next);
                if (r.isPresent()) {
                    double d = r.get().squaredDistanceTo(pos);
                    if (d < best) { best = d; hitE = r.get(); }
                }
            }
            if (hitE != null) { pts.add(hitE); end = hitE; entityHit = true; break; }
            if (stop != null) { pts.add(stop); end = stop; break; }
            pts.add(next);
            pos = next;
            boolean water = mc.world.getFluidState(BlockPos.ofFloored(pos)).isIn(FluidTags.WATER);
            vel = vel.multiply(water ? waterDrag : 0.99).add(0, -gravity, 0);
            if (pos.y < mc.world.getBottomY() - 10) break;
        }

        int line = 0xCC000000 | rgb;
        int[] prev = null;
        for (Vec3d p : pts) {
            int[] s = pj.project(p);
            if (s != null && prev != null) line(ctx, prev[0], prev[1], s[0], s[1], line);
            prev = s;
        }
        if (end != null) {
            int[] e = pj.project(end);
            if (e != null) {
                int col = entityHit ? 0xFFFF8AE6 : 0xFF000000 | rgb;
                for (int k = -4; k <= 4; k++) {
                    int half = 4 - Math.abs(k);
                    ctx.fill(e[0] - half, e[1] + k, e[0] + half + 1, e[1] + k + 1, col);
                }
                String label = (int) mc.gameRenderer.getCamera().getPos().distanceTo(end) + " м" + (entityHit ? " · цель" : "");
                ctx.drawText(mc.textRenderer, label, e[0] - mc.textRenderer.getWidth(label) / 2, e[1] + 7, 0xFFF1EBFF, true);
            }
        }
    }

    private static void line(DrawContext c, int x0, int y0, int x1, int y1, int col) {
        int dx = x1 - x0, dy = y1 - y0, n = Math.max(Math.abs(dx), Math.abs(dy));
        if (n == 0 || n > 1500) return;
        for (int i = 0; i <= n; i += 2) {
            int x = x0 + dx * i / n, y = y0 + dy * i / n;
            c.fill(x, y, x + 2, y + 2, col);
        }
    }
}
