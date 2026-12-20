package com.amselian.visuals;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Колесо граффити: открывается, пока зажата клавиша. Наведи мышь на сектор и отпусти клавишу (или кликни левой кнопкой).
 * Последний сектор «Очистить» стирает все граффити. Отпустить клавишу в центре или нажать Esc: отмена.
 */
public final class GraffitiWheelScreen extends Screen {
    private final KeyBinding bind;
    private int sel = -1;

    public GraffitiWheelScreen(KeyBinding bind) {
        super(Text.literal("Graffiti"));
        this.bind = bind;
    }

    @Override
    public boolean shouldPause() { return false; }

    private int count() { return Graffiti.DEFS.length + 1; }

    private int pick(double mx, double my) {
        double dx = mx - width / 2.0, dy = my - height / 2.0;
        if (Math.hypot(dx, dy) < 34) return -1;
        int n = count();
        double a = Math.atan2(dy, dx) + Math.PI / 2;
        int i = (int) Math.round(a / (Math.PI * 2 / n));
        return ((i % n) + n) % n;
    }

    private boolean held() {
        try {
            InputUtil.Key k = KeyBindingHelper.getBoundKeyOf(bind);
            long h = client.getWindow().getHandle();
            if (k.getCategory() == InputUtil.Type.MOUSE) return GLFW.glfwGetMouseButton(h, k.getCode()) == GLFW.GLFW_PRESS;
            if (k.getCategory() == InputUtil.Type.KEYSYM) return InputUtil.isKeyPressed(h, k.getCode());
        } catch (Exception ignored) {}
        return false;
    }

    private void finish() {
        int s = sel;
        client.setScreen(null);
        if (s < 0) return;
        if (s == Graffiti.DEFS.length) Graffiti.clear();
        else Graffiti.spray(client, s);
    }

    @Override
    public void tick() {
        if (!held()) finish();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) { sel = pick(mx, my); finish(); return true; }
        return super.mouseClicked(mx, my, button);
    }

    private static void disc(DrawContext c, int cx, int cy, int r, int argb) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt((double) r * r - (double) dy * dy);
            c.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, argb);
        }
    }

    /** Закруглённый прямоугольник из горизонтальных полос. */
    private static void rrect(DrawContext c, int x1, int y1, int x2, int y2, int r, int argb) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        c.fill(x1, y1 + r, x2, y2 - r, argb);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = (int) Math.round(r - Math.sqrt((double) r * r - d * d));
            c.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, argb);
            c.fill(x1 + in, y2 - i - 1, x2 - in, y2 - i, argb);
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        sel = pick(mx, my);
        int cx = width / 2, cy = height / 2, n = count(), ring = 82;
        int acc = 0xFF9B7BFF;
        disc(ctx, cx, cy, 122, 0x58100C18);
        disc(ctx, cx, cy, 36, 0x78181320);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n - Math.PI / 2;
            int ix = cx + (int) Math.round(Math.cos(a) * ring), iy = cy + (int) Math.round(Math.sin(a) * ring);
            boolean on = i == sel;
            int hs = on ? 31 : 27;
            rrect(ctx, ix - hs, iy - hs, ix + hs, iy + hs, 10, on ? ((acc & 0x00FFFFFF) | 0xC8000000) : 0x66261E36);
            if (i < Graffiti.DEFS.length) {
                Graffiti.Def d = Graffiti.DEFS[i];
                int box = on ? 50 : 42;
                int dw = d.aspect() >= 1f ? box : Math.round(box * d.aspect());
                int dh = d.aspect() >= 1f ? Math.round(box / d.aspect()) : box;
                ctx.drawTexture(RenderLayer::getGuiTextured, d.tex(), ix - dw / 2, iy - dh / 2, 0f, 0f, dw, dh, dw, dh);
            } else {
                int w = textRenderer.getWidth("X");
                ctx.drawText(textRenderer, "X", ix - w / 2, iy - 4, on ? 0xFF14091F : 0xFFFF6B6B, false);
            }
        }
        String label = sel < 0 ? "Отмена" : sel == Graffiti.DEFS.length ? "Очистить" : Graffiti.DEFS[sel].name();
        ctx.drawText(textRenderer, label, cx - textRenderer.getWidth(label) / 2, cy - 4, 0xFFFFFFFF, true);
        String hint = "Отпусти клавишу, чтобы нанести";
        ctx.drawText(textRenderer, hint, cx - textRenderer.getWidth(hint) / 2, cy + 132, 0xFF9D93BD, false);
    }
}
