package com.amselian.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Раскладка HUD. Открой чат (T), и панели HUD станут перетаскиваемыми: тащи мышкой, колёсиком меняй размер
 * от 50% до 200%. Кнопка «Сбросить раскладку» вверху возвращает стандартное расположение.
 * Раскладка сохраняется в config/amselian_visuals_hud.json.
 */
public final class HudLayout {
    public static final float MIN = 0.5f, MAX = 2.0f;

    public static final class Entry {
        public int dx, dy;
        public float s = 1f;
    }

    private record Rec(String key, int ox, int oy, int w, int h) {}

    private static final Map<String, Entry> layout = new HashMap<>();
    private static final List<Rec> frame = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("amselian_visuals_hud.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean editing = false;
    private static Screen attachedTo = null;
    private static String dragKey = null;
    private static double grabX, grabY;
    private static final String RESET = "Сбросить раскладку";

    private HudLayout() {}

    public static void load() {
        layout.clear();
        try {
            if (Files.exists(FILE)) {
                Map<String, Entry> m = GSON.fromJson(Files.readString(FILE), new TypeToken<HashMap<String, Entry>>() {}.getType());
                if (m != null) {
                    // Защита от испорченной раскладки: нулевой или огромный масштаб и сдвиг за экран прячут панель навсегда.
                    for (Map.Entry<String, Entry> en : m.entrySet()) {
                        Entry e = en.getValue();
                        if (e == null) continue;
                        if (!Float.isFinite(e.s) || e.s < MIN || e.s > MAX) e.s = 1f;
                        if (Math.abs(e.dx) > 3000) e.dx = 0;
                        if (Math.abs(e.dy) > 3000) e.dy = 0;
                    }
                    layout.putAll(m);
                }
            }
        } catch (Exception ignored) {}
    }

    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(layout)); } catch (Exception ignored) {}
    }

    private static Entry entry(String key) {
        return layout.computeIfAbsent(key, k -> new Entry());
    }

    /** Начало панели: сдвиг и масштаб вокруг её исходной точки (ox, oy). Рисование внутри продолжается как обычно. */
    public static void enter(DrawContext c, String key, int ox, int oy) {
        Entry e = entry(key);
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(ox + e.dx, oy + e.dy, 0);
        m.scale(e.s, e.s, 1f);
        m.translate(-ox, -oy, 0);
    }

    /** Конец панели: снимает преобразование и запоминает её размер для проверки мышью. */
    public static void leave(DrawContext c, String key, int ox, int oy, int w, int h) {
        c.getMatrices().pop();
        frame.add(new Rec(key, ox, oy, w, h));
    }

    public static void beginFrame() {
        frame.clear();
    }

    private static Rec find(String key) {
        for (Rec r : frame) if (r.key().equals(key)) return r;
        return null;
    }

    private static Rec hit(double mx, double my) {
        for (int i = frame.size() - 1; i >= 0; i--) {
            Rec r = frame.get(i);
            Entry e = entry(r.key());
            double x = r.ox() + e.dx, y = r.oy() + e.dy, w = r.w() * e.s, h = r.h() * e.s;
            if (mx >= x && mx < x + w && my >= y && my < y + h) return r;
        }
        return null;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String name(String key) {
        switch (key) {
            case "watermark": return "Вотермарка";
            case "wmstats": return "FPS и пинг";
            case "coords": return "Координаты";
            case "effects": return "Эффекты";
            case "modules": return "Список модулей";
            case "inventory": return "Инвентарь";
            case "armor": return "Броня";
            case "binds": return "Список биндов";
            case "items": return "Предметы";
            case "cooldown": return "Кулдаун";
            case "keys": return "Клавиши";
            case "target": return "Цель";
            case "team": return "Команда";
            default: return key;
        }
    }

    private static void reset() {
        layout.clear();
        save();
    }

    /** Каждый клиентский тик: перетаскивание мышкой, пока зажата левая кнопка. */
    public static void tick(MinecraftClient mc) {
        if (!editing || mc.getWindow() == null) { dragKey = null; return; }
        long h = mc.getWindow().getHandle();
        boolean lmb = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (dragKey == null) return;
        if (!lmb) { dragKey = null; save(); return; }
        Rec r = find(dragKey);
        if (r == null) { dragKey = null; return; }
        Entry e = entry(dragKey);
        double mx = mc.mouse.getX() * mc.getWindow().getScaledWidth() / mc.getWindow().getWidth(), my = mc.mouse.getY() * mc.getWindow().getScaledHeight() / mc.getWindow().getHeight();
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        double w = r.w() * e.s, hh = r.h() * e.s;
        double nx = Math.max(0, Math.min(sw - w, mx - grabX));
        double ny = Math.max(0, Math.min(sh - hh, my - grabY));
        e.dx = (int) Math.round(nx - r.ox());
        e.dy = (int) Math.round(ny - r.oy());
    }

    private static boolean onClick(Screen s, double mx, double my, int button) {
        if (!editing || button != 0) return true;
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = mc.getWindow().getScaledWidth();
        if (inside(mx, my, sw / 2 - 75, 6, 150, 16)) { reset(); return false; }
        Rec r = hit(mx, my);
        if (r == null) return true;
        Entry e = entry(r.key());
        dragKey = r.key();
        grabX = mx - (r.ox() + e.dx);
        grabY = my - (r.oy() + e.dy);
        return false;
    }

    private static boolean onScroll(Screen s, double mx, double my, double hAmt, double vAmt) {
        if (!editing) return true;
        Rec r = hit(mx, my);
        if (r == null) return true;
        Entry e = entry(r.key());
        e.s = Math.max(MIN, Math.min(MAX, Math.round((e.s + (float) vAmt * 0.1f) * 10f) / 10f));
        save();
        return false;
    }

    private static void overlay(DrawContext c, int mx, int my) {
        if (!editing) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        int sw = c.getScaledWindowWidth();
        Rec hover = hit(mx, my);
        for (Rec r : frame) {
            Entry e = entry(r.key());
            int x = (int) Math.round(r.ox() + e.dx), y = (int) Math.round(r.oy() + e.dy);
            int w = (int) Math.round(r.w() * e.s), h = (int) Math.round(r.h() * e.s);
            boolean on = r == hover || r.key().equals(dragKey);
            int col = on ? 0xFFB69CFF : 0x90B69CFF;
            c.fill(x - 1, y - 1, x + w + 1, y, col);
            c.fill(x - 1, y + h, x + w + 1, y + h + 1, col);
            c.fill(x - 1, y, x, y + h, col);
            c.fill(x + w, y, x + w + 1, y + h, col);
            String label = name(r.key()) + "  " + Math.round(e.s * 100) + "%";
            int lw = tr.getWidth(label) + 8;
            c.fill(x - 1, y - 12, x - 1 + lw, y - 1, 0xE0181320);
            c.drawText(tr, label, x + 3, y - 10, 0xFFF1EBFF, false);
        }
        int bx = sw / 2 - 75;
        boolean hb = inside(mx, my, bx, 6, 150, 16);
        c.fill(bx, 6, bx + 150, 22, hb ? 0xF0342A52 : 0xE0181320);
        c.drawText(tr, RESET, bx + (150 - tr.getWidth(RESET)) / 2, 10, 0xFFF1EBFF, false);
        String hint = "Тащи панели мышкой, колёсико меняет размер (50–200%)";
        c.drawText(tr, hint, sw / 2 - tr.getWidth(hint) / 2, 26, 0xFFB8AEDC, true);
    }

    /** Вызывается при открытии чата: включает режим раскладки и подписывается на мышь и отрисовку. */
    public static void attach(Screen s) {
        if (attachedTo == s) return;
        attachedTo = s;
        editing = true;
        ScreenEvents.afterRender(s).register((sc, ctx, mx, my, d) -> overlay(ctx, mx, my));
        ScreenMouseEvents.allowMouseClick(s).register(HudLayout::onClick);
        ScreenMouseEvents.allowMouseScroll(s).register(HudLayout::onScroll);
        ScreenEvents.remove(s).register(sc -> {
            editing = false;
            dragKey = null;
            if (attachedTo == sc) attachedTo = null;
            save();
        });
    }
}
