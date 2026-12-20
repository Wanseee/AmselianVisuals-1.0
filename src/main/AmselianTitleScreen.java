package com.amselian.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Главное меню: «Добро пожаловать в AMSELIAN», фиолетовый фон и свои кнопки. */
public class AmselianTitleScreen extends Screen {
    private record Btn(String label, Runnable action) {}

    private static final int LAV = 0xFFB69CFF, PINK = 0xFFF0A8FF, SOFT = 0xFFE4D9FF, TEXT = 0xFFF1EBFF, DARK = 0xFF1A1030;
    private final List<Btn> buttons = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private float[] hover;
    private int[] starX, starY;
    private float[] starPhase;
    private int bx, by, bw, bh, gap;

    public AmselianTitleScreen() {
        super(Text.literal("AMSELIAN"));
    }

    @Override
    protected void init() {
        buttons.clear();
        buttons.add(new Btn("Одиночная игра", () -> client.setScreen(new SelectWorldScreen(this))));
        buttons.add(new Btn("Сетевая игра", () -> client.setScreen(
                client.options.skipMultiplayerWarning ? new MultiplayerScreen(this) : new MultiplayerWarningScreen(this))));
        buttons.add(new Btn("Настройки AMSELIAN", () -> client.setScreen(new ConfigScreen(this))));
        buttons.add(new Btn("Настройки игры", () -> client.setScreen(new OptionsScreen(this, client.options))));
        buttons.add(new Btn("Выйти из игры", () -> client.scheduleStop()));
        hover = new float[buttons.size()];
        Random r = new Random(42);
        int n = 80;
        starX = new int[n]; starY = new int[n]; starPhase = new float[n];
        for (int i = 0; i < n; i++) {
            starX[i] = r.nextInt(Math.max(1, width));
            starY[i] = r.nextInt(Math.max(1, (int) (height * 0.7)));
            starPhase[i] = r.nextFloat() * 6.28f;
        }
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    // ---------- помощники ----------
    private static void rr(DrawContext c, int x1, int y1, int x2, int y2, int r, int col) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        c.fill(x1, y1 + r, x2, y2 - r, col);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = (int) Math.round(r - Math.sqrt(r * r - d * d));
            c.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, col);
            c.fill(x1 + in, y2 - i - 1, x2 - in, y2 - i, col);
        }
    }

    private static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >>> s) & 255, cb = (b >>> s) & 255;
            r |= ((int) (ca + (cb - ca) * t)) << s;
        }
        return r;
    }

    private static int fadeCol(int argb, float f) {
        int a = (int) (((argb >>> 24) & 255) * f);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** Текст с масштабом, выровненный по центру. */
    private void scaled(DrawContext ctx, Text text, float cx, float y, float sc, int col) {
        if (((col >>> 24) & 255) < 8) return;
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(cx - textRenderer.getWidth(text) * sc / 2f, y, 0f);
        m.scale(sc, sc, 1f);
        ctx.drawText(textRenderer, text, 0, 0, col, false);
        m.pop();
    }

    // ---------- рисование ----------
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        float t = (now - opened) / 1000f, fade = Math.min(1f, t / 0.8f);
        int w = width, h = height;

        // фон: ночное небо и фиолетовый рассвет у горизонта
        ctx.fillGradient(0, 0, w, h, 0xFF120A2A, 0xFF2E1A66);
        ctx.fillGradient(0, (int) (h * 0.5f), w, h, 0x007A5CE6, 0xFF8D70EE);
        for (int i = 0; i < starX.length; i++) {
            float tw = 0.4f + 0.6f * (0.5f + 0.5f * (float) Math.sin(t * 1.5f + starPhase[i]));
            int s = i % 5 == 0 ? 2 : 1;
            ctx.fill(starX[i], starY[i], starX[i] + s, starY[i] + s, ((int) (200 * tw) << 24) | 0xE4D9FF);
        }
        for (int i = 0; i < 8; i++) { // дрейфующие кубы
            int size = 8 + (i % 3) * 5;
            int x = (i * 83 + 20) % Math.max(1, w - size);
            int y = h - (int) ((t * (6 + i * 2) + i * 50) % (h + 40));
            rr(ctx, x, y, x + size, y + size, 2, i % 2 == 0 ? 0x30E4D9FF : 0x30B69CFF);
        }
        // земля из блоков
        int gy = h - 32;
        int[] grass = {0xFF9A78E0, 0xFF8F6BD6, 0xFF855FCB}, dirt = {0xFF866043, 0xFF79553A, 0xFF8F6A4C};
        for (int tx = 0; tx < w; tx += 16) {
            for (int row = 0; row < 2; row++) {
                int idx = ((tx / 16) * 7 + row * 3 + (tx / 16) * (tx / 16)) % 3;
                int y0 = gy + row * 16;
                ctx.fill(tx, y0, tx + 16, y0 + 16, (row == 0 ? grass : dirt)[idx]);
                ctx.fill(tx, y0, tx + 1, y0 + 16, 0x22000000);
                ctx.fill(tx, y0, tx + 16, y0 + 1, 0x22000000);
            }
        }

        // заголовок
        float sc = h >= 330 ? 4f : 3f;
        float top = Math.max(14f, h * 0.09f);
        float cx = w / 2f;
        scaled(ctx, Text.literal("Добро пожаловать в").formatted(Formatting.BOLD), cx, top, 2f, fadeCol(SOFT, fade));
        float ty = top + 22f + (float) Math.sin(t * 1.6f) * 1.5f;
        String name = "AMSELIAN";
        Text bold = Text.literal(name).formatted(Formatting.BOLD);
        for (int dx = -2; dx <= 2; dx += 2) for (int dy = -2; dy <= 2; dy += 2) { // свечение
            if (dx != 0 || dy != 0) scaled(ctx, bold, cx + dx, ty + dy, sc, fadeCol(0x30B69CFF, fade));
        }
        scaled(ctx, bold, cx + 2, ty + 2, sc, fadeCol(0x90140B2E, fade)); // тень
        float total = textRenderer.getWidth(bold) * sc, px = cx - total / 2f;
        for (int i = 0; i < name.length(); i++) { // градиент по буквам
            Text ch = Text.literal(String.valueOf(name.charAt(i))).formatted(Formatting.BOLD);
            int col = mix(LAV, PINK, i / (float) (name.length() - 1));
            float cw = textRenderer.getWidth(ch) * sc;
            scaled(ctx, ch, px + cw / 2f, ty, sc, fadeCol(col, fade));
            px += cw;
        }
        float vy = ty + 8 * sc + 6;
        scaled(ctx, Text.literal("V I S U A L S"), cx, vy, 1f, fadeCol(LAV, fade));

        // кнопки
        bh = h < 300 ? 18 : 22;
        gap = h < 300 ? 4 : 6;
        bw = Math.min(200, w - 40);
        bx = (w - bw) / 2;
        by = (int) (vy + 18);
        for (int i = 0; i < buttons.size(); i++) {
            int y = by + i * (bh + gap);
            boolean hov = mx >= bx && mx < bx + bw && my >= y && my < y + bh;
            hover[i] += ((hov ? 1f : 0f) - hover[i]) * 0.25f;
            float hv = hover[i];
            if (hv > 0.05f) rr(ctx, bx - 3, y - 3, bx + bw + 3, y + bh + 3, 8, fadeCol(((int) (0x40 * hv) << 24) | 0xB69CFF, fade));
            rr(ctx, bx - 1, y - 1, bx + bw + 1, y + bh + 1, 6, fadeCol(mix(0x60B69CFF, 0xFFE4D9FF, hv), fade));
            rr(ctx, bx, y, bx + bw, y + bh, 5, fadeCol(mix(0xC0201840, 0xFF9B7FF0, hv), fade));
            Text label = Text.literal(buttons.get(i).label());
            scaled(ctx, label, cx, y + (bh - 8) / 2f + 1, 1f, fadeCol(mix(TEXT, DARK, hv), fade));
        }

        ctx.drawText(textRenderer, "AMSELIAN VISUALS 1.0.0  ·  Minecraft 1.21.4", 6, h - 11, 0xBBE4D9FF, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < buttons.size(); i++) {
                int y = by + i * (bh + gap);
                if (mx >= bx && mx < bx + bw && my >= y && my < y + bh) {
                    buttons.get(i).action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}
