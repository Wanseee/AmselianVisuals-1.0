package com.amselian.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Graffiti: колесо граффити. Зажми клавишу (назначается в «Управление», подойдёт любая клавиша или кнопка мыши),
 * наведи мышь на нужную картинку и отпусти клавишу: граффити «наносится» на блок, на который ты смотришь.
 * Граффити видно только тебе (рисуется на твоём клиенте), хранится до выхода из мира или пока не нажмёшь «Очистить».
 * Размер задаётся режимом модуля: маленькое, среднее, большое.
 */
public final class Graffiti {
    public record Def(String name, Identifier tex, float aspect) {}

    private static Def d(String name, String file, float aspect) {
        return new Def(name, Identifier.of("amselian_visuals", "textures/graffiti/" + file + ".png"), aspect);
    }

    public static final Def[] DEFS = {
            d("Mogged", "g_mogged", 3.241f),
            d("Два пальца", "g_peace", 1.016f),
            d("Сократ", "g_socrates", 0.973f),
            d("Фул хаус", "g_fullhouse", 0.984f),
            d("Улыбка", "g_smile", 0.98f),
            d("Херобрин", "g_hero", 0.953f)
    };
    public static final String[] SIZES = {"Маленькое", "Среднее", "Большое"};
    private static final float[] SIZE_BLOCKS = {1.0f, 1.6f, 2.4f};
    private static final int MAX = 40;

    private static final class Spray {
        final Def def;
        final Vec3d pos, normal, up;
        final long born = System.currentTimeMillis();
        final float size;

        Spray(Def def, Vec3d pos, Vec3d normal, Vec3d up, float size) {
            this.def = def; this.pos = pos; this.normal = normal; this.up = up; this.size = size;
        }
    }

    private static final List<Spray> sprays = new ArrayList<>();
    private static World lastWorld;

    private Graffiti() {}

    /** Каждый тик: сбрасывает граффити при смене мира и открывает колесо по клавише. */
    public static void tick(MinecraftClient mc, KeyBinding key) {
        if (mc.world != lastWorld) {
            sprays.clear();
            lastWorld = mc.world;
        }
        if (mc.player == null || key == null) return;
        while (key.wasPressed()) {
            if (AmselianConfig.graffiti && mc.currentScreen == null) mc.setScreen(new GraffitiWheelScreen(key));
        }
    }

    public static void clear() {
        sprays.clear();
        Notifications.info("Graffiti", "Все граффити стёрты");
    }

    /** Наносит граффити номер index на блок, на который смотрит игрок. */
    public static void spray(MinecraftClient mc, int index) {
        if (mc.player == null || index < 0 || index >= DEFS.length) return;
        HitResult hit = mc.player.raycast(6.0, 1.0f, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            Notifications.info("Graffiti", "Смотри на стену или пол ближе 6 блоков");
            return;
        }
        BlockHitResult bhr = (BlockHitResult) hit;
        Direction side = bhr.getSide();
        Vec3d n = new Vec3d(side.getOffsetX(), side.getOffsetY(), side.getOffsetZ());
        Vec3d up;
        if (side.getAxis().isHorizontal()) {
            up = new Vec3d(0, 1, 0);
        } else {
            double yaw = Math.toRadians(mc.player.getYaw());
            Vec3d f = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
            up = side == Direction.UP ? f : f.multiply(-1);
        }
        int m = Math.max(0, Math.min(SIZE_BLOCKS.length - 1, AmselianConfig.graffitiMode));
        sprays.add(new Spray(DEFS[index], bhr.getPos().add(n.multiply(0.01)), n, up, SIZE_BLOCKS[m]));
        while (sprays.size() > MAX) sprays.remove(0);
    }

    public static void render(WorldRenderContext ctx) {
        if (!AmselianConfig.graffiti || sprays.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        VertexConsumerProvider vcp = ctx.consumers();
        MatrixStack ms = ctx.matrixStack();
        if (mc.world == null || vcp == null || ms == null) return;
        Vec3d cam = ctx.camera().getPos();
        Matrix4f mat = ms.peek().getPositionMatrix();
        long now = System.currentTimeMillis();
        for (Spray s : sprays) {
            double dx = s.pos.x - cam.x, dy = s.pos.y - cam.y, dz = s.pos.z - cam.z;
            if (dx * dx + dy * dy + dz * dz > 64 * 64) continue;
            float k = Math.min(1f, (now - s.born) / 250f);
            float pop = 0.4f + 0.6f * (1f - (1f - k) * (1f - k));
            float asp = s.def.aspect();
            float hw = s.size * 0.5f * (asp >= 1f ? 1f : asp) * pop;
            float hh = s.size * 0.5f * (asp >= 1f ? 1f / asp : 1f) * pop;
            // вправо = (-нормаль) x вверх, чтобы картинка читалась без зеркала
            Vec3d r = s.normal.multiply(-1).crossProduct(s.up).normalize();
            Vec3d u = s.up.normalize();
            VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(s.def.tex()));
            quad(vc, mat, dx, dy, dz, r, u, hw, hh, s.normal);
        }
    }

    private static void v(VertexConsumer vc, Matrix4f m, double x, double y, double z, float uu, float vv, Vec3d n) {
        vc.vertex(m, (float) x, (float) y, (float) z).color(255, 255, 255, 255).texture(uu, vv)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal((float) n.x, (float) n.y, (float) n.z);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, double cx, double cy, double cz, Vec3d r, Vec3d u, float hw, float hh, Vec3d n) {
        v(vc, m, cx - r.x * hw + u.x * hh, cy - r.y * hw + u.y * hh, cz - r.z * hw + u.z * hh, 0f, 0f, n);
        v(vc, m, cx - r.x * hw - u.x * hh, cy - r.y * hw - u.y * hh, cz - r.z * hw - u.z * hh, 0f, 1f, n);
        v(vc, m, cx + r.x * hw - u.x * hh, cy + r.y * hw - u.y * hh, cz + r.z * hw - u.z * hh, 1f, 1f, n);
        v(vc, m, cx + r.x * hw + u.x * hh, cy + r.y * hw + u.y * hh, cz + r.z * hw + u.z * hh, 1f, 0f, n);
    }
}
