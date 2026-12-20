package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.List;

/**
 * Notifications: всплывающие карточки в углу экрана. Показываются, когда функцию включают или выключают в меню.
 * Положение выбирается в настройках модуля: четыре угла или по центру сверху. Карточки выезжают с края, держатся
 * около трёх секунд и плавно исчезают. Одновременно показывается не больше пяти.
 */
public final class Notifications {
    public static final String[] POS = {"Справа сверху", "Слева сверху", "Справа снизу", "Слева снизу", "По центру сверху"};

    private static final class Toast {
        final String title, sub;
        final boolean on;
        final long born;

        Toast(String title, String sub, boolean on) {
            this.title = title; this.sub = sub; this.on = on; this.born = System.currentTimeMillis();
        }
    }

    private static final List<Toast> toasts = new ArrayList<>();
    private static final long LIFE = 2800, IN = 260, OUT = 320;

    private Notifications() {}

    /** Вызывается при включении или выключении функции. */
    public static void toggled(String name, boolean on) {
        if (!AmselianConfig.notifications) return;
        add(name, on ? "Функция включена" : "Функция выключена", on);
    }

    /** Короткое сообщение без переключателя (например, подсказка от другого модуля). */
    public static void info(String title, String sub) {
        if (!AmselianConfig.notifications) return;
        add(title, sub, true);
    }

    /** Пример карточки: показывается при смене положения в настройках. */
    public static void test() {
        add("Notifications", "Так выглядят уведомления", true);
    }

    private static void add(String title, String sub, boolean on) {
        toasts.removeIf(t -> t.title.equals(title));
        toasts.add(new Toast(title, sub, on));
        while (toasts.size() > 5) toasts.remove(0);
    }

    private static void rr(DrawContext c, int x1, int y1, int x2, int y2, int r, int col) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        if (r < 1) { c.fill(x1, y1, x2, y2, col); return; }
        c.fill(x1, y1 + r, x2, y2 - r, col);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = (int) Math.round(r - Math.sqrt(r * r - d * d));
            c.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, col);
            c.fill(x1 + in, y2 - i - 1, x2 - in, y2 - i, col);
        }
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        if (toasts.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        toasts.removeIf(t -> now - t.born > LIFE);
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int mode = Math.max(0, Math.min(POS.length - 1, AmselianConfig.notifMode));
        boolean right = mode == 0 || mode == 2, bottom = mode == 2 || mode == 3, center = mode == 4;
        int cw = 150, ch = 30, gap = 4, margin = 8, bm = mode == 3 ? 44 : 12;
        int slot = 0;
        for (int i = toasts.size() - 1; i >= 0; i--) {
            Toast t = toasts.get(i);
            long age = now - t.born;
            float k = Math.min(1f, age / (float) IN);
            float in = 1f - (1f - k) * (1f - k) * (1f - k);
            float alpha = age > LIFE - OUT ? Math.max(0f, (LIFE - age) / (float) OUT) : 1f;
            int x, y;
            if (center) {
                x = (w - cw) / 2;
                y = margin + slot * (ch + gap) - Math.round((1f - in) * (ch + margin));
            } else {
                int off = Math.round((1f - in) * (cw + margin));
                x = right ? w - cw - margin + off : margin - off;
                y = bottom ? h - bm - ch - slot * (ch + gap) : margin + slot * (ch + gap);
            }
            draw(ctx, mc.textRenderer, t, x, y, cw, ch, alpha, 1f - age / (float) LIFE);
            slot++;
        }
    }

    private static void draw(DrawContext ctx, TextRenderer tr, Toast t, int x, int y, int cw, int ch, float alpha, float remain) {
        int a = (int) (alpha * 255);
        int accent = t.on ? (AmselianConfig.notifColor & 0xFFFFFF) : 0x8A809E;
        rr(ctx, x, y, x + cw, y + ch, 7, ((int) (alpha * 228) << 24) | 0x181320);
        rr(ctx, x + 8, y + ch / 2 - 5, x + 18, y + ch / 2 + 5, 5, (a << 24) | accent);
        int line = Math.max(0, Math.min(cw - 16, (int) ((cw - 16) * remain)));
        ctx.fill(x + 8, y + ch - 3, x + 8 + line, y + ch - 2, ((int) (alpha * 160) << 24) | accent);
        if (a > 12) {
            ctx.drawText(tr, tr.trimToWidth(t.title, cw - 34), x + 26, y + 6, (a << 24) | 0xFFFFFF, false);
            ctx.drawText(tr, tr.trimToWidth(t.sub, cw - 34), x + 26, y + 17, (a << 24) | 0xB8AEDC, false);
        }
    }
}
