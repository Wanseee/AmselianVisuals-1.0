package com.amselian.visuals;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Экран «Макросы и бинды»: вкладка «Клавиатура» (визуальная клавиатура и мышь, клик по клавише открывает меню),
 * вкладка «Список» (все бинды и макросы с поиском, Ctrl+F) и окно «Новый макрос» (название, клавиша, цепочка сообщений с паузами).
 * Макрос отправляет только текст в чат. Анимации: появление окна и меню, подсветка клавиш, отклик на нажатие, скольжение вкладок.
 */
public final class BindsScreen extends Screen {
    private static final int BG = 0xF0140F20, FIELD = 0xFF1A1428, KEY = 0xFF1E1830, KEY_H = 0xFF30264C, LAV = 0xFFB69CFF, LAV2 = 0xFF9B7FF0;
    private static final int TEXT = 0xFFF1EBFF, MUTED = 0xFF8A82A3, DARK = 0xFF1A1030, ORANGE = 0xFFFF9F43, LINE = 0xFF2A2140, RED = 0xFF4A2A44;

    /** Клавиша на фото клавиатуры: код, подписи (английская и русская раскладка) и положение в долях картинки. */
    private record KZ(int code, String en, String ru, float x, float y, float w, float h) {}

    private static final Identifier KB_TEX = Identifier.of("amselian_visuals", "textures/gui/keyboard.png");
    private static final float KB_ASPECT = 0.4524f;
    private static final KZ[] KEYZ = {
            new KZ(GLFW.GLFW_KEY_ESCAPE, "Esc", "", 0.0372f, 0.1122f, 0.0544f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F1, "F1", "", 0.1550f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F2, "F2", "", 0.2158f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F3, "F3", "", 0.2747f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F4, "F4", "", 0.3336f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F5, "F5", "", 0.4080f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F6, "F6", "", 0.4678f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F7, "F7", "", 0.5267f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F8, "F8", "", 0.5875f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F9, "F9", "", 0.6646f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F10, "F10", "", 0.7235f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F11, "F11", "", 0.7824f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_F12, "F12", "", 0.8413f, 0.1122f, 0.0490f, 0.1202f),
            new KZ(GLFW.GLFW_KEY_GRAVE_ACCENT, "`", "Ё", 0.0390f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_1, "1", "", 0.0979f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_2, "2", "", 0.1568f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_3, "3", "", 0.2158f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_4, "4", "", 0.2747f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_5, "5", "", 0.3336f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_6, "6", "", 0.3926f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_7, "7", "", 0.4515f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_8, "8", "", 0.5104f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_9, "9", "", 0.5694f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_0, "0", "", 0.6283f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_MINUS, "-", "", 0.6872f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_EQUAL, "=", "", 0.7461f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_BACKSPACE, "Bksp", "", 0.8024f, 0.2946f, 0.1024f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_DELETE, "Del", "", 0.9184f, 0.2946f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_TAB, "Tab", "", 0.0390f, 0.4228f, 0.0798f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_Q, "Q", "Й", 0.1296f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_W, "W", "Ц", 0.1886f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_E, "E", "У", 0.2475f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_R, "R", "К", 0.3064f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_T, "T", "Е", 0.3654f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_Y, "Y", "Н", 0.4243f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_U, "U", "Г", 0.4832f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_I, "I", "Ш", 0.5422f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_O, "O", "Щ", 0.6011f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_P, "P", "З", 0.6600f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_LEFT_BRACKET, "[", "Х", 0.7189f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_RIGHT_BRACKET, "]", "Ъ", 0.7779f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_BACKSLASH, "\\", "", 0.8341f, 0.4228f, 0.0707f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_PAGE_UP, "PgUp", "", 0.9184f, 0.4228f, 0.0499f, 0.1122f),
            new KZ(GLFW.GLFW_KEY_CAPS_LOCK, "Caps", "", 0.0372f, 0.5491f, 0.0943f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_A, "A", "Ф", 0.1460f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_S, "S", "Ы", 0.2049f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_D, "D", "В", 0.2638f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_F, "F", "А", 0.3228f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_G, "G", "П", 0.3817f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_H, "H", "Р", 0.4406f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_J, "J", "О", 0.4995f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_K, "K", "Л", 0.5585f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_L, "L", "Д", 0.6174f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_SEMICOLON, ";", "Ж", 0.6763f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_APOSTROPHE, "'", "Э", 0.7353f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_ENTER, "Enter", "", 0.7888f, 0.5491f, 0.1160f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_PAGE_DOWN, "PgDn", "", 0.9184f, 0.5491f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_LEFT_SHIFT, "Shift", "", 0.0408f, 0.6794f, 0.1197f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_Z, "Z", "Я", 0.1750f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_X, "X", "Ч", 0.2339f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_C, "C", "С", 0.2928f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_V, "V", "М", 0.3518f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_B, "B", "И", 0.4107f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_N, "N", "Т", 0.4696f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_M, "M", "Ь", 0.5286f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_COMMA, ",", "Б", 0.5875f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_PERIOD, ".", "Ю", 0.6464f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_SLASH, "/", ".", 0.7053f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_RIGHT_SHIFT, "Shift", "", 0.7616f, 0.6794f, 0.0907f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_UP, "↑", "", 0.8595f, 0.6794f, 0.0471f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_END, "End", "", 0.9184f, 0.6794f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_LEFT_CONTROL, "Ctrl", "", 0.0390f, 0.8096f, 0.0617f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_LEFT_SUPER, "Win", "", 0.1160f, 0.8096f, 0.0571f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_LEFT_ALT, "Alt", "", 0.1886f, 0.8096f, 0.0589f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_SPACE, "Space", "", 0.2611f, 0.8096f, 0.3536f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_RIGHT_ALT, "Alt", "", 0.6283f, 0.8096f, 0.0589f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_RIGHT_CONTROL, "Ctrl", "", 0.7008f, 0.8096f, 0.0635f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_LEFT, "←", "", 0.7960f, 0.8096f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_DOWN, "↓", "", 0.8595f, 0.8096f, 0.0499f, 0.1142f),
            new KZ(GLFW.GLFW_KEY_RIGHT, "→", "", 0.9184f, 0.8096f, 0.0499f, 0.1142f)
    };

    private interface Visit { void at(int code, boolean mouse, String label, int x, int y, int w, int h); }

    private final Screen parent;
    private int x0, y0, ww, wh;
    private int tab = 0;
    private float tabPos = 0;
    private String query = "";
    private boolean searchFocus = false;
    private int scroll = 0;
    private String status = "";
    private long statusUntil = 0;

    private boolean popup = false;
    private int popX, popY, popCode;
    private boolean popMouse;
    private long popAt;
    private final java.util.Map<Integer, Long> pressedAt = new java.util.HashMap<>(), releasedAt = new java.util.HashMap<>();
    private final java.util.Set<Integer> held = new java.util.HashSet<>();
    private float tiltPx = 0f, tiltPy = 0f;
    private long tiltAt = 0;
    private int pulseCode = -1;
    private boolean pulseMouse;
    private long pulseAt;

    private boolean dlg = false;
    private long dlgAt;
    private MacroStore.Macro editing;
    private boolean isNew;
    private String dName = "";
    private final List<String> dText = new ArrayList<>(), dDelay = new ArrayList<>();
    private int dKey = -1, focus = -1;
    private boolean dMouse = false, capture = false;

    public BindsScreen(Screen parent) {
        super(Text.literal("Макросы"));
        this.parent = parent;
    }

    // ---------- вспомогательное ----------
    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private static float ease(float t) { t = Math.max(0f, Math.min(1f, t)); return 1f - (1f - t) * (1f - t) * (1f - t); }

    private static int al(int c, float a) { return (((int) ((c >>> 24) * Math.max(0f, Math.min(1f, a)))) << 24) | (c & 0xFFFFFF); }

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

    private void txt(DrawContext c, String s, int x, int y, int col) { if ((col >>> 24) > 8) c.drawText(textRenderer, s, x, y, col, false); }

    private void ctxt(DrawContext c, String s, int cx, int y, int col) { txt(c, s, cx - textRenderer.getWidth(s) / 2, y, col); }

    private void bold(DrawContext c, String s, int x, int y, int col) {
        if ((col >>> 24) > 8) c.drawText(textRenderer, Text.literal(s).formatted(Formatting.BOLD), x, y, col, false);
    }

    private void setStatus(String s) { status = s; statusUntil = System.currentTimeMillis() + 3200; }

    private void layout() {
        ww = Math.min(width - 12, 600);
        wh = Math.min(height - 12, 300);
        x0 = (width - ww) / 2;
        y0 = (height - wh) / 2;
    }

    private int kbX() { return x0 + 14; }
    /** Ширина клавиатуры: сколько позволяет окно, но так, чтобы по высоте всё помещалось. */
    private int kbW() { return Math.min(ww - 28 - 130, Math.round((wh - 76) / KB_ASPECT)); }
    private int kbH() { return Math.round(kbW() * KB_ASPECT); }
    private int kbY() { return y0 + 36 + Math.max(0, (wh - 44 - kbH()) / 2 - 6); }

    /** Выбор клавиши кликом по экранной клавиатуре или нажатием настоящей: вспышка, наклон и меню клавиши. */
    private void selectKey(int code, boolean mouse, int x, int y, int w, int h, int px, int py) {
        long now = System.currentTimeMillis();
        pulseCode = code; pulseMouse = mouse; pulseAt = now;
        if (!mouse && code == GLFW.GLFW_KEY_ESCAPE) { setStatus("Esc нельзя назначить: он закрывает окна"); return; }
        if (!mouse) { tiltAt = now; tiltPx = x + w / 2f; tiltPy = y + h / 2f; }
        if (mouse && code <= 1) { setStatus("Левая и правая кнопки мыши заняты игрой"); return; }
        popup = true; popCode = code; popMouse = mouse; popAt = now; popX = px; popY = py;
    }

    private void trackKey(int code, boolean mouse, boolean down) {
        if (mouse && code <= 1) return; // левая и правая кнопки нужны для кликов по меню, на модели их не подсвечиваем
        int id = mouse ? 1000 + code : code;
        long now = System.currentTimeMillis();
        if (down) {
            if (held.add(id)) { pressedAt.put(id, now); releasedAt.remove(id); }
        } else if (held.remove(id)) {
            releasedAt.put(id, now);
        }
    }

    /** 0..1: насколько клавиша «горит». Загорается за 60 мс при нажатии и плавно гаснет за 220 мс после отпускания. */
    private float keyLevel(int code, boolean mouse, long now) {
        int id = mouse ? 1000 + code : code;
        Long p = pressedAt.get(id);
        if (p == null) return 0f;
        Long r = releasedAt.get(id);
        if (r == null || r < p) return Math.min(1f, (now - p) / 60f);
        return Math.max(0f, 1f - (now - r) / 220f);
    }

    private static int mixc(int a, int b, float t) {
        int r = 0xFF000000;
        for (int s = 16; s >= 0; s -= 8) {
            int ca = (a >> s) & 255, cb = (b >> s) & 255;
            r |= ((int) (ca + (cb - ca) * t)) << s;
        }
        return r;
    }

    private void forKeys(Visit v) {
        for (KZ k : KEYZ) {
            v.at(k.code(), false, k.en(), kbX() + Math.round(k.x() * kbW()), kbY() + Math.round(k.y() * kbH()), Math.round(k.w() * kbW()), Math.round(k.h() * kbH()));
        }
    }

    private List<String> otherBinds(int code, boolean mouse) {
        List<String> out = new ArrayList<>();
        if (client == null) return out;
        for (KeyBinding kb : client.options.allKeys) {
            try {
                InputUtil.Key bk = KeyBindingHelper.getBoundKeyOf(kb);
                if (bk.getCode() == code && bk.getCategory() == (mouse ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM))
                    out.add(Text.translatable(kb.getTranslationKey()).getString());
            } catch (Exception ignored) {}
        }
        return out;
    }

    private List<MacroStore.Macro> macrosOn(int code, boolean mouse) {
        List<MacroStore.Macro> out = new ArrayList<>();
        for (MacroStore.Macro m : MacroStore.list) if (m.key == code && m.mouse == mouse) out.add(m);
        return out;
    }

    // ---------- окно «Новый макрос» ----------
    private void openDialog(MacroStore.Macro m, int code, boolean mouse) {
        dlg = true; dlgAt = System.currentTimeMillis(); popup = false; capture = false; focus = 0;
        dText.clear(); dDelay.clear();
        if (m == null) {
            editing = new MacroStore.Macro(); isNew = true; dName = ""; dKey = code; dMouse = mouse;
            dText.add(""); dDelay.add("500");
        } else {
            editing = m; isNew = false; dName = m.name; dKey = m.key; dMouse = m.mouse;
            for (MacroStore.Action a : m.actions) { dText.add(a.text); dDelay.add(String.valueOf(a.delay)); }
            if (dText.isEmpty()) { dText.add(""); dDelay.add("500"); }
        }
    }

    private int dw() { return Math.min(ww - 40, 340); }
    private int dh() { return 94 + dText.size() * 24 + 54; }
    private int dx() { return x0 + (ww - dw()) / 2; }
    private int dy() { return y0 + (wh - dh()) / 2; }

    private void createMacro() {
        List<MacroStore.Action> acts = new ArrayList<>();
        for (int i = 0; i < dText.size(); i++) {
            String t = dText.get(i).trim();
            if (t.isEmpty()) continue;
            int d;
            try { d = Integer.parseInt(dDelay.get(i).trim()); } catch (Exception e) { d = 500; }
            boolean last = i == dText.size() - 1;
            d = Math.max(last ? 0 : MacroStore.MIN_DELAY, Math.min(MacroStore.MAX_DELAY, d));
            MacroStore.Action a = new MacroStore.Action();
            a.text = t; a.delay = d;
            acts.add(a);
        }
        if (acts.isEmpty()) { setStatus("Добавь хотя бы одно сообщение или команду"); return; }
        if (isNew && MacroStore.list.size() >= MacroStore.MAX) { setStatus("Не больше " + MacroStore.MAX + " макросов"); return; }
        editing.name = dName.trim().isEmpty() ? "Макрос " + (MacroStore.list.size() + (isNew ? 1 : 0)) : dName.trim();
        editing.key = dKey; editing.mouse = dMouse; editing.actions = acts;
        if (isNew) MacroStore.list.add(editing);
        MacroStore.save();
        dlg = false;
        setStatus(isNew ? "Макрос создан" : "Макрос сохранён");
    }

    private void textField(DrawContext c, int x, int y, int w, int h, String v, String ph, boolean foc, float a) {
        if (foc) rr(c, x - 1, y - 1, x + w + 1, y + h + 1, 6, al(LAV2, a));
        rr(c, x, y, x + w, y + h, 5, al(FIELD, a));
        boolean blink = foc && (System.currentTimeMillis() / 500) % 2 == 0;
        if (v.isEmpty() && !foc) txt(c, ph, x + 5, y + (h - 8) / 2, al(MUTED, a));
        else txt(c, textRenderer.trimToWidth(v + (blink ? "_" : ""), w - 10, true), x + 5, y + (h - 8) / 2, al(TEXT, a));
    }

    private void renderDialog(DrawContext c, int mx, int my) {
        float t = ease((System.currentTimeMillis() - dlgAt) / 160f);
        c.fill(x0, y0, x0 + ww, y0 + wh, al(0xA0000000, t));
        int dx = dx(), dy = dy(), dw = dw(), dh = dh();
        c.getMatrices().push();
        c.getMatrices().translate(dx + dw / 2f, dy + dh / 2f, 0);
        float sc = 0.94f + 0.06f * t;
        c.getMatrices().scale(sc, sc, 1f);
        c.getMatrices().translate(-(dx + dw / 2f), -(dy + dh / 2f), 0);
        rr(c, dx - 1, dy - 1, dx + dw + 1, dy + dh + 1, 11, al(LINE, t));
        rr(c, dx, dy, dx + dw, dy + dh, 10, al(0xFF16111F, t));
        bold(c, isNew ? "Новый макрос" : "Макрос", dx + 12, dy + 10, al(TEXT, t));
        List<OrderedText> lines = textRenderer.wrapLines(Text.literal("Сообщения отправляются в чат по очереди. Пауза выполняется после каждого сообщения."), dw - 24);
        for (int i = 0; i < Math.min(2, lines.size()); i++) c.drawText(textRenderer, lines.get(i), dx + 12, dy + 22 + i * 10, al(MUTED, t), false);
        txt(c, "Название", dx + 12, dy + 44, al(MUTED, t));
        txt(c, "Клавиша", dx + dw - 76, dy + 44, al(MUTED, t));
        textField(c, dx + 12, dy + 54, dw - 96, 16, dName, "Название", focus == 0, t);
        int kx = dx + dw - 76;
        rr(c, kx, dy + 54, kx + 64, dy + 70, 5, al(capture ? LAV2 : 0xFF2A2142, t));
        ctxt(c, capture ? "Нажми..." : textRenderer.trimToWidth(MacroStore.keyName(dKey, dMouse), 58), kx + 32, dy + 58, al(capture ? DARK : TEXT, t));
        txt(c, "Действия", dx + 12, dy + 78, al(MUTED, t));
        for (int i = 0; i < dText.size(); i++) {
            int ry = dy + 90 + i * 24;
            textField(c, dx + 12, ry, dw - 110, 18, dText.get(i), "Команда или сообщение", focus == 1 + 2 * i, t);
            textField(c, dx + dw - 94, ry, 46, 18, dDelay.get(i), "0", focus == 2 + 2 * i, t);
            txt(c, "мс", dx + dw - 46, ry + 5, al(MUTED, t));
            rr(c, dx + dw - 30, ry + 2, dx + dw - 12, ry + 16, 5, al(RED, t));
            ctxt(c, "×", dx + dw - 21, ry + 5, al(TEXT, t));
        }
        int rowsEnd = dy + 90 + dText.size() * 24;
        if (dText.size() < MacroStore.MAX_ACTIONS) {
            boolean h = in(mx, my, dx + 12, rowsEnd + 2, 112, 16);
            rr(c, dx + 12, rowsEnd + 2, dx + 124, rowsEnd + 18, 5, al(h ? 0xFF2C2446 : 0xFF221B36, t));
            txt(c, "+ Добавить действие", dx + 18, rowsEnd + 6, al(TEXT, t));
        }
        int by = rowsEnd + 26;
        if (!isNew) {
            rr(c, dx + 12, by, dx + 70, by + 18, 6, al(RED, t));
            ctxt(c, "Удалить", dx + 41, by + 5, al(TEXT, t));
        }
        rr(c, dx + dw - 142, by, dx + dw - 82, by + 18, 6, al(0xFF2A2142, t));
        ctxt(c, "Отмена", dx + dw - 112, by + 5, al(TEXT, t));
        rr(c, dx + dw - 76, by, dx + dw - 12, by + 18, 6, al(LAV2, t));
        ctxt(c, isNew ? "Создать" : "Сохранить", dx + dw - 44, by + 5, al(DARK, t));
        c.getMatrices().pop();
    }

    private boolean dialogClick(double mx, double my) {
        int dx = dx(), dy = dy(), dw = dw();
        if (!in(mx, my, dx, dy, dw, dh())) { return true; }
        if (capture) { return true; }
        if (in(mx, my, dx + 12, dy + 54, dw - 96, 16)) { focus = 0; return true; }
        if (in(mx, my, dx + dw - 76, dy + 54, 64, 16)) { capture = true; focus = -1; return true; }
        int rowsEnd = dy + 90 + dText.size() * 24;
        for (int i = 0; i < dText.size(); i++) {
            int ry = dy + 90 + i * 24;
            if (in(mx, my, dx + 12, ry, dw - 110, 18)) { focus = 1 + 2 * i; return true; }
            if (in(mx, my, dx + dw - 94, ry, 46, 18)) { focus = 2 + 2 * i; return true; }
            if (in(mx, my, dx + dw - 30, ry + 2, 18, 14)) {
                if (dText.size() > 1) { dText.remove(i); dDelay.remove(i); focus = -1; }
                else { dText.set(0, ""); }
                return true;
            }
        }
        if (dText.size() < MacroStore.MAX_ACTIONS && in(mx, my, dx + 12, rowsEnd + 2, 112, 16)) {
            dText.add(""); dDelay.add("500"); focus = 1 + 2 * (dText.size() - 1);
            return true;
        }
        int by = rowsEnd + 26;
        if (!isNew && in(mx, my, dx + 12, by, 58, 18)) {
            if (Macros.isRunning(editing)) Macros.cancel();
            MacroStore.list.remove(editing); MacroStore.save(); dlg = false; setStatus("Макрос удалён");
            return true;
        }
        if (in(mx, my, dx + dw - 142, by, 60, 18)) { dlg = false; return true; }
        if (in(mx, my, dx + dw - 76, by, 64, 18)) { createMacro(); return true; }
        focus = -1;
        return true;
    }

    // ---------- меню клавиши ----------
    // ---------- мышь: вырезанное фото ----------
    private static final Identifier MOUSE_TEX = Identifier.of("amselian_visuals", "textures/gui/mouse.png");
    private static final int MOUSE_W = 118, MOUSE_H = 60;
    // зоны кнопок в долях картинки (ширина, высота): 0 левая, 1 правая, 2 колесо, 3 и 4 боковые
    private static final float[][][] ZN = {
            {{0.021f, 0.459f}, {0.450f, 0.246f}, {0.467f, 0.628f}, {0.306f, 0.705f}, {0.135f, 0.870f}, {0.052f, 0.802f}, {0.011f, 0.580f}},
            {{0.062f, 0.174f}, {0.440f, 0.029f}, {0.450f, 0.213f}, {0.026f, 0.415f}, {0.021f, 0.362f}},
            {{0.093f, 0.295f}, {0.245f, 0.280f}, {0.245f, 0.442f}, {0.093f, 0.435f}},
            {{0.312f, 0.783f}, {0.459f, 0.720f}, {0.462f, 0.797f}, {0.321f, 0.833f}},
            {{0.483f, 0.705f}, {0.633f, 0.684f}, {0.638f, 0.725f}, {0.489f, 0.768f}}
    };

    private int mcx() { return x0 + ww - 79; }
    private int mLeft() { return mcx() - MOUSE_W / 2; }
    private int mTop() { return kbY() + 36; }

    private float[][] zone(int code) {
        float[][] r = new float[ZN[code].length][];
        for (int i = 0; i < r.length; i++) r[i] = new float[]{mLeft() + ZN[code][i][0] * MOUSE_W, mTop() + ZN[code][i][1] * MOUSE_H};
        return r;
    }

    private static boolean inPoly(float[][] p, double x, double y) {
        boolean in = false;
        for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
            if ((p[i][1] > y) != (p[j][1] > y) && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) in = !in;
        }
        return in;
    }

    private int mouseZoneAt(double mx, double my) {
        int[] order = {2, 3, 4, 0, 1};
        for (int code : order) if (inPoly(zone(code), mx, my)) return code;
        return -1;
    }

    private void fillPoly(DrawContext c, float[][] p, int argb) {
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (float[] q : p) { minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]); }
        for (int y = (int) Math.floor(minY); y <= (int) Math.ceil(maxY); y++) {
            float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
            for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
                float ay = p[i][1], by = p[j][1];
                if ((ay <= y + 0.5f && by > y + 0.5f) || (by <= y + 0.5f && ay > y + 0.5f)) {
                    float x = p[i][0] + (y + 0.5f - ay) / (by - ay) * (p[j][0] - p[i][0]);
                    lo = Math.min(lo, x); hi = Math.max(hi, x);
                }
            }
            if (hi > lo) c.fill(Math.round(lo), y, Math.round(hi), y + 1, argb);
        }
    }

    /** Фото мыши и подсветка кнопок: наведение, нажатие настоящей кнопки, назначенный макрос. */
    private void renderMouse(DrawContext c, int mx, int my, long now) {
        c.drawTexture(RenderLayer::getGuiTextured, MOUSE_TEX, mLeft(), mTop(), 0f, 0f, MOUSE_W, MOUSE_H, MOUSE_W, MOUSE_H);
        int hover = (dlg || popup) ? -1 : mouseZoneAt(mx, my);
        for (int code = 0; code < 5; code++) {
            float[][] z = zone(code);
            float lv = keyLevel(code, true, now);
            if (pulseMouse && pulseCode == code) lv = Math.max(lv, Math.max(0f, 1f - (now - pulseAt) / 350f));
            if (!macrosOn(code, true).isEmpty()) fillPoly(c, z, al(LAV2, 0.5f));
            if (hover == code) fillPoly(c, z, code <= 1 ? 0x30FF8080 : 0x40B69CFF);
            if (lv > 0.02f) fillPoly(c, z, al(LAV, lv * 0.7f));
        }
    }

    private record Pop(String text, int kind, MacroStore.Macro m) {}

    private List<Pop> popItems() {
        List<Pop> out = new ArrayList<>();
        out.add(new Pop("Новый макрос", 0, null));
        for (MacroStore.Macro m : macrosOn(popCode, popMouse)) out.add(new Pop("Макрос: " + m.name, 1, m));
        for (String s : otherBinds(popCode, popMouse)) out.add(new Pop(s, 2, null));
        return out;
    }

    private void renderPopup(DrawContext c, int mx, int my) {
        List<Pop> items = popItems();
        float t = ease((System.currentTimeMillis() - popAt) / 130f);
        int w = 150, h = 8 + items.size() * 15;
        int px = Math.min(popX, x0 + ww - w - 8), py = Math.min(popY, y0 + wh - h - 8);
        c.getMatrices().push();
        c.getMatrices().translate(px, py, 0);
        float sc = 0.9f + 0.1f * t;
        c.getMatrices().scale(sc, sc, 1f);
        rr(c, -1, -1, w + 1, h + 1, 8, al(LINE, t));
        rr(c, 0, 0, w, h, 7, al(0xFF16111F, t));
        for (int i = 0; i < items.size(); i++) {
            Pop p = items.get(i);
            int ry = 4 + i * 15;
            boolean hov = p.kind() != 2 && in(mx, my, px, py + ry, w, 14);
            if (hov) rr(c, 3, ry, w - 3, ry + 14, 5, al(0xFF2C2446, t));
            int col = p.kind() == 0 ? LAV : p.kind() == 1 ? TEXT : MUTED;
            if (p.kind() == 2) rr(c, 7, ry + 5, 11, ry + 9, 2, al(ORANGE, t));
            txt(c, textRenderer.trimToWidth(p.text(), w - 22), p.kind() == 2 ? 15 : 8, ry + 3, al(col, t));
        }
        c.getMatrices().pop();
    }

    private boolean popupClick(double mx, double my) {
        List<Pop> items = popItems();
        int w = 150, h = 8 + items.size() * 15;
        int px = Math.min(popX, x0 + ww - w - 8), py = Math.min(popY, y0 + wh - h - 8);
        for (int i = 0; i < items.size(); i++) {
            Pop p = items.get(i);
            if (p.kind() != 2 && in(mx, my, px, py + 4 + i * 15, w, 14)) {
                if (p.kind() == 0) openDialog(null, popCode, popMouse); else openDialog(p.m(), 0, false);
                return true;
            }
        }
        popup = false;
        return !in(mx, my, px, py, w, h) ? false : true;
    }

    // ---------- рисование ----------
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        layout();
        renderBackground(c, mx, my, delta);
        long now = System.currentTimeMillis();
        rr(c, x0, y0, x0 + ww, y0 + wh, 12, BG);

        boolean back = in(mx, my, x0 + 8, y0 + 8, 52, 18);
        if (back) rr(c, x0 + 8, y0 + 8, x0 + 60, y0 + 26, 6, 0x20FFFFFF);
        txt(c, "‹ Назад", x0 + 14, y0 + 13, TEXT);

        tabPos += (tab - tabPos) * 0.28f;
        rr(c, x0 + 66, y0 + 8, x0 + 66 + 118, y0 + 26, 8, FIELD);
        int pillX = Math.round(x0 + 68 + tabPos * 58), pillW = 58 + Math.round(tabPos * -12);
        rr(c, pillX, y0 + 10, pillX + pillW, y0 + 24, 7, LAV);
        ctxt(c, "Клавиатура", x0 + 66 + 33, y0 + 13, tab == 0 ? DARK : TEXT);
        ctxt(c, "Список", x0 + 66 + 90, y0 + 13, tab == 1 ? DARK : TEXT);

        int sx1 = x0 + ww - 178, sx2 = x0 + ww - 12;
        rr(c, sx1 - (searchFocus ? 1 : 0), y0 + 8 - (searchFocus ? 1 : 0), sx2 + (searchFocus ? 1 : 0), y0 + 26 + (searchFocus ? 1 : 0), 7, searchFocus ? LAV2 : 0x00000000);
        rr(c, sx1, y0 + 8, sx2, y0 + 26, 6, FIELD);
        boolean blink = searchFocus && (now / 500) % 2 == 0;
        txt(c, query.isEmpty() && !searchFocus ? "Поиск биндов" : textRenderer.trimToWidth(query + (blink ? "_" : ""), 110, true), sx1 + 8, y0 + 13, query.isEmpty() ? MUTED : TEXT);
        rr(c, sx2 - 32, y0 + 11, sx2 - 4, y0 + 23, 4, 0xFF2A2140);
        ctxt(c, "Ctrl F", sx2 - 18, y0 + 13, MUTED);

        c.fill(x0 + 10, y0 + 31, x0 + ww - 10, y0 + 32, LINE);

        if (tab == 0) renderKeyboard(c, mx, my, now); else renderList(c, mx, my);

        if (now < statusUntil) ctxt(c, status, x0 + ww / 2, y0 + wh - 16, LAV);
        if (popup && !dlg) renderPopup(c, mx, my);
        if (dlg) renderDialog(c, mx, my);
    }

    /** Подписи клавиши: английская слева сверху, русская справа снизу; у служебных клавиш одна подпись по центру. */
    private void drawLegend(DrawContext c, KZ k, int x, int y, int w, int h, int col) {
        if (k.en().isEmpty()) return;
        if (!k.ru().isEmpty()) {
            c.drawText(textRenderer, k.en(), x + 3, y + 3, col, true);
            c.drawText(textRenderer, k.ru(), x + w - 3 - textRenderer.getWidth(k.ru()), y + h - 11, col == DARK ? DARK : LAV, true);
            return;
        }
        int tw = textRenderer.getWidth(k.en());
        float sc = tw > w - 2 ? (w - 2f) / tw : 1f;
        MatrixStack ms = c.getMatrices();
        ms.push();
        ms.translate(x + w / 2f, y + h / 2f, 0);
        ms.scale(sc, sc, 1f);
        c.drawText(textRenderer, k.en(), -tw / 2, -4, col, true);
        ms.pop();
    }

    private void renderKeyboard(DrawContext c, int mx, int my, long now) {
        // выбранная клавиша «продавливается»: клавиатура на полсекунды чуть сжимается к ней и возвращается
        long el = now - tiltAt;
        float amt = el < 0 || el > 520 ? 0f : (float) Math.sin(Math.PI * el / 520.0);
        MatrixStack ms = c.getMatrices();
        if (amt > 0.001f) {
            ms.push();
            ms.translate(tiltPx, tiltPy, 0);
            float sc = 1f - 0.035f * amt;
            ms.scale(sc, sc, 1f);
            ms.translate(-tiltPx, -tiltPy, 0);
        }
        c.drawTexture(RenderLayer::getGuiTextured, KB_TEX, kbX(), kbY(), 0f, 0f, kbW(), kbH(), kbW(), kbH());
        boolean free = !(dlg || popup);
        for (KZ k : KEYZ) {
            int x = kbX() + Math.round(k.x() * kbW()), y = kbY() + Math.round(k.y() * kbH());
            int w = Math.round(k.w() * kbW()), h = Math.round(k.h() * kbH());
            boolean hov = free && in(mx, my, x, y, w, h);
            boolean bound = !macrosOn(k.code(), false).isEmpty();
            boolean other = !otherBinds(k.code(), false).isEmpty();
            float lv = keyLevel(k.code(), false, now);
            if (hov) rr(c, x, y, x + w, y + h, 3, 0x30FFFFFF);
            if (bound) rr(c, x, y, x + w, y + h, 3, al(LAV2, 0.5f));
            if (lv > 0.02f) {
                rr(c, x - 1, y - 1, x + w + 1, y + h + 1, 4, al(LAV, lv * 0.45f));
                rr(c, x, y, x + w, y + h, 3, al(0xFFE6DDFF, lv * 0.8f));
            }
            drawLegend(c, k, x, y, w, h, lv > 0.5f ? DARK : TEXT);
            if (other) rr(c, x + w - 5, y + 2, x + w - 2, y + 5, 1, ORANGE);
            if (bound) rr(c, x + 3, y + h - 3, x + w - 3, y + h - 1, 1, LAV);
            if (pulseCode == k.code() && !pulseMouse) {
                float p = (now - pulseAt) / 350f;
                if (p < 1f) {
                    int g = Math.round(p * 5);
                    rr(c, x - g, y - g, x + w + g, y + h + g, 3 + g, al(0xFFB69CFF, (1f - p) * 0.35f));
                } else pulseCode = -1;
            }
        }
        if (amt > 0.001f) ms.pop();
        renderMouse(c, mx, my, now);
        ctxt(c, "Мышь", mcx(), mTop() + MOUSE_H + 8, MUTED);
        ctxt(c, "СКМ · М4 · М5", mcx(), mTop() + MOUSE_H + 20, MUTED);
        txt(c, "Нажми на клавишу: создать макрос или посмотреть, что на ней стоит", kbX(), y0 + wh - 32, MUTED);
        rr(c, kbX(), y0 + wh - 17, kbX() + 3, y0 + wh - 14, 1, ORANGE);
        txt(c, "на клавише уже есть бинд Minecraft или мода. Слева сверху английская буква, справа снизу русская", kbX() + 8, y0 + wh - 19, MUTED);
    }

    private record Row(String name, String cat, String key, MacroStore.Macro m) {}

    private List<Row> rows() {
        List<Row> out = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT).trim();
        for (MacroStore.Macro m : MacroStore.list) out.add(new Row(m.name, "Макрос", MacroStore.keyName(m.key, m.mouse), m));
        if (client != null) {
            for (KeyBinding kb : client.options.allKeys) {
                String key = kb.getBoundKeyLocalizedText().getString();
                out.add(new Row(Text.translatable(kb.getTranslationKey()).getString(), Text.translatable(kb.getCategory()).getString(), key, null));
            }
        }
        if (!q.isEmpty()) out.removeIf(r -> !(r.name().toLowerCase(Locale.ROOT).contains(q) || r.cat().toLowerCase(Locale.ROOT).contains(q) || r.key().toLowerCase(Locale.ROOT).contains(q)));
        return out;
    }

    private int listTop() { return y0 + 38; }
    private int listBottom() { return y0 + wh - 22; }

    private void renderList(DrawContext c, int mx, int my) {
        List<Row> rs = rows();
        int top = listTop(), bot = listBottom();
        int max = Math.max(0, rs.size() * 20 - (bot - top));
        scroll = Math.max(0, Math.min(scroll, max));
        c.enableScissor(x0 + 10, top, x0 + ww - 10, bot);
        if (rs.isEmpty()) txt(c, "Ничего не найдено", x0 + 18, top + 6, MUTED);
        for (int i = 0; i < rs.size(); i++) {
            Row r = rs.get(i);
            int y = top + i * 20 - scroll;
            if (y + 18 < top || y > bot) continue;
            boolean hov = in(mx, my, x0 + 12, y, ww - 24, 18) && my >= top && my <= bot && !dlg && !popup;
            if (hov || r.m() != null) rr(c, x0 + 12, y, x0 + ww - 12, y + 18, 6, hov ? 0x26FFFFFF : 0x12FFFFFF);
            rr(c, x0 + 18, y + 6, x0 + 22, y + 10, 2, r.m() != null ? LAV : ORANGE);
            txt(c, textRenderer.trimToWidth(r.name(), ww / 2 - 40), x0 + 28, y + 5, r.m() != null && !r.m().on ? MUTED : TEXT);
            txt(c, textRenderer.trimToWidth(r.cat(), 120), x0 + ww / 2 + 6, y + 5, MUTED);
            String ks = textRenderer.trimToWidth(r.key(), 60);
            int kw = Math.max(26, textRenderer.getWidth(ks) + 10);
            int kx = x0 + ww - 18 - kw - (r.m() != null ? 16 : 0);
            rr(c, kx, y + 2, kx + kw, y + 16, 5, 0xFF2A2142);
            ctxt(c, ks, kx + kw / 2, y + 5, TEXT);
            if (r.m() != null) {
                rr(c, x0 + ww - 32, y + 5, x0 + ww - 20, y + 13, 4, r.m().on ? LAV : 0xFF3A3450);
            }
        }
        c.disableScissor();
        rr(c, x0 + 12, y0 + wh - 17, x0 + 15, y0 + wh - 14, 1, ORANGE);
        txt(c, "Бинды игры и мода меняются в «Управлении». Макросы можно открыть кликом.", x0 + 20, y0 + wh - 19, MUTED);
    }

    // ---------- ввод ----------
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        trackKey(button, true, true);
        layout();
        if (dlg) {
            if (capture) {
                if (button >= 2) { dKey = button; dMouse = true; }
                capture = false;
                return true;
            }
            return dialogClick(mx, my);
        }
        if (popup) { if (popupClick(mx, my)) return true; if (button != 0) return true; }
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (in(mx, my, x0 + 8, y0 + 8, 52, 18)) { close(); return true; }
        if (in(mx, my, x0 + 66, y0 + 8, 60, 18)) { tab = 0; return true; }
        if (in(mx, my, x0 + 126, y0 + 8, 58, 18)) { tab = 1; scroll = 0; return true; }
        if (in(mx, my, x0 + ww - 178, y0 + 8, 166, 18)) { searchFocus = true; if (tab == 0) tab = 1; return true; }
        searchFocus = false;
        if (tab == 0) {
            final boolean[] hit = {false};
            forKeys((code, mouse, label, x, y, w, h) -> {
                if (hit[0] || !in(mx, my, x, y, w, h)) return;
                hit[0] = true;
                selectKey(code, mouse, x, y, w, h, (int) mx + 4, (int) my + 4);
            });
            if (!hit[0]) {
                int z = mouseZoneAt(mx, my);
                if (z >= 0) selectKey(z, true, (int) mx, (int) my, 1, 1, (int) mx + 4, (int) my + 4);
            }
            return true;
        }
        int top = listTop(), bot = listBottom();
        if (my >= top && my <= bot) {
            List<Row> rs = rows();
            for (int i = 0; i < rs.size(); i++) {
                int y = top + i * 20 - scroll;
                Row r = rs.get(i);
                if (r.m() != null && in(mx, my, x0 + ww - 34, y, 16, 18)) { r.m().on = !r.m().on; MacroStore.save(); return true; }
                if (r.m() != null && in(mx, my, x0 + 12, y, ww - 24, 18)) { openDialog(r.m(), 0, false); return true; }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (tab == 1 && !dlg) scroll = Math.max(0, scroll - (int) (v * 18));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (dlg) {
            if (focus == 0 && dName.length() < 24 && chr >= 32 && chr != 127) dName += chr;
            else if (focus >= 1) {
                int i = (focus - 1) / 2;
                if (i < dText.size()) {
                    if ((focus - 1) % 2 == 0) { if (dText.get(i).length() < MacroStore.MAX_LEN && chr >= 32 && chr != 127) dText.set(i, dText.get(i) + chr); }
                    else if (Character.isDigit(chr) && dDelay.get(i).length() < 5) dDelay.set(i, dDelay.get(i) + chr);
                }
            }
            return true;
        }
        if (searchFocus && chr >= 32 && query.length() < 24) { query += chr; scroll = 0; return true; }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        trackKey(keyCode, false, true);
        if (dlg) {
            if (capture) {
                if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
                    boolean clear = keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE;
                    dKey = clear ? -1 : keyCode; dMouse = false;
                }
                capture = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) { dlg = false; return true; }
            if (keyCode == GLFW.GLFW_KEY_TAB) { int n = 1 + 2 * dText.size(); focus = (focus + 1) % n; return true; }
            if (keyCode == GLFW.GLFW_KEY_ENTER) { createMacro(); return true; }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (focus == 0 && !dName.isEmpty()) dName = dName.substring(0, dName.length() - 1);
                else if (focus >= 1) {
                    int i = (focus - 1) / 2;
                    List<String> l = (focus - 1) % 2 == 0 ? dText : dDelay;
                    if (i < l.size() && !l.get(i).isEmpty()) l.set(i, l.get(i).substring(0, l.get(i).length() - 1));
                }
                return true;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_F && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) { searchFocus = true; tab = 1; return true; }
        if (searchFocus) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) { if (!query.isEmpty()) query = query.substring(0, query.length() - 1); return true; }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_ESCAPE) { searchFocus = false; return true; }
        }
        if (tab == 0 && !searchFocus && keyCode != GLFW.GLFW_KEY_ESCAPE) { // нажал настоящую клавишу: она выбирается на экранной клавиатуре
            final boolean[] hit = {false};
            forKeys((code, mouse, label, x, y, w, h) -> {
                if (hit[0] || mouse || code != keyCode) return;
                hit[0] = true;
                selectKey(code, false, x, y, w, h, x + w / 2, y + h);
            });
            if (hit[0]) return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && popup) { popup = false; return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        trackKey(keyCode, false, false);
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        trackKey(button, true, false);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
