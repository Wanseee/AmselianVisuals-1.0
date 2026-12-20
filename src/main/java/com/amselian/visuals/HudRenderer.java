package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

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

    // ---------- примитивы ----------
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

        // ===== левая колонка =====
        int lx = 8, ly = 8;
        float pW = HudAnim.p("watermark", AmselianConfig.watermark);
        float pS = HudAnim.p("wmstats", AmselianConfig.watermark);
        {
            String brand = "AMSELIAN";
            int h = ph(null, 14);
            if (pW > 0.01f && ly + h <= limit) {
                HudLayout.enter(ctx, "watermark", lx, ly);
                HudAnim.begin(ctx, pW, lx, ly, tr.getWidth(brand) + 36, 14);
                panel(ctx, tr, lx, ly, tr.getWidth(brand) + 36, 14, null);
                int cx = lx + 8, cy = ly + 8;
                rr(ctx, cx, cy, cx + 14, cy + 14, 4, LAV2);
                bold(ctx, tr, "A", cx + (14 - tr.getWidth("A")) / 2 + 1, cy + 3, DARK);
                bold(ctx, tr, brand, cx + 20, cy + 3, TEXT);
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "watermark", lx, ly, tr.getWidth(brand) + 36, 14);
                ly += Math.round((h + gap) * pW);
            }
            PlayerListEntry e = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()) : null;
            String name = "AMSELIAN VISUALS", fps = mc.getCurrentFps() + "fps", ping = (e != null ? e.getLatency() : 0) + "ms";
            int cw = 10 + tr.getWidth(name) + 12 + tr.getWidth(fps) + 12 + tr.getWidth(ping);
            h = ph(null, 10);
            if (pS > 0.01f && ly + h <= limit) {
                HudLayout.enter(ctx, "wmstats", lx, ly);
                HudAnim.begin(ctx, pS, lx, ly, cw + 16, 10);
                panel(ctx, tr, lx, ly, cw + 16, 10, null);
                int cx = lx + 8, cy = ly + 8;
                rr(ctx, cx, cy + 2, cx + 5, cy + 7, 2, LAV);
                txt(ctx, tr, name, cx + 10, cy + 1, TEXT);
                txt(ctx, tr, fps, cx + 10 + tr.getWidth(name) + 12, cy + 1, SOFT);
                txt(ctx, tr, ping, cx + 10 + tr.getWidth(name) + 12 + tr.getWidth(fps) + 12, cy + 1, SOFT);
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "wmstats", lx, ly, cw + 16, 10);
                ly += Math.round((h + gap) * pS);
            }
        }
        {
            float pC = HudAnim.p("coords", AmselianConfig.coords);
            String xyz = Streamer.hideCoords() ? "скрыто" : (int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ();
            int h = ph(null, 10);
            if (pC > 0.01f && ly + h <= limit) {
                HudLayout.enter(ctx, "coords", lx, ly);
                HudAnim.begin(ctx, pC, lx, ly, tr.getWidth(xyz) + 36, 10);
                panel(ctx, tr, lx, ly, tr.getWidth(xyz) + 36, 10, null);
                rr(ctx, lx + 8, ly + 10, lx + 13, ly + 15, 2, LAV);
                txt(ctx, tr, xyz, lx + 19, ly + 9, TEXT);
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "coords", lx, ly, tr.getWidth(xyz) + 36, 10);
                ly += Math.round((h + gap) * pC);
            }
        }
        {
            float pB = HudAnim.p("binds", AmselianConfig.hudBinds);
            KeyBinding[] keys = {AmselianVisuals.menuKey(), mc.options.sprintKey, mc.options.sneakKey};
            String[] names = {"Меню AMSELIAN", "Бег", "Подкрадывание"};
            String[] labels = new String[keys.length];
            int nameW = 0, keyW = 0;
            for (int i = 0; i < keys.length; i++) {
                nameW = Math.max(nameW, tr.getWidth(names[i]));
                if (keys[i] == null) continue;
                labels[i] = tr.trimToWidth(keys[i].getBoundKeyLocalizedText().getString(), 90);
                keyW = Math.max(keyW, tr.getWidth(labels[i]) + 8);
            }
            int h = ph("Список биндов", keys.length * 12);
            if (pB > 0.01f && ly + h <= limit) {
                int w = Math.max(124, 8 + nameW + 12 + keyW + 8);
                HudLayout.enter(ctx, "binds", lx, ly);
                HudAnim.begin(ctx, pB, lx, ly, w, h);
                panel(ctx, tr, lx, ly, w, keys.length * 12, "Список биндов");
                for (int i = 0; i < keys.length; i++) {
                    int ry = ly + 18 + i * 12;
                    txt(ctx, tr, names[i], lx + 8, ry + 1, TEXT);
                    if (keys[i] == null) continue;
                    int kw = tr.getWidth(labels[i]) + 8;
                    rr(ctx, lx + w - 8 - kw, ry, lx + w - 8, ry + 11, 3, PILL);
                    txt(ctx, tr, labels[i], lx + w - 8 - kw + 4, ry + 2, 0xFFD6B8FF);
                }
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "binds", lx, ly, w, h);
                ly += Math.round((h + gap) * pB);
            }
        }
        {
            float pI = HudAnim.p("items", AmselianConfig.hudItems);
            int h = ph("Предметы", 22);
            if (pI > 0.01f && ly + h <= limit) {
                HudLayout.enter(ctx, "items", lx, ly);
                HudAnim.begin(ctx, pI, lx, ly, 4 * 22 + 16, h);
                panel(ctx, tr, lx, ly, 4 * 22 + 16, 22, "Предметы");
                for (int i = 0; i < 4; i++) {
                    int sx = lx + 8 + i * 22, sy = ly + 18;
                    rr(ctx, sx, sy, sx + 20, sy + 20, 5, SLOT);
                    ItemStack s = mc.player.getInventory().getStack(i);
                    if (!s.isEmpty()) { ctx.drawItem(s, sx + 2, sy + 2); ctx.drawStackOverlay(tr, s, sx + 2, sy + 2); }
                    rr(ctx, sx - 2, sy - 2, sx + 7, sy + 8, 3, 0xFF2A2534);
                    txt(ctx, tr, String.valueOf(i + 1), sx, sy - 1, SOFT);
                }
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "items", lx, ly, 4 * 22 + 16, h);
                ly += Math.round((h + gap) * pI);
            }
        }
        {
            float pCd = HudAnim.p("cooldown", AmselianConfig.hudCooldown);
            int h = ph(null, 38);
            if (pCd > 0.01f && ly + h <= limit) {
                HudLayout.enter(ctx, "cooldown", lx, ly);
                HudAnim.begin(ctx, pCd, lx, ly, 56, h);
                panel(ctx, tr, lx, ly, 56, 38, null);
                float p = Math.max(0f, Math.min(1f, mc.player.getAttackCooldownProgress(0f)));
                int cx = lx + 28, cy = ly + 8 + 19;
                for (int d = 0; d < 360; d += 4) {
                    double a = Math.toRadians(d - 90);
                    int px = cx + (int) Math.round(Math.cos(a) * 15), py = cy + (int) Math.round(Math.sin(a) * 15);
                    ctx.fill(px - 1, py - 1, px + 2, py + 2, d < p * 360 ? LAV : 0xFF2A2534);
                }
                String pct = (int) (p * 100) + "%";
                txt(ctx, tr, pct, cx - tr.getWidth(pct) / 2 + 1, cy - 3, TEXT);
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "cooldown", lx, ly, 56, h);
                ly += Math.round((h + gap) * pCd);
            }
        }

        // ===== клавиши (Keystrokes) =====
        {
            float pK = HudAnim.p("keys", AmselianConfig.hudKeys);
            int h = ph(null, 80);
            int ky = Math.max(ly, sh / 2 - h / 2);
            if (pK > 0.01f && ky + h <= limit) {
                HudLayout.enter(ctx, "keys", lx, ky);
                HudAnim.begin(ctx, pK, lx, ky, 80, h);
                panel(ctx, tr, lx, ky, 80, 80, null);
                int cx0 = lx + 8, cy0 = ky + 8;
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
                HudLayout.leave(ctx, "keys", lx, ky, 80, h);
            }
        }

        // ===== правая колонка =====
        int rw = 124, rx = sw - rw - 8, ry = 8;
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
        float pT = HudAnim.p("target", AmselianConfig.target && liveT != null);
        LivingEntity t = HudAnim.lastTarget;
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
        List<StatusEffectInstance> liveFx = new ArrayList<>(mc.player.getStatusEffects());
        if (!liveFx.isEmpty()) HudAnim.lastEffects = liveFx;
        float pF = HudAnim.p("effects", AmselianConfig.effects && !liveFx.isEmpty());
        if (pF > 0.01f && HudAnim.lastEffects != null) {
            List<StatusEffectInstance> list = HudAnim.lastEffects;
            int n = Math.min(5, list.size());
            int h = ph("Эффекты", n * 12);
            if (ry + h <= limit) {
                HudLayout.enter(ctx, "effects", rx, ry);
                HudAnim.begin(ctx, pF, rx, ry, rw, h);
                panel(ctx, tr, rx, ry, rw, n * 12, "Эффекты");
                for (int i = 0; i < n; i++) {
                    StatusEffectInstance e = list.get(i);
                    int y = ry + 18 + i * 12;
                    rr(ctx, rx + 8, y + 1, rx + 16, y + 9, 2, 0xFF000000 | e.getEffectType().value().getColor());
                    String label = tr.trimToWidth(Text.translatable(e.getTranslationKey()).getString(), 58);
                    txt(ctx, tr, label, rx + 20, y + 1, TEXT);
                    if (e.getAmplifier() > 0) txt(ctx, tr, String.valueOf(e.getAmplifier() + 1), rx + 22 + tr.getWidth(label), y + 1, MUTED);
                    String time = e.isInfinite() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, (e.getDuration() / 20) % 60);
                    int tw = tr.getWidth(time) + 8;
                    rr(ctx, rx + rw - 8 - tw, y, rx + rw - 8, y + 11, 3, PILL);
                    txt(ctx, tr, time, rx + rw - 8 - tw + 4, y + 2, 0xFFD6B8FF);
                }
                HudAnim.end(ctx);
                HudLayout.leave(ctx, "effects", rx, ry, rw, h);
                ry += Math.round((h + gap) * pF);
            }
        }
        List<PlayerEntity> liveMates = new ArrayList<>();
        if (AmselianConfig.hudTeam && mc.world != null) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p != mc.player && p.isTeammate(mc.player) && liveMates.size() < 4) liveMates.add(p);
            }
        }
        if (!liveMates.isEmpty()) HudAnim.lastMates = liveMates;
        float pM = HudAnim.p("team", AmselianConfig.hudTeam && !liveMates.isEmpty());
        if (pM > 0.01f && HudAnim.lastMates != null) {
            List<PlayerEntity> mates = HudAnim.lastMates;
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
