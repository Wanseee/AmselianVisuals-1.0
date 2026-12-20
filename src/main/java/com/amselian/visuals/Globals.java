package com.amselian.visuals;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

/**
 * Globals: показывает букву «A» над ником каждого, кто сейчас играет с AMSELIAN VISUALS.
 * Как это работает: пока модуль включён, клиент раз в 45 секунд отправляет на сервер Globals (см. папку globals-server)
 * только твой ник, а раз в 15 секунд спрашивает список ников, которые сейчас онлайн с модом.
 * Ничего другого не передаётся. По умолчанию выключен. Адрес сервера задаётся в config/amselian_visuals.json (globalsUrl)
 * или в константе DEFAULT_URL. Без адреса модуль ничего не отправляет и не показывает.
 */
public final class Globals {
    public static final String DEFAULT_URL = ""; // адрес твоего сервера Globals, например https://amselian-globals.onrender.com
    public static final String[] MODES = {"Буква", "В рамке", "Радуга"};

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static volatile Set<String> users = Set.of();
    private static long lastPing = 0, lastFetch = 0;

    private Globals() {}

    private static String base() {
        String u = AmselianConfig.globalsUrl == null || AmselianConfig.globalsUrl.isBlank() ? DEFAULT_URL : AmselianConfig.globalsUrl.trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        return u.startsWith("http") ? u : "";
    }

    public static boolean isUser(String name) {
        return users.contains(name.toLowerCase());
    }

    public static void tick(MinecraftClient mc) {
        if (!AmselianConfig.globals || mc.player == null) {
            if (!users.isEmpty()) users = Set.of();
            return;
        }
        String base = base();
        if (base.isEmpty()) return;
        String me = mc.getSession().getUsername();
        long now = System.currentTimeMillis();
        try {
            if (now - lastPing > 45000 && me.matches("\\w{3,16}")) {
                lastPing = now;
                HTTP.sendAsync(HttpRequest.newBuilder(URI.create(base + "/ping")).timeout(Duration.ofSeconds(6))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"name\":\"" + me + "\"}")).build(), HttpResponse.BodyHandlers.discarding())
                        .exceptionally(e -> null);
            }
            if (now - lastFetch > 15000) {
                lastFetch = now;
                HTTP.sendAsync(HttpRequest.newBuilder(URI.create(base + "/online")).timeout(Duration.ofSeconds(6)).GET().build(), HttpResponse.BodyHandlers.ofString())
                        .thenAccept(r -> {
                            try {
                                Set<String> s = new HashSet<>();
                                for (JsonElement e : JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonArray("users")) s.add(e.getAsString().toLowerCase());
                                s.add(me.toLowerCase());
                                users = s;
                            } catch (Exception ignored) {}
                        }).exceptionally(e -> null);
            }
        } catch (Exception ignored) {}
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.globals || users.isEmpty() || mc.player == null || mc.world == null || mc.options.hudHidden) return;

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
        boolean first = mc.options.getPerspective().isFirstPerson();

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (!p.isAlive() || p.isInvisible()) continue;
            if (p == mc.player) { if (first) continue; }
            else if (!mc.player.canSee(p)) continue;
            if (!isUser(p.getName().getString())) continue;
            Vec3d pos = p.getLerpedPos(td);
            double dx = pos.x - cp.x, dy = pos.y + p.getHeight() + 0.95 - cp.y, dz = pos.z - cp.z;
            double cz = dx * fx + dy * fy + dz * fz;
            if (cz <= 0.1) continue;
            double nx = (dx * rx + dy * ry + dz * rz) / (cz * tanX);
            double ny = (dx * ux + dy * uy + dz * uz) / (cz * tanY);
            if (Math.abs(nx) > 1.05 || Math.abs(ny) > 1.05) continue;
            int sx = (int) (w / 2.0 + nx * w / 2.0), sv = (int) (h / 2.0 - ny * h / 2.0);
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            drawA(ctx, mc.textRenderer, sx, sv, (float) Math.max(1.0, Math.min(2.4, 14 / Math.max(dist, 1))), AmselianConfig.globalsColor, AmselianConfig.globalsMode);
        }
    }

    private static void drawA(DrawContext c, TextRenderer tr, int cx, int cy, float scale, int rgb, int mode) {
        int color = 0xFF000000 | (mode == 2 ? MathHelper.hsvToRgb((System.currentTimeMillis() % 3000) / 3000f, 0.6f, 1f) : rgb & 0xFFFFFF);
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(cx, cy, 0);
        m.scale(scale, scale, 1f);
        int tw = tr.getWidth("A");
        if (mode == 1) {
            c.fill(-tw / 2 - 4, -7, tw / 2 + 5, 6, 0xB0181320);
            c.fill(-tw / 2 - 4, 5, tw / 2 + 5, 6, color);
        }
        c.drawText(tr, "A", -tw / 2, -4, color, true);
        if (mode == 0) c.drawText(tr, "A", -tw / 2 + 1, -4, color, false); // «жирность»
        m.pop();
    }
}
