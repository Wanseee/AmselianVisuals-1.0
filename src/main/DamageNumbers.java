package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Damage Numbers: всплывающие числа урона над целью. Урон определяется по падению здоровья существа.
 * Режим «Мои удары»: только существа, которых ты недавно ударил. Режим «Все»: любые существа, которых ты видишь рядом.
 * Число появляется только если существо видно (без «просвечивания» сквозь стены).
 */
public final class DamageNumbers {
    private static final long LIFE = 1000;

    private static final class Pop {
        final Vec3d pos;
        final String text;
        final long start;
        final double ox, oz;
        Pop(Vec3d pos, String text, long start, double ox, double oz) { this.pos = pos; this.text = text; this.start = start; this.ox = ox; this.oz = oz; }
    }

    private static final Map<Integer, Float> lastHealth = new HashMap<>();
    private static final Map<Integer, Long> attacked = new HashMap<>();
    private static final List<Pop> pops = new ArrayList<>();

    private DamageNumbers() {}

    /** Вызывается, когда игрок бьёт существо. */
    public static void onAttack(Entity e) {
        attacked.put(e.getId(), System.currentTimeMillis());
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null || !AmselianConfig.damageNumbers) {
            lastHealth.clear(); pops.clear(); attacked.clear();
            return;
        }
        long now = System.currentTimeMillis();
        Set<Integer> seen = new HashSet<>();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le) || e == mc.player || !le.isAlive() && le.getHealth() > 0) continue;
            if (e.squaredDistanceTo(mc.player) > 48 * 48) continue;
            int id = e.getId();
            seen.add(id);
            float hp = le.getHealth() + le.getAbsorptionAmount();
            Float prev = lastHealth.put(id, hp);
            if (prev == null || hp >= prev - 0.01f) continue;
            Long t = attacked.get(id);
            boolean mine = t != null && now - t < 1200;
            if ((AmselianConfig.dmgMode == 1 || mine) && mc.player.canSee(e)) {
                float dmg = prev - hp;
                String s = Math.abs(dmg - Math.round(dmg)) < 0.05 ? String.valueOf(Math.round(dmg)) : String.format("%.1f", dmg);
                pops.add(new Pop(e.getPos().add(0, e.getHeight(), 0), "-" + s, now,
                        (Math.random() - 0.5) * 0.7, (Math.random() - 0.5) * 0.7));
            }
        }
        lastHealth.keySet().retainAll(seen);
        attacked.values().removeIf(v -> now - v > 3000);
        pops.removeIf(p -> now - p.start > LIFE);
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.damageNumbers || pops.isEmpty() || mc.player == null || mc.options.hudHidden) return;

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
        TextRenderer tr = mc.textRenderer;
        long now = System.currentTimeMillis();

        for (Pop p : new ArrayList<>(pops)) {
            double age = now - p.start, t = age / LIFE;
            if (t > 1) continue;
            Vec3d pos = p.pos.add(p.ox, 0.2 + t * 0.9, p.oz);
            double dx = pos.x - cp.x, dy = pos.y - cp.y, dz = pos.z - cp.z;
            double z = dx * fx + dy * fy + dz * fz;
            if (z <= 0.1) continue;
            double nx = (dx * rx + dy * ry + dz * rz) / (z * tanX), ny = (dx * ux + dy * uy + dz * uz) / (z * tanY);
            if (Math.abs(nx) > 1.1 || Math.abs(ny) > 1.1) continue;
            int sx = (int) (w / 2.0 + nx * w / 2.0), sv = (int) (h / 2.0 - ny * h / 2.0);
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float s = (float) MathHelper.clamp(10 / (dist + 2) + 0.5, 0.7, 1.8) * (1f + 0.4f * (float) Math.max(0, 1 - age / 150));
            int a = (int) (255 * Math.min(1, (1 - t) / 0.4));
            if (a < 8) continue;
            int rgb = AmselianConfig.dmgColor == -1
                    ? MathHelper.hsvToRgb((float) (((now % 2000L) / 2000.0 + age / 1500.0) % 1.0), 0.6f, 1f)
                    : AmselianConfig.dmgColor & 0xFFFFFF;
            MatrixStack ms = ctx.getMatrices();
            ms.push();
            ms.translate(sx - tr.getWidth(p.text) * s / 2f, sv - 4 * s, 0f);
            ms.scale(s, s, 1f);
            ctx.drawText(tr, Text.literal(p.text).formatted(Formatting.BOLD), 0, 0, (a << 24) | rgb, true);
            ms.pop();
        }
    }
}
