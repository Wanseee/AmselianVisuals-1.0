package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** HUD в стиле панелей: рамка с уголками, вкладка-заголовок и скруглённая карточка внутри. */
public final class HudRenderer {
    private static final int CARD = 0xD4121016, TAB = 0xE00C0B10, LINE = 0x33FFFFFF, DOT = 0xFF8A8498;
    private static final int LAV = 0xFFB69CFF, LAV2 = 0xFF9B7FF0, TEXT = 0xFFF1EBFF, SOFT = 0xFFCDBCFF, MUTED = 0xFF8A82A3;
    private static final int PILL = 0x409B7FF0, SLOT = 0xFF1A171F, DARK = 0xFF1A1030;
    private static final int HALO = 0x14B69CFF, RING = 0x30B69CFF;
    private static final int[] MOD_COLORS = {0xFFB69CFF, 0xFFC4A2F8, 0xFFD6A4F0, 0xFFE8A8E4, 0xFFE0A0F0, 0xFFC8ACFF};

    private HudRenderer() {}

    private static final Identifier LOGO = Identifier.of("amselian_visuals", "textures/gui/logo.png");

    /** Примеры зелий: показываются в чате, чтобы элемент можно было перетащить даже без реальных эффектов. */
    private static List<StatusEffectInstance> sampleFx() {
        return List.of(new StatusEffectInstance(StatusEffects.SPEED, 2700, 1), new StatusEffectInstance(StatusEffects.STRENGTH, 2700, 0));
    }

    // ---------- примитивы ----------
    /** Скруглённый прямоугольник с плавной (сглаженной) дугой: край каждой четверти круга считается по покрытию пикселя. */
    private static void rr(DrawContext c, int x1, int y1, int x2, int y2, int r, int col) {
        if (x2 <= x1 || y2 <= y1) return;
        r = Math.min(r, Math.min(x2 - x1, y2 - y1) / 2);
        if (r < 1) { c.fill(x1, y1, x2, y2, col); return; }
        c.fill(x1, y1 + r, x2, y2 - r, col);
        c.fill(x1 + r, y1, x2 - r, y1 + r, col);
        c.fill(x1 + r, y2 - r, x2 - r, y2, col);
        int rgb = col & 0xFFFFFF, alpha = col >>> 24;
        for (int j = 0; j < r; j++) {
            int full = r;
            for (int i = 0; i < r; i++) {
                double dx = r - i - 0.5, dy = r - j - 0.5;
                double cov = Math.max(0, Math.min(1, r - Math.sqrt(dx * dx + dy * dy) + 0.5));
                if (cov >= 1) { full = i; break; }
                if (cov > 0) {
                    int pc = (int) Math.round(alpha * cov) << 24 | rgb;
                    c.fill(x1 + i, y1 + j, x1 + i + 1, y1 + j + 1, pc);
                    c.fill(x2 - i - 1, y1 + j, x2 - i, y1 + j + 1, pc);
                    c.fill(x1 + i, y2 - j - 1, x1 + i + 1, y2 - j, pc);
                    c.fill(x2 - i - 1, y2 - j - 1, x2 - i, y2 - j, pc);
                }
            }
            if (full < r) {
                c.fill(x1 + full, y1 + j, x1 + r, y1 + j + 1, col);
                c.fill(x2 - r, y1 + j, x2 - full, y1 + j + 1, col);
                c.fill(x1 + full, y2 - j - 1, x1 + r, y2 - j, col);
                c.fill(x2 - r, y2 - j - 1, x2 - full, y2 - j, col);
            }
        }
    }

    /** Полупрозрачная вертикальная палочка-разделитель. Возвращает x, с которого можно продолжать текст. */
    private static int separator(DrawContext c, int x, int y, int h) {
        c.fill(x, y + 4, x + 1, y + h - 4, 0x55B69CFF);
        return x + 8;
    }

    private static void keyCell(DrawContext c, TextRenderer tr, int x, int y, int w, int h, String label, boolean on) {
        rr(c, x, y, x + w, y + h, 4, on ? LAV2 : SLOT);
        if (label == null || label.isEmpty()) return;
        String s = tr.trimToWidth(label, w - 2);
        txt(c, tr, s, x + (w - tr.getWidth(s)) / 2, y + (h - 8) / 2 + (h > 16 ? -3 : 0), on ? DARK : TEXT);
    }

    private static void txt(DrawContext c, TextRenderer tr, String s, int x, int y, int col) {
        c.drawText(tr, s, x, y, col, false);
    }

    private static void bold(DrawContext c, TextRenderer tr, String s, int x, int y, int col) {
        c.drawText(tr, Text.literal(s).formatted(Formatting.BOLD), x, y, col, false);
    }

    /** Высота панели с заданной высотой содержимого. */
    private static int ph(String title, int contentH) {
        return (title != null ? 14 : 4) + contentH + 8 + 4;
    }

    /** Мягкая карточка: свечение, тонкий лавандовый контур и скруглённый фон. Содержимое начинается с (x + 8, y + верх + 4). Возвращает высоту панели. */
    private static int panel(DrawContext c, TextRenderer tr, int x, int y, int w, int contentH, String title) {
        int top = title != null ? 14 : 4, cardH = contentH + 8, h = top + cardH + 4;
        rr(c, x - 2, y - 2, x + w + 2, y + h + 2, 10, HALO);
        rr(c, x, y, x + w, y + h, 8, RING);
        rr(c, x + 1, y + 1, x + w - 1, y + h - 1, 7, CARD);
        if (title != null) {
            rr(c, x + 8, y + 6, x + 11, y + 9, 1, LAV);
            txt(c, tr, title, x + 14, y + 4, SOFT);
        }
        return h;
    }

    // ---------- перезарядка предметов: сколько секунд осталось ----------
    private static final float[] CD_PREV = new float[9];
    private static final float[] CD_RATE = new float[9];
    private static long cdLastTick = -1L;

    /** Раз в игровой тик запоминает прогресс перезарядки каждого слота хотбара и скорость его убывания. */
    private static void updateCooldowns(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return;
        long now = mc.world.getTime();
        if (now == cdLastTick) return;
        cdLastTick = now;
        for (int i = 0; i < 9; i++) {
            float p = mc.player.getItemCooldownManager().getCooldownProgress(mc.player.getInventory().getStack(i), 0f);
            if (p <= 0f) { CD_PREV[i] = 0f; CD_RATE[i] = 0f; continue; }
            if (CD_PREV[i] > p) CD_RATE[i] = CD_PREV[i] - p;
            CD_PREV[i] = p;
        }
    }

    /** Сколько секунд осталось до готовности слота, или -1, если скорость ещё не известна. */
    private static float cdSeconds(int i) {
        if (CD_PREV[i] <= 0f || CD_RATE[i] <= 0f) return -1f;
        return CD_PREV[i] / CD_RATE[i] / 20f;
    }

    // ---------- главный рендер ----------
    public static void render(DrawContext ctx, RenderTickCounter tick) {
        HudLayout.beginFrame();
        HudAnim.frame();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AmselianConfig.hud || mc.player == null || mc.options.hudHidden) return;
        if (mc.getDebugHud().shouldShowDebugHud() && !Streamer.hideCoords()) return;
        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        int gap = 6, limit = sh - 40;

        // ===== левая колонка: водяной знак с ником, FPS, зелья, клавиши =====
        int lx = 8, ly = 8;
        boolean sample = mc.currentScreen instanceof ChatScreen; // в чате показываем все элементы, чтобы их можно было двигать
        float pW = HudAnim.p("watermark", AmselianConfig.watermark);
        if (pW > 0.01f) {
            String brand = "Amselian";
            String nick = mc.player.getName().getString();
            PlayerListEntry pe = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()) : null;
            String fps = mc.getCurrentFps() + " FPS", ping = (pe != null ? pe.getLatency() : 0) + " мс";
            int w = 8 + 12 + 5 + tr.getWidth(brand) + 7 + 1 + 7 + tr.getWidth(nick) + 7 + 1 + 7 + tr.getWidth(fps) + 7 + 1 + 7 + tr.getWidth(ping) + 8;
            int h = 18;
            if (ly + h <= limit) {
                HudLayout.enter(ctx, "watermark", lx, ly);
                HudAnim.begin(ctx, pW, lx, ly, w, h);
                rr(ctx, lx, ly, lx + w, ly + h, 6, 0xB8121016);
                ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, lx + 8, ly + 3, 0f, 0f, 12, 12, 20, 20);
                int x = lx + 25;
                bold(ctx, tr, brand, x, ly + 5, TEXT);
                x += tr.getWidth(brand) + 7;
                x = separator(ctx, x, ly, h);
                txt(ctx, tr, nick, x, ly + 5, SOFT);
                x += tr.getWidth(nick) + 7;
                x = separator(ctx, x, ly, h);
                txt(ctx, tr, fps, x, ly + 5, SOFT);
                x += tr.getWidth(fps) + 7;
                x = separator(ctx, x, ly, h);
                txt(ctx, tr, ping, x, ly + 5, TEXT);
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "watermark", lx, ly, w, h);
                ly += Math.round((h + gap) * pW);
            }
        }

        List<StatusEffectInstance> liveFx = new ArrayList<>(mc.player.getStatusEffects());
        if (!liveFx.isEmpty()) HudAnim.lastEffects = liveFx;
        float pF = HudAnim.p("effects", AmselianConfig.effects);
        if (pF > 0.01f) {
            List<StatusEffectInstance> list = !liveFx.isEmpty() ? liveFx : (sample ? sampleFx() : List.<StatusEffectInstance>of());
            int n = Math.max(1, Math.min(5, list.size()));
            int w = 128;
            int h = ph("Зелья", n * 12);
            if (ly + h <= limit) {
                HudLayout.enter(ctx, "effects", lx, ly);
                HudAnim.begin(ctx, pF, lx, ly, w, h);
                panel(ctx, tr, lx, ly, w, n * 12, "Зелья");
                if (list.isEmpty()) txt(ctx, tr, "Нет эффектов", lx + 8, ly + 19, MUTED);
                for (int i = 0; i < Math.min(5, list.size()); i++) {
                    StatusEffectInstance e = list.get(i);
                    int y = ly + 18 + i * 12;
                    String label = tr.trimToWidth(Text.translatable(e.getTranslationKey()).getString(), 72);
                    txt(ctx, tr, label, lx + 8, y + 1, TEXT);
                    if (e.getAmplifier() > 0) txt(ctx, tr, " " + (e.getAmplifier() + 1), lx + 8 + tr.getWidth(label), y + 1, MUTED);
                    String time = e.isInfinite() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, (e.getDuration() / 20) % 60);
                    txt(ctx, tr, time, lx + w - 8 - tr.getWidth(time), y + 1, SOFT);
                }
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "effects", lx, ly, w, h);
                ly += Math.round((h + gap) * pF);
            }
        }

        {
            float pK = HudAnim.p("keys", AmselianConfig.hudKeys);
            int h = ph(null, 80);
            if (pK > 0.01f && ly + h <= limit) {
                HudLayout.enter(ctx, "keys", lx, ly);
                HudAnim.begin(ctx, pK, lx, ly, 80, h);
                panel(ctx, tr, lx, ly, 80, 80, null);
                int cx0 = lx + 8, cy0 = ly + 8;
                var o = mc.options;
                keyCell(ctx, tr, cx0 + 22, cy0, 20, 20, o.forwardKey.getBoundKeyLocalizedText().getString(), o.forwardKey.isPressed());
                keyCell(ctx, tr, cx0, cy0 + 22, 20, 20, o.leftKey.getBoundKeyLocalizedText().getString(), o.leftKey.isPressed());
                keyCell(ctx, tr, cx0 + 22, cy0 + 22, 20, 20, o.backKey.getBoundKeyLocalizedText().getString(), o.backKey.isPressed());
                keyCell(ctx, tr, cx0 + 44, cy0 + 22, 20, 20, o.rightKey.getBoundKeyLocalizedText().getString(), o.rightKey.isPressed());
                boolean lmb = o.attackKey.isPressed(), rmb = o.useKey.isPressed();
                keyCell(ctx, tr, cx0, cy0 + 44, 31, 24, "ЛКМ", lmb);
                keyCell(ctx, tr, cx0 + 33, cy0 + 44, 31, 24, "ПКМ", rmb);
                String lc = String.valueOf(Keystrokes.cps(0)), rc = String.valueOf(Keystrokes.cps(1));
                txt(ctx, tr, lc, cx0 + (31 - tr.getWidth(lc)) / 2, cy0 + 56, lmb ? DARK : MUTED);
                txt(ctx, tr, rc, cx0 + 33 + (31 - tr.getWidth(rc)) / 2, cy0 + 56, rmb ? DARK : MUTED);
                keyCell(ctx, tr, cx0, cy0 + 70, 64, 10, "", o.jumpKey.isPressed());
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "keys", lx, ly, 80, h);
                ly += Math.round((h + gap) * pK);
            }
        }

        // ===== внизу слева: координаты =====
        {
            String xyz = Streamer.hideCoords() ? "скрыто" : (int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ();
            float pC = HudAnim.p("coords", AmselianConfig.coords);
            int w = tr.getWidth(xyz) + 36, h = ph(null, 10);
            int cyc = sh - h - 8;
            if (pC > 0.01f) {
                HudLayout.enter(ctx, "coords", lx, cyc);
                HudAnim.begin(ctx, pC, lx, cyc, w, h);
                panel(ctx, tr, lx, cyc, w, 10, null);
                rr(ctx, lx + 8, cyc + 10, lx + 13, cyc + 15, 2, LAV);
                txt(ctx, tr, xyz, lx + 19, cyc + 9, TEXT);
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "coords", lx, cyc, w, h);
            }
        }

        // ===== внизу по центру: кулдаун атаки и хотбар =====
        {
            updateCooldowns(mc);
            List<Integer> busy = new ArrayList<>();
            for (int i = 0; i < 9; i++) if (CD_PREV[i] > 0f) busy.add(i);
            float pCd = HudAnim.p("cooldown", AmselianConfig.hudCooldown);
            int rows = Math.max(1, busy.size());
            int w = 150, h = ph("Перезарядка", rows * 12);
            int cdx = sw / 2 - w / 2, cdy = sh - 40 - h - gap;
            if (pCd > 0.01f) {
                HudLayout.enter(ctx, "cooldown", cdx, cdy);
                HudAnim.begin(ctx, pCd, cdx, cdy, w, h);
                panel(ctx, tr, cdx, cdy, w, rows * 12, "Перезарядка");
                if (busy.isEmpty()) {
                    txt(ctx, tr, sample ? "Ender Pearl" : "Всё готово", cdx + 8, cdy + 18, sample ? TEXT : MUTED);
                    if (sample) txt(ctx, tr, "0.8 с", cdx + w - 8 - tr.getWidth("0.8 с"), cdy + 18, SOFT);
                } else {
                    for (int r = 0; r < busy.size(); r++) {
                        int slot = busy.get(r);
                        ItemStack st = mc.player.getInventory().getStack(slot);
                        int y = cdy + 18 + r * 12;
                        txt(ctx, tr, tr.trimToWidth(st.getName().getString(), 100), cdx + 8, y + 1, TEXT);
                        float sec = cdSeconds(slot);
                        String t = sec < 0 ? "…" : String.format("%.1f с", sec);
                        txt(ctx, tr, t, cdx + w - 8 - tr.getWidth(t), y + 1, SOFT);
                    }
                }
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "cooldown", cdx, cdy, w, h);
            }
        }
        {
            float pI = HudAnim.p("items", AmselianConfig.hudItems);
            int slotsW = 9 * 20 + 10;
            int ix0 = sw / 2 - slotsW / 2, iy0 = sh - 32;
            if (pI > 0.01f) {
                HudLayout.enter(ctx, "items", ix0, iy0);
                HudAnim.begin(ctx, pI, ix0, iy0, slotsW, 26);
                rr(ctx, ix0, iy0, ix0 + slotsW, iy0 + 26, 6, CARD);
                for (int i = 0; i < 9; i++) {
                    int sx = ix0 + 5 + i * 20, sy = iy0 + 3;
                    rr(ctx, sx, sy, sx + 18, sy + 18, 4, SLOT);
                    ItemStack s = mc.player.getInventory().getStack(i);
                    if (!s.isEmpty()) { ctx.drawItem(s, sx + 1, sy + 1); ctx.drawStackOverlay(tr, s, sx + 1, sy + 1); }
                }
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "items", ix0, iy0, slotsW, 26);
            }
        }

        // ===== правая колонка =====
        int rw = 124, rx = sw - rw - 8, ry = 8;
        // ===== Hot Keys: бинды меню, бега и подкрадывания =====
        {
            float pB = HudAnim.p("binds", AmselianConfig.hudBinds);
            KeyBinding[] keys = {AmselianVisuals.menuKey(), AmselianVisuals.freelookKey(), AmselianVisuals.zoomHold(),
                    AmselianVisuals.zoomToggle(), AmselianVisuals.graffitiKey()};
            String[] names = {"Меню AMSELIAN", "Freelook", "Zoom (удержание)", "Zoom (переключатель)", "Колесо граффити"};
            String[] labels = new String[keys.length];
            int nameW = 0, keyW = 0;
            for (int i = 0; i < keys.length; i++) {
                nameW = Math.max(nameW, tr.getWidth(names[i]));
                if (keys[i] == null) continue;
                labels[i] = tr.trimToWidth(keys[i].getBoundKeyLocalizedText().getString(), 90);
                keyW = Math.max(keyW, tr.getWidth(labels[i]) + 8);
            }
            int h = ph("Hot Keys", keys.length * 12);
            int bw = Math.max(124, 8 + nameW + 12 + keyW + 8);
            int bx = sw - bw - 8;
            if (pB > 0.01f && ry + h <= limit) {
                HudLayout.enter(ctx, "binds", bx, ry);
                HudAnim.begin(ctx, pB, bx, ry, bw, h);
                panel(ctx, tr, bx, ry, bw, keys.length * 12, "Hot Keys");
                for (int i = 0; i < keys.length; i++) {
                    int ry2 = ry + 18 + i * 12;
                    txt(ctx, tr, names[i], bx + 8, ry2 + 1, TEXT);
                    if (keys[i] == null) continue;
                    int kw = tr.getWidth(labels[i]) + 8;
                    rr(ctx, bx + bw - 8 - kw, ry2, bx + bw - 8, ry2 + 11, 3, PILL);
                    txt(ctx, tr, labels[i], bx + bw - 8 - kw + 4, ry2 + 2, 0xFFD6B8FF);
                }
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "binds", bx, ry, bw, h);
                ry += Math.round((h + gap) * pB);
            }
        }
        List<String> mods = new ArrayList<>();
        if (AmselianConfig.hitEffects) mods.add("HitEffects");
        if (AmselianConfig.trails) mods.add("Trails");
        if (AmselianConfig.crosshair) mods.add("Crosshair");
        if (AmselianConfig.sky) mods.add("CustomSky");
        if (AmselianConfig.markers) mods.add("Markers");
        if (AmselianConfig.friends) mods.add("Friends");
        if (AmselianConfig.prediction) mods.add("Prediction");
        if (AmselianConfig.handGlow) mods.add("HandGlow");
        if (AmselianConfig.targetEsp) mods.add("TargetESP");
        if (AmselianConfig.fullbright) mods.add("Fullbright");
        if (AmselianConfig.hbPlayer || AmselianConfig.hbMob || AmselianConfig.hbItem) mods.add("Hitbox");
        if (AmselianConfig.optimization) mods.add("Optimization");
        if (AmselianConfig.autoSprint) mods.add("AutoSprint");
        if (AmselianConfig.itemPhysics) mods.add("ItemPhysics");
        if (AmselianConfig.jumpCircle) mods.add("JumpCircle");
        if (AmselianConfig.blockOutline) mods.add("BlockOutline");
        if (AmselianConfig.damageNumbers) mods.add("DamageNumbers");
        if (AmselianConfig.customGlint) mods.add("CustomGlint");
        if (AmselianConfig.freelook) mods.add("Freelook");
        if (AmselianConfig.chinaHat) mods.add("ChinaHat");
        mods.add("Interface");
        mods.sort(Comparator.comparingInt((String m) -> tr.getWidth(m)).reversed());
        int mlw = 0, mly0 = 8;
        for (String mm : mods) mlw = Math.max(mlw, tr.getWidth(mm) + 10);
        if (AmselianConfig.moduleList) {
            HudLayout.enter(ctx, "modules", sw - 8 - mlw, mly0);
            for (int i = 0; i < mods.size(); i++) {
                String m = mods.get(i);
                int mw = tr.getWidth(m) + 10;
                rr(ctx, sw - 8 - mw, ry, sw - 8, ry + 12, 4, CARD);
                ctx.fill(sw - 8, ry + 1, sw - 6, ry + 11, MOD_COLORS[i % MOD_COLORS.length]);
                txt(ctx, tr, m, sw - 8 - mw + 5, ry + 2, TEXT);
                ry += 14;
            }
            ry += 4;
            HudLayout.leave(ctx, "modules", sw - 8 - mlw, mly0, mlw, ry - mly0);
        }
        LivingEntity liveT = mc.targetedEntity instanceof LivingEntity lt && lt.isAlive() ? lt : null;
        if (liveT != null) HudAnim.lastTarget = liveT;
        float pT = HudAnim.p("target", AmselianConfig.target && (liveT != null || sample));
        LivingEntity t = liveT != null ? liveT : (sample ? mc.player : HudAnim.lastTarget);
        if (pT > 0.01f && t != null) {
            int h = ph("Цель", 30);
            if (ry + h <= limit) {
                HudLayout.enter(ctx, "target", rx, ry);
                HudAnim.begin(ctx, pT, rx, ry, rw, h);
                panel(ctx, tr, rx, ry, rw, 30, "Цель");
                int cx = rx + 8, cy = ry + 18;
                rr(ctx, cx, cy, cx + 26, cy + 26, 6, t instanceof PlayerEntity ? LAV : 0xFF5AA03E);
                String nm = t.getName().getString();
                if (!nm.isEmpty()) bold(ctx, tr, nm.substring(0, 1).toUpperCase(), cx + 13 - tr.getWidth(nm.substring(0, 1)) / 2, cy + 9, DARK);
                int nx = cx + 32;
                String hp = String.format("%.1f", t.getHealth());
                txt(ctx, tr, tr.trimToWidth(nm, rw - 16 - 32 - tr.getWidth(hp) - 4), nx, cy + 1, TEXT);
                txt(ctx, tr, hp, rx + rw - 8 - tr.getWidth(hp), cy + 1, SOFT);
                EquipmentSlot[] es = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < es.length; i++) {
                    rr(ctx, nx + i * 10, cy + 11, nx + i * 10 + 7, cy + 18, 2, t.getEquippedStack(es[i]).isEmpty() ? 0xFF3A3450 : LAV);
                }
                int bx2 = rx + rw - 8;
                rr(ctx, nx, cy + 20, bx2, cy + 26, 3, 0xFF26212E);
                float ratio = Math.min(1f, Math.max(0f, t.getHealth() / Math.max(1f, t.getMaxHealth())));
                rr(ctx, nx, cy + 20, nx + Math.max(4, (int) ((bx2 - nx) * ratio)), cy + 26, 3, LAV);
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "target", rx, ry, rw, h);
                ry += Math.round((h + gap) * pT);
            }
        }
        List<PlayerEntity> liveMates = new ArrayList<>();
        if (AmselianConfig.hudTeam && mc.world != null) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p != mc.player && p.isTeammate(mc.player) && liveMates.size() < 4) liveMates.add(p);
            }
        }
        if (!liveMates.isEmpty()) HudAnim.lastMates = liveMates;
        float pM = HudAnim.p("team", AmselianConfig.hudTeam && (!liveMates.isEmpty() || sample));
        if (pM > 0.01f && (HudAnim.lastMates != null || sample)) {
            List<PlayerEntity> mates = (HudAnim.lastMates != null && !HudAnim.lastMates.isEmpty()) ? HudAnim.lastMates : List.<PlayerEntity>of(mc.player);
            if (!mates.isEmpty()) {
                int h = ph("Команда", mates.size() * 12);
                if (ry + h <= limit) {
                    HudLayout.enter(ctx, "team", rx, ry);
                    HudAnim.begin(ctx, pM, rx, ry, rw, h);
                    panel(ctx, tr, rx, ry, rw, mates.size() * 12, "Команда");
                    for (int i = 0; i < mates.size(); i++) {
                        PlayerEntity p = mates.get(i);
                        int y = ry + 18 + i * 12;
                        rr(ctx, rx + 8, y + 3, rx + 13, y + 8, 2, LAV);
                        txt(ctx, tr, tr.trimToWidth(p.getName().getString(), 44), rx + 17, y + 1, TEXT);
                        if (!p.isAlive()) {
                            txt(ctx, tr, "Мёртв", rx + rw - 8 - tr.getWidth("Мёртв"), y + 1, MUTED);
                        } else {
                            int filled = Math.round(7 * Math.min(1f, p.getHealth() / Math.max(1f, p.getMaxHealth())));
                            String hp = String.valueOf((int) p.getHealth());
                            int sx = rx + rw - 8 - tr.getWidth(hp) - 4 - 7 * 5;
                            for (int s = 0; s < 7; s++) ctx.fill(sx + s * 5, y + 2, sx + s * 5 + 3, y + 9, s < filled ? 0xFFE57BD8 : 0xFFF1EBFF);
                            txt(ctx, tr, hp, rx + rw - 8 - tr.getWidth(hp), y + 1, MUTED);
                        }
                    }
                    HudAnim.end(ctx);
                    HudLayout.leave(ctx, "team", rx, ry, rw, h);
                    ry += Math.round((h + gap) * pM);
                }
            }
        }

        // ===== инвентарь: 3 ряда основного инвентаря без хотбара, угол выбирается в настройках =====
        float pV = HudAnim.p("inventory", AmselianConfig.hudInventory);
        if (pV > 0.01f) {
            int iw = 9 * 18 + 16, ih = ph("Инвентарь", 54);
            int m = AmselianConfig.inventoryHudMode;
            boolean right = m == 0 || m == 2, bottom = m == 0 || m == 1;
            int ix = right ? sw - iw - 28 : 28, iy = bottom ? sh - ih - 6 : 28;
            {
                HudLayout.enter(ctx, "inventory", ix, iy);
                HudAnim.begin(ctx, pV, ix, iy, iw, ih);
                panel(ctx, tr, ix, iy, iw, 54, "Инвентарь");
                for (int r = 0; r < 3; r++) {
                    for (int c = 0; c < 9; c++) {
                        int sx = ix + 8 + c * 18, sy = iy + 18 + r * 18;
                        rr(ctx, sx, sy, sx + 17, sy + 17, 4, SLOT);
                        ItemStack s = mc.player.getInventory().getStack(9 + r * 9 + c);
                        if (!s.isEmpty()) { ctx.drawItem(s, sx + 1, sy + 1); ctx.drawStackOverlay(tr, s, sx + 1, sy + 1); }
                    }
                }
            HudAnim.end(ctx);
            HudLayout.leave(ctx, "inventory", ix, iy, iw, 80);
            }
        }

        // ===== броня (правый нижний угол) =====
        float pA = HudAnim.p("armor", AmselianConfig.armor);
        if (pA > 0.01f) {
            HudLayout.enter(ctx, "armor", sw - 22, sh - 90);
            HudAnim.begin(ctx, pA, sw - 22, sh - 90, 22, 72);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                ItemStack s = mc.player.getEquippedStack(slots[i]);
                if (s.isEmpty()) continue;
                int ax = sw - 22, ay = sh - 90 + i * 18;
                rr(ctx, ax - 2, ay - 1, ax + 18, ay + 17, 4, CARD);
                ctx.drawItem(s, ax, ay);
                ctx.drawStackOverlay(tr, s, ax, ay);
            }
            HudAnim.end(ctx);
            HudLayout.leave(ctx, "armor", sw - 22, sh - 90, 22, 72);
        }
    }
}
