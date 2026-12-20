package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Custom Tab: вместо ванильного списка игроков (Tab) открывается панель в стиле мода: ники, ранги (префиксы сервера, донаты) и пинг.
 * Анимация: скольжение сверху, масштаб или плавное появление; строки появляются каскадом. Закрывается плавно.
 */
public final class CustomTab {
    private static float p = 0f;
    private static long last = System.currentTimeMillis();

    private CustomTab() {}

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

    /** Умножает прозрачность цвета ARGB на a (0..1). */
    private static int al(int argb, float a) {
        int na = (int) (((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, a)));
        return (na << 24) | (argb & 0xFFFFFF);
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        boolean want = AmselianConfig.customTab && mc.player != null && mc.getNetworkHandler() != null
                && mc.options.playerListKey.isPressed() && mc.currentScreen == null && !mc.options.hudHidden;
        p = want ? Math.min(1f, p + dt / 0.22f) : Math.max(0f, p - dt / 0.15f);
        if (p <= 0f || !AmselianConfig.customTab || mc.getNetworkHandler() == null) return;

        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        List<PlayerListEntry> list = new ArrayList<>(mc.getNetworkHandler().getListedPlayerListEntries());
        list.sort(Comparator.comparing((PlayerListEntry e) -> e.getScoreboardTeam() != null ? e.getScoreboardTeam().getName() : "")
                .thenComparing(e -> e.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
        if (list.size() > 80) list = list.subList(0, 80);

        int rowH = 14, colW = 156;
        int perCol = Math.max(5, Math.min(20, (sh - 70) / rowH));
        int cols = Math.max(1, (list.size() + perCol - 1) / perCol);
        int rows = Math.min(perCol, Math.max(1, list.size()));
        int w = cols * colW + 16, h = 30 + rows * rowH + 10;
        int x = (sw - w) / 2, y = 12;

        float e = 1f - (float) Math.pow(1f - p, 3);
        int accent = 0xFF000000 | (AmselianConfig.tabColor == -1
                ? MathHelper.hsvToRgb((now % 3000L) / 3000f, 0.55f, 1f) : AmselianConfig.tabColor & 0xFFFFFF);

        MatrixStack ms = ctx.getMatrices();
        ms.push();
        switch (AmselianConfig.tabMode) {
            case 0 -> ms.translate(0f, -(1f - e) * (h + 20), 0f);
            case 1 -> {
                float s = 0.85f + 0.15f * e;
                ms.translate(sw / 2f, y, 0f);
                ms.scale(s, s, 1f);
                ms.translate(-sw / 2f, -y, 0f);
            }
            default -> { }
        }

        // панель и заголовок
        rr(ctx, x - 1, y - 1, x + w + 1, y + h + 1, 9, al(0x40FFFFFF, e));
        rr(ctx, x, y, x + w, y + h, 8, al(0xEE0E0B16, e));
        rr(ctx, x + 8, y + 7, x + 22, y + 21, 4, al(0xFF9B7FF0, e));
        ctx.drawText(tr, Text.literal("A").formatted(Formatting.BOLD), x + 8 + (14 - tr.getWidth("A")) / 2 + 1, y + 11, al(0xFF1A1030, e), false);
        ctx.drawText(tr, Text.literal("AMSELIAN").formatted(Formatting.BOLD), x + 28, y + 11, al(0xFFF1EBFF, e), false);
        String online = "Игроков: " + mc.getNetworkHandler().getListedPlayerListEntries().size();
        ctx.drawText(tr, online, x + w - 8 - tr.getWidth(online), y + 11, al(accent, e), false);
        ctx.fill(x + 8, y + 26, x + w - 8, y + 27, al(accent, e * 0.6f));

        UUID me = mc.player.getUuid();
        for (int i = 0; i < list.size(); i++) {
            PlayerListEntry en = list.get(i);
            int col = i / perCol, row = i % perCol;
            // каскад: строки появляются по очереди
            float rp = MathHelper.clamp((p - 0.12f - row * 0.015f) / 0.45f, 0f, 1f);
            if (rp <= 0f) continue;
            int rx = x + 8 + col * colW, ry = y + 30 + row * rowH + (int) ((1f - rp) * 6);
            boolean mine = en.getProfile().getId().equals(me);
            if (mine) rr(ctx, rx - 2, ry - 1, rx + colW - 6, ry + rowH - 2, 4, al(accent & 0xFFFFFF | 0x45000000, rp * e));
            else if (row % 2 == 0) rr(ctx, rx - 2, ry - 1, rx + colW - 6, ry + rowH - 2, 4, al(0x14FFFFFF, rp * e));

            Team team = en.getScoreboardTeam();
            String name = en.getProfile().getName();
            Text nameText = Text.literal(name);
            if (mine) nameText = Streamer.replace(nameText.copy().append(""));
            if (mine && Streamer.hideNick()) name = AmselianConfig.fakeNick();
            int nameColor = 0xFFF1EBFF;
            if (team != null && team.getColor() != null && team.getColor().getColorValue() != null) nameColor = 0xFF000000 | team.getColor().getColorValue();

            // аватар-буква
            int hue = Math.abs(name.hashCode()) % 360;
            rr(ctx, rx, ry, rx + 10, ry + 10, 3, al(0xFF000000 | MathHelper.hsvToRgb(hue / 360f, 0.45f, 0.85f), rp * e));
            String ini = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            ctx.drawText(tr, ini, rx + 5 - tr.getWidth(ini) / 2, ry + 1, al(0xFF1A1030, rp * e), false);

            int tx = rx + 15;
            // ранг (префикс сервера, например донат-привилегия)
            String prefix = team != null ? team.getPrefix().getString().trim() : "";
            if (!prefix.isEmpty()) {
                String pr = tr.trimToWidth(prefix, 42);
                TextColor tc = team.getPrefix().getStyle().getColor();
                int pc = tc != null ? tc.getRgb() : (team.getColor() != null && team.getColor().getColorValue() != null ? team.getColor().getColorValue() : accent & 0xFFFFFF);
                int pw = tr.getWidth(pr) + 6;
                rr(ctx, tx, ry, tx + pw, ry + 10, 3, al(0x30000000 | pc, rp * e));
                ctx.drawText(tr, pr, tx + 3, ry + 1, al(0xFF000000 | pc, rp * e), false);
                tx += pw + 3;
            }
            int ping = en.getLatency();
            String pg = ping + "мс";
            int pgc = ping < 80 ? 0xFFCDBCFF : ping < 160 ? 0xFFFFE08A : 0xFFFF8AA0;
            int pgw = tr.getWidth(pg);
            ctx.drawText(tr, tr.trimToWidth(name, rx + colW - 12 - pgw - tx - 4), tx, ry + 1, al(nameColor, rp * e), false);
            ctx.drawText(tr, pg, rx + colW - 10 - pgw, ry + 1, al(pgc, rp * e), false);
        }
        ms.pop();
    }
}
