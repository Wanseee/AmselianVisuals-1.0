package com.amselian.visuals;

import net.minecraft.util.math.MathHelper;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Меню: боковая панель с вкладками, поиск и список модулей с переключателями. */
public class ConfigScreen extends Screen {
    /** Настройки модуля: цвет и режим. */
    private record Opts(IntSupplier color, IntConsumer setColor, IntSupplier mode, IntConsumer setMode, String[] modes, boolean rainbow) {
        Opts(IntSupplier color, IntConsumer setColor, IntSupplier mode, IntConsumer setMode, String[] modes) {
            this(color, setColor, mode, setMode, modes, false);
        }
    }

    private record Mod(String tab, String name, String desc, BooleanSupplier get, Consumer<Boolean> set, Runnable action, Opts opts) {
        Mod(String tab, String name, String desc, BooleanSupplier get, Consumer<Boolean> set, Runnable action) {
            this(tab, name, desc, get, set, action, null);
        }
    }

    private static final int[] PALETTE = {0xB69CFF, 0xE4D9FF, 0xF0C6FF, 0x8D80FF, 0xFF8AE6, 0x7A5CE6, 0x9FE3E3, 0xFFFFFF};

    private static final String[] TABS = {"Visuals", "HUD", "Utilities", "Markers", "Friends", "Configs", "Macros"};
    private static final int SW = 112;
    private static final String[] TAB_NAMES = {"Визуалы", "Интерфейс", "Утилиты", "Метки", "Друзья", "Конфиги", "Макросы"};
    private static final Identifier LOGO = Identifier.of("amselian_visuals", "textures/gui/logo.png");
    private static final int BG = 0xF0140F20, SIDE = 0xFF100B19, FIELD = 0xFF1A1428, LAV = 0xFFB69CFF, LAV2 = 0xFF9B7FF0;
    private static final int TEXT = 0xFFF1EBFF, MUTED = 0xFF8A82A3, NAV = 0xFFB8B0D0, DARK = 0xFF1A1030, LINE = 0xFF241C34;

    private final Screen parent;
    private final List<Mod> mods = new ArrayList<>();
    private int tab = 1;
    private String query = "";
    private boolean searchFocus = false;
    private int scroll = 0;
    private int x0, y0, ww, wh;
    private Mod settings = null;
    // Время открытия окна и панели настроек: по нему считается плавная анимация.
    private long openedAt = System.currentTimeMillis();
    private long settingsAt = 0L;
    private static float anim(long since) { return Math.min(1f, (System.currentTimeMillis() - since) / 220f); }
    // Полная палитра: оттенок, насыщенность, яркость (0..1) и что сейчас тянем мышью (0 — ничего, 1 — квадрат, 2 — полоска).
    private boolean picker = false;
    private float pH = 0f, pS = 0f, pV = 1f;
    private int pDrag = 0;
    private boolean nameFocus = false;
    private String cfgName = "";
    private List<String> saved = new ArrayList<>();
    private String status = "";
    private long statusUntil = 0;
    private int mFocus = -1; // 0 название, 1..3 X Y Z
    private final String[] mf = {"", "", "", ""};
    private boolean fFocus = false;
    private boolean nickFocus = false;
    private String fName = "";

    public ConfigScreen(Screen parent) {
        super(Text.literal("AMSELIAN VISUALS"));
        this.parent = parent;
        mods.add(new Mod("Visuals", "Hit Effects", "Частицы при попадании по цели", () -> AmselianConfig.hitEffects, v -> AmselianConfig.hitEffects = v, null,
                new Opts(() -> AmselianConfig.hitColor, c -> AmselianConfig.hitColor = c, () -> AmselianConfig.hitMode, m -> AmselianConfig.hitMode = m, new String[]{"Пыль", "Искры", "Смешанный"})));
        mods.add(new Mod("Visuals", "Trails", "След за игроком при движении", () -> AmselianConfig.trails, v -> AmselianConfig.trails = v, null,
                new Opts(() -> AmselianConfig.trailColor, c -> AmselianConfig.trailColor = c, () -> AmselianConfig.trailMode, m -> AmselianConfig.trailMode = m, new String[]{"Пыль", "Искры", "Свечение"})));
        mods.add(new Mod("Visuals", "Crosshair", "Свой прицел с подсветкой цели", () -> AmselianConfig.crosshair, v -> AmselianConfig.crosshair = v, null,
                new Opts(() -> AmselianConfig.crossColor, c -> AmselianConfig.crossColor = c, () -> AmselianConfig.crossMode, m -> AmselianConfig.crossMode = m, new String[]{"Зазор", "Точка", "Крест"})));
        mods.add(new Mod("Visuals", "Custom Sky", "Лавандовый оттенок неба", () -> AmselianConfig.sky, v -> AmselianConfig.sky = v, null,
                new Opts(() -> AmselianConfig.skyColor, c -> AmselianConfig.skyColor = c, () -> AmselianConfig.skyMode, m -> AmselianConfig.skyMode = m, new String[]{"Мягко", "Средне", "Сильно", "Северное сияние"})));
        mods.add(new Mod("Visuals", "Title Screen", "Своё главное меню AMSELIAN", () -> AmselianConfig.titleScreen, v -> AmselianConfig.titleScreen = v, null));
        mods.add(new Mod("Visuals", "Markers", "Метки в мире на экране", () -> AmselianConfig.markers, v -> AmselianConfig.markers = v, null));
        mods.add(new Mod("Visuals", "Friend Crystal", "Кристалл над головой друзей", () -> AmselianConfig.friends, v -> AmselianConfig.friends = v, null,
                new Opts(() -> AmselianConfig.friendColor, c -> AmselianConfig.friendColor = c, () -> AmselianConfig.friendMode, m -> AmselianConfig.friendMode = m, new String[]{"Кристалл", "Ромб", "Звезда"})));
        mods.add(new Mod("Visuals", "Prediction", "Траектория стрел, снежков и других снарядов", () -> AmselianConfig.prediction, v -> AmselianConfig.prediction = v, null,
                new Opts(() -> AmselianConfig.predColor, c -> AmselianConfig.predColor = c, () -> AmselianConfig.predMode, m -> AmselianConfig.predMode = m, new String[]{"Мои", "Все"})));
        mods.add(new Mod("Utilities", "Aspect Ratio", "Соотношение сторон мира; руки не растягиваются", () -> AmselianConfig.aspect, v -> AmselianConfig.aspect = v, null,
                new Opts(null, null, () -> AmselianConfig.aspectMode, m -> AmselianConfig.aspectMode = m, AspectRatio.NAMES)));
        mods.add(new Mod("Visuals", "Globals", "Буква A над ником всех, кто играет с AMSELIAN (отправляет только твой ник на сервер Globals)", () -> AmselianConfig.globals, v -> AmselianConfig.globals = v, null,
                new Opts(() -> AmselianConfig.globalsColor, c -> AmselianConfig.globalsColor = c, () -> AmselianConfig.globalsMode, m -> AmselianConfig.globalsMode = m, Globals.MODES)));
        mods.add(new Mod("Visuals", "Graffiti", "Колесо граффити на любой кнопке (назначь в Управлении): выбери картинку и отпусти клавишу", () -> AmselianConfig.graffiti, v -> AmselianConfig.graffiti = v, null,
                new Opts(null, null, () -> AmselianConfig.graffitiMode, m -> AmselianConfig.graffitiMode = m, Graffiti.SIZES)));
        mods.add(new Mod("Visuals", "Custom Glint", "Свой цвет и режим подсветки зачарований", () -> AmselianConfig.customGlint, v -> AmselianConfig.customGlint = v, null,
                new Opts(() -> AmselianConfig.glintColor, c -> AmselianConfig.glintColor = c, () -> AmselianConfig.glintMode, m -> AmselianConfig.glintMode = m,
                        new String[]{"Цвет", "Радуга", "Пульс", "Градиент", "Искры"})));
        mods.add(new Mod("Visuals", "Damage Numbers", "Всплывающие числа урона над целью", () -> AmselianConfig.damageNumbers, v -> AmselianConfig.damageNumbers = v, null,
                new Opts(() -> AmselianConfig.dmgColor, c -> AmselianConfig.dmgColor = c, () -> AmselianConfig.dmgMode, m -> AmselianConfig.dmgMode = m,
                        new String[]{"Мои удары", "Все"}, true)));
        mods.add(new Mod("Visuals", "Block Outline", "Подсветка блока под прицелом: цвет, космос, плазма", () -> AmselianConfig.blockOutline, v -> AmselianConfig.blockOutline = v, null,
                new Opts(() -> AmselianConfig.outlineColor, c -> AmselianConfig.outlineColor = c, () -> AmselianConfig.outlineMode, m -> AmselianConfig.outlineMode = m,
                        new String[]{"Цвет", "Пульс", "Радуга", "Космос", "Плазма", "Огонь"})));
        mods.add(new Mod("Visuals", "Jump Circle", "Круги при прыжке: режимы, цвет и радуга", () -> AmselianConfig.jumpCircle, v -> AmselianConfig.jumpCircle = v, null,
                new Opts(() -> AmselianConfig.jumpColor, c -> AmselianConfig.jumpColor = c, () -> AmselianConfig.jumpMode, m -> AmselianConfig.jumpMode = m,
                        new String[]{"Кольцо", "Двойное", "Волна", "Сегменты", "Диск"}, true)));
        mods.add(new Mod("Visuals", "Hand Glow", "Свечение вокруг предмета в руке", () -> AmselianConfig.handGlow, v -> AmselianConfig.handGlow = v, null,
                new Opts(() -> AmselianConfig.handGlowColor, c -> AmselianConfig.handGlowColor = c, () -> AmselianConfig.handGlowMode, m -> AmselianConfig.handGlowMode = m, new String[]{"Цвет", "Радуга"})));
        String[] hbModes = {"Рамка", "Заливка", "Углы"};
        mods.add(new Mod("Utilities", "Player Hitbox", "Хитбокс игроков", () -> AmselianConfig.hbPlayer, v -> AmselianConfig.hbPlayer = v, null,
                new Opts(() -> AmselianConfig.hbPlayerColor, c -> AmselianConfig.hbPlayerColor = c, () -> AmselianConfig.hbPlayerMode, m -> AmselianConfig.hbPlayerMode = m, hbModes)));
        mods.add(new Mod("Utilities", "Mob Hitbox", "Хитбокс мобов и животных", () -> AmselianConfig.hbMob, v -> AmselianConfig.hbMob = v, null,
                new Opts(() -> AmselianConfig.hbMobColor, c -> AmselianConfig.hbMobColor = c, () -> AmselianConfig.hbMobMode, m -> AmselianConfig.hbMobMode = m, hbModes)));
        mods.add(new Mod("Utilities", "Item Hitbox", "Хитбокс лежащих предметов", () -> AmselianConfig.hbItem, v -> AmselianConfig.hbItem = v, null,
                new Opts(() -> AmselianConfig.hbItemColor, c -> AmselianConfig.hbItemColor = c, () -> AmselianConfig.hbItemMode, m -> AmselianConfig.hbItemMode = m, hbModes)));
        mods.add(new Mod("Visuals", "Optimization", "Меньше частиц и лёгкая графика для высокого FPS", () -> AmselianConfig.optimization, v -> AmselianConfig.optimization = v, null,
                new Opts(null, null, () -> AmselianConfig.optMode, m -> AmselianConfig.optMode = m, new String[]{"Авто", "Мягко", "Сильно", "Максимум"})));
        mods.add(new Mod("Utilities", "Zoom", "Приближение на клавишу, колесо меняет силу", () -> AmselianConfig.zoom, v -> AmselianConfig.zoom = v, null,
                new Opts(null, null, () -> AmselianConfig.zoomMode, m -> AmselianConfig.zoomMode = m, new String[]{"Плавный", "Мгновенный"})));
        mods.add(new Mod("Utilities", "Streamer Mode", "Скрывает ник и координаты на твоём экране", () -> AmselianConfig.streamer, v -> AmselianConfig.streamer = v, null,
                new Opts(null, null, () -> AmselianConfig.streamerMode, m -> AmselianConfig.streamerMode = m, new String[]{"Всё", "Только ник", "Только координаты"})));
        mods.add(new Mod("Utilities", "Item Physics", "Предметы реалистично лежат и кувыркаются", () -> AmselianConfig.itemPhysics, v -> AmselianConfig.itemPhysics = v, null,
                new Opts(null, null, () -> AmselianConfig.itemPhysicsMode, m -> AmselianConfig.itemPhysicsMode = m, new String[]{"Полная", "Только лёжа"})));
        mods.add(new Mod("Utilities", "Item Scroller", "Колёсико над стопкой переносит по одному предмету между инвентарями", () -> AmselianConfig.itemScroller, v -> AmselianConfig.itemScroller = v, null,
                new Opts(null, null, () -> AmselianConfig.itemScrollerMode, m -> AmselianConfig.itemScrollerMode = m, new String[]{"Прокрутка", "Прокрутка + перетаскивание"})));
        mods.add(new Mod("Utilities", "Auto Sprint", "Автоматический бег при ходьбе вперёд", () -> AmselianConfig.autoSprint, v -> AmselianConfig.autoSprint = v, null));
        mods.add(new Mod("Utilities", "Fullbright", "Освещает всё в темноте", () -> AmselianConfig.fullbright, v -> AmselianConfig.fullbright = v, null));
        mods.add(new Mod("Utilities", "Target ESP", "Вращающийся маркер на цели под прицелом", () -> AmselianConfig.targetEsp, v -> AmselianConfig.targetEsp = v, null,
                new Opts(() -> AmselianConfig.targetEspColor, c -> AmselianConfig.targetEspColor = c, () -> AmselianConfig.targetEspMode, m -> AmselianConfig.targetEspMode = m, new String[]{"Цвет", "Радуга"})));
        mods.add(new Mod("Utilities", "Freelook", "Свободная камера в F5 (клавиша)", () -> AmselianConfig.freelook, v -> AmselianConfig.freelook = v, null,
                new Opts(null, null, () -> AmselianConfig.freelookMode, m -> AmselianConfig.freelookMode = m, new String[]{"Удержание", "Переключатель"})));
        mods.add(new Mod("Utilities", "China Hat", "Цветная шляпа над головой", () -> AmselianConfig.chinaHat, v -> AmselianConfig.chinaHat = v, null,
                new Opts(() -> AmselianConfig.chinaColor, c -> AmselianConfig.chinaColor = c, () -> AmselianConfig.chinaMode, m -> AmselianConfig.chinaMode = m, new String[]{"Цвет", "Радуга"})));
        mods.add(new Mod("HUD", "Interface", "Включить или отключить весь HUD", () -> AmselianConfig.hud, v -> AmselianConfig.hud = v, null));
        mods.add(new Mod("HUD", "Watermark", "Название, FPS и пинг", () -> AmselianConfig.watermark, v -> AmselianConfig.watermark = v, null));
        mods.add(new Mod("HUD", "Coordinates", "Отображение координат", () -> AmselianConfig.coords, v -> AmselianConfig.coords = v, null));
        mods.add(new Mod("HUD", "Module List", "Список включённых модулей", () -> AmselianConfig.moduleList, v -> AmselianConfig.moduleList = v, null));
        mods.add(new Mod("HUD", "Potions", "Отображение активных эффектов", () -> AmselianConfig.effects, v -> AmselianConfig.effects = v, null));
        mods.add(new Mod("HUD", "Target HUD", "Отображение информации о цели", () -> AmselianConfig.target, v -> AmselianConfig.target = v, null));
        mods.add(new Mod("HUD", "Armor HUD", "Отображение прочности брони", () -> AmselianConfig.armor, v -> AmselianConfig.armor = v, null));
        mods.add(new Mod("HUD", "Binds List", "Список основных клавиш", () -> AmselianConfig.hudBinds, v -> AmselianConfig.hudBinds = v, null));
        mods.add(new Mod("HUD", "Hotbar Items", "Первые четыре предмета с клавишами", () -> AmselianConfig.hudItems, v -> AmselianConfig.hudItems = v, null));
        mods.add(new Mod("HUD", "Cooldown", "Кольцо перезарядки удара", () -> AmselianConfig.hudCooldown, v -> AmselianConfig.hudCooldown = v, null));
        mods.add(new Mod("HUD", "Team", "Игроки твоей команды", () -> AmselianConfig.hudTeam, v -> AmselianConfig.hudTeam = v, null));
        mods.add(new Mod("HUD", "Inventory", "Инвентарь на экране (27 слотов без хотбара), угол выбирается", () -> AmselianConfig.hudInventory, v -> AmselianConfig.hudInventory = v, null,
                new Opts(null, null, () -> AmselianConfig.inventoryHudMode, m -> AmselianConfig.inventoryHudMode = m, new String[]{"Справа снизу", "Слева снизу", "Справа сверху", "Слева сверху"})));
        mods.add(new Mod("HUD", "Notifications", "Уведомления при включении функций, положение на экране выбирается", () -> AmselianConfig.notifications, v -> AmselianConfig.notifications = v, null,
                new Opts(() -> AmselianConfig.notifColor, c -> AmselianConfig.notifColor = c, () -> AmselianConfig.notifMode,
                        m -> { AmselianConfig.notifMode = m; Notifications.test(); }, Notifications.POS)));
        mods.add(new Mod("HUD", "Custom Tab", "Свой список игроков по Tab с рангами и анимацией", () -> AmselianConfig.customTab, v -> AmselianConfig.customTab = v, null,
                new Opts(() -> AmselianConfig.tabColor, c -> AmselianConfig.tabColor = c, () -> AmselianConfig.tabMode, m -> AmselianConfig.tabMode = m,
                        new String[]{"Скольжение", "Масштаб", "Появление"}, true)));
        mods.add(new Mod("HUD", "Keystrokes", "Клавиши движения и мышь с CPS", () -> AmselianConfig.hudKeys, v -> AmselianConfig.hudKeys = v, null));
        mods.add(new Mod("Configs", "Reset", "Вернуть все модули в исходное состояние", null, null, AmselianConfig::reset));
    }

    @Override
    protected void init() {
        saved = ConfigStore.list();
    }

    // ---------- геометрия ----------
    private void layout() {
        ww = Math.min(width - 16, 600);
        wh = Math.min(height - 16, 380);
        x0 = (width - ww) / 2;
        y0 = (height - wh) / 2;
    }
    private int cols() { return (ww - SW - 20) >= 250 ? 2 : 1; }
    private int listLeft() { return x0 + SW + 14; }
    private int listRight() { return x0 + ww - 14; }
    private int listTop() { return y0 + 40; }
    private int listBottom() { return y0 + wh - 14; }
    private int colW() { return (listRight() - listLeft() - (cols() - 1) * 8) / cols(); }
    private int itemX(int i) { return listLeft() + (i % cols()) * (colW() + 8); }
    private int itemY(int i) { return listTop() + (i / cols()) * 32 - scroll; }
    private int searchX1() { return x0 + 8; }
    private int searchX2() { return x0 + SW - 8; }
    private int searchY1() { return y0 + 30; }
    private int searchY2() { return y0 + 45; }
    private int tabY(int i) { return i < 3 ? y0 + 60 + i * 20 : y0 + 136 + (i - 3) * 20; }

    private List<Mod> visible() {
        List<Mod> out = new ArrayList<>();
        if (tab >= 3 && query.isEmpty()) return out; // у вкладок Markers, Friends и Configs свои списки
        String q = query.toLowerCase(Locale.ROOT).trim();
        for (Mod m : mods) {
            boolean ok = q.isEmpty() ? m.tab.equals(TABS[tab])
                    : (m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q));
            if (ok) out.add(m);
        }
        return out;
    }

    private static boolean in(double mx, double my, int x1, int y1, int x2, int y2) {
        return mx >= x1 && mx < x2 && my >= y1 && my < y2;
    }

    // ---------- рисование ----------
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
    private void txt(DrawContext c, String s, int x, int y, int col) { c.drawText(textRenderer, s, x, y, col, false); }
    private void bold(DrawContext c, String s, int x, int y, int col) {
        c.drawText(textRenderer, Text.literal(s).formatted(Formatting.BOLD), x, y, col, false);
    }
    private void logo(DrawContext c, int x, int y, int size) {
        rr(c, x - 2, y - 2, x + size + 2, y + size + 2, 7, 0x30B69CFF);
        rr(c, x, y, x + size, y + size, 5, LAV2);
        String a = "A";
        bold(c, a, x + (size - textRenderer.getWidth(a)) / 2, y + (size - 8) / 2 + 1, DARK);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        layout();
        renderBackground(ctx, mx, my, delta);
        HudAnim.begin(ctx, anim(openedAt), x0, y0, ww, wh);
        rr(ctx, x0, y0, x0 + ww, y0 + wh, 12, BG);
        rr(ctx, x0, y0, x0 + SW, y0 + wh, 12, SIDE);
        ctx.fill(x0 + SW - 12, y0, x0 + SW, y0 + wh, SIDE);
        ctx.fill(x0 + SW, y0 + 8, x0 + SW + 1, y0 + wh - 8, LINE);

        // логотип и название
        ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, x0 + 8, y0 + 6, 0f, 0f, 20, 20, 20, 20);
        bold(ctx, "Amselian", x0 + 32, y0 + 12, TEXT);

        // поиск в боковой панели
        rr(ctx, searchX1(), searchY1(), searchX2(), searchY2(), 6, searchFocus ? 0xFF2A2142 : FIELD);
        String shown = query.isEmpty() && !searchFocus ? "Поиск..." : query + (searchFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        txt(ctx, textRenderer.trimToWidth(shown, searchX2() - searchX1() - 10), searchX1() + 6, searchY1() + 4, query.isEmpty() ? MUTED : TEXT);

        // разделы и вкладки
        txt(ctx, "Основные", x0 + 10, y0 + 49, MUTED);
        txt(ctx, "Остальные", x0 + 10, y0 + 124, MUTED);
        for (int i = 0; i < TABS.length; i++) {
            int ny = tabY(i);
            boolean act = i == tab && query.isEmpty();
            if (act) {
                rr(ctx, x0 + 6, ny, x0 + SW - 6, ny + 18, 7, 0x30FFFFFF);
                rr(ctx, x0 + 6, ny + 3, x0 + 8, ny + 15, 1, LAV);
            } else if (in(mx, my, x0 + 6, ny, x0 + SW - 6, ny + 18)) {
                rr(ctx, x0 + 6, ny, x0 + SW - 6, ny + 18, 7, 0x16FFFFFF);
            }
            txt(ctx, TAB_NAMES[i], x0 + 16, ny + 5, act ? TEXT : NAV);
        }

        // карточка пользователя
        String nick = Streamer.hideNick() ? AmselianConfig.fakeNick() : client != null && client.player != null ? client.player.getName().getString() : "Player";
        rr(ctx, x0 + 6, y0 + wh - 34, x0 + SW - 6, y0 + wh - 6, 8, 0x16FFFFFF);
        rr(ctx, x0 + 10, y0 + wh - 30, x0 + 30, y0 + wh - 10, 6, LAV2);
        String ini = nick.isEmpty() ? "?" : nick.substring(0, 1).toUpperCase(Locale.ROOT);
        bold(ctx, ini, x0 + 20 - textRenderer.getWidth(ini) / 2, y0 + wh - 24, DARK);
        txt(ctx, textRenderer.trimToWidth(nick, SW - 46), x0 + 35, y0 + wh - 29, TEXT);
        txt(ctx, "AMSELIAN", x0 + 35, y0 + wh - 18, MUTED);

        // шапка и панель содержимого
        bold(ctx, query.isEmpty() ? TAB_NAMES[tab] : "Поиск", x0 + SW + 14, y0 + 14, TEXT);
        rr(ctx, listLeft() - 6, y0 + 32, x0 + ww - 8, y0 + wh - 8, 10, 0x14FFFFFF);

        // список модулей
        if (tab == 3 && query.isEmpty()) { renderMarkers(ctx); return; }
        if (tab == 4 && query.isEmpty()) { renderFriends(ctx); return; }
        if (tab == 5 && query.isEmpty()) { renderConfigs(ctx); return; }
        List<Mod> v = visible();
        int cw = colW(), top = listTop(), bot = listBottom();
        int rows = (v.size() + cols() - 1) / cols();
        int max = Math.max(0, rows * 32 - (bot - top));
        scroll = Math.max(0, Math.min(scroll, max));
        ctx.enableScissor(listLeft() - 2, top, listRight() + 2, bot);
        if (v.isEmpty()) txt(ctx, "Ничего не найдено", listLeft() + 4, top + 8, MUTED);
        for (int i = 0; i < v.size(); i++) {
            Mod m = v.get(i);
            int ix = itemX(i), iy = itemY(i);
            if (iy + 30 < top || iy > bot) continue;
            rr(ctx, ix, iy, ix + cw, iy + 29, 7, 0x16FFFFFF);
            txt(ctx, m.name, ix + 6, iy + 4, TEXT);
            if (m.opts != null) { // цветная точка: у модуля есть настройки
                int dx = ix + 10 + textRenderer.getWidth(m.name);
                rr(ctx, dx, iy + 5, dx + 6, iy + 11, 3, m.opts.color() != null ? (0xFF000000 | m.opts.color().getAsInt()) : MUTED);
            }
            txt(ctx, textRenderer.trimToWidth(m.desc, cw - 12), ix + 6, iy + 16, MUTED);
            int rx = ix + cw;
            if (m.action != null) {
                int bw = textRenderer.getWidth("Сброс") + 10;
                rr(ctx, rx - bw - 2, iy + 3, rx - 2, iy + 15, 5, LAV2);
                txt(ctx, "Сброс", rx - bw + 3, iy + 5, DARK);
            } else {
                boolean on = m.get.getAsBoolean();
                txt(ctx, "None", rx - 26 - textRenderer.getWidth("None") - 6, iy + 5, MUTED);
                rr(ctx, rx - 26, iy + 3, rx - 2, iy + 15, 6, on ? LAV : 0xFF3A3450);
                int kx = on ? rx - 12 : rx - 24;
                rr(ctx, kx, iy + 5, kx + 9, iy + 13, 4, 0xFFFFFFFF);
            }
        }
        ctx.disableScissor();
        if ((tab == 0 || tab == 2) && query.isEmpty() && settings == null) txt(ctx, "ПКМ по модулю — настройки", listLeft() + 4, y0 + wh - 18, MUTED);
        if (settings != null) renderSettings(ctx);
        HudAnim.end(ctx);
    }

    // ---------- вкладка Friends: кристалл над друзьями ----------
    private void addFriend(String raw) {
        switch (FriendStore.add(raw)) {
            case 0 -> { fName = ""; setStatus("Друг добавлен"); }
            case 2 -> setStatus("Этот игрок уже в списке");
            default -> setStatus("Ник: 3–16 символов, A–Z, 0–9, _");
        }
    }

    private void addTargeted() {
        if (client != null && client.targetedEntity instanceof net.minecraft.entity.player.PlayerEntity p) addFriend(p.getName().getString());
        else setStatus("Наведи прицел на игрока");
    }

    private boolean inWorld(String name) {
        if (client == null || client.world == null) return false;
        for (net.minecraft.entity.player.PlayerEntity p : client.world.getPlayers()) {
            if (p.getName().getString().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private void renderFriends(DrawContext ctx) {
        int l = listLeft(), r = listRight(), t = listTop(), bot = listBottom();
        if (fFocus) rr(ctx, l - 1, t - 1, r - 129, t + 17, 7, LAV2);
        rr(ctx, l, t, r - 130, t + 16, 6, FIELD);
        boolean blink = fFocus && (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = fName.isEmpty() && !fFocus ? "Ник друга" : fName + (blink ? "_" : "");
        txt(ctx, shown, l + 6, t + 4, fName.isEmpty() ? MUTED : TEXT);
        rr(ctx, r - 126, t, r - 66, t + 16, 6, LAV2);
        txt(ctx, "Добавить", r - 126 + (60 - textRenderer.getWidth("Добавить")) / 2, t + 4, DARK);
        rr(ctx, r - 62, t, r, t + 16, 6, 0xFF3A3450);
        txt(ctx, "Цель", r - 62 + (62 - textRenderer.getWidth("Цель")) / 2, t + 4, TEXT);
        boolean st = System.currentTimeMillis() < statusUntil;
        txt(ctx, st ? status : "Над друзьями в поле зрения появится кристалл", l + 2, t + 22, st ? LAV : MUTED);

        int rowsTop = t + 34;
        int max = Math.max(0, FriendStore.names.size() * 22 - (bot - rowsTop));
        scroll = Math.max(0, Math.min(scroll, max));
        ctx.enableScissor(l - 2, rowsTop, r + 2, bot);
        if (FriendStore.names.isEmpty()) txt(ctx, "Друзей пока нет", l + 2, rowsTop + 6, MUTED);
        for (int i = 0; i < FriendStore.names.size(); i++) {
            String n = FriendStore.names.get(i);
            int y = rowsTop + i * 22 - scroll;
            if (y + 20 < rowsTop || y > bot) continue;
            rr(ctx, l, y, r, y + 20, 6, FIELD);
            int cx = l + 12, cy = y + 10, col = 0xFF000000 | AmselianConfig.friendColor;
            for (int k = -4; k <= 4; k++) { // мини-кристалл
                int half = 4 - Math.abs(k);
                ctx.fill(cx - half, cy + k, cx + half + 1, cy + k + 1, col);
            }
            boolean on = inWorld(n);
            String s = on ? "в мире" : "не в мире";
            int sx = r - 24 - textRenderer.getWidth(s);
            txt(ctx, textRenderer.trimToWidth(n, sx - (l + 24) - 6), l + 24, y + 6, TEXT);
            txt(ctx, s, sx, y + 6, on ? LAV : MUTED);
            rr(ctx, r - 18, y + 3, r - 4, y + 17, 5, 0xFF4A2A44);
            txt(ctx, "×", r - 11 - textRenderer.getWidth("×") / 2, y + 6, TEXT);
        }
        ctx.disableScissor();
    }

    private boolean friendsClick(double mx, double my) {
        int l = listLeft(), r = listRight(), t = listTop();
        fFocus = false;
        if (in(mx, my, l, t, r - 130, t + 16)) { fFocus = true; searchFocus = false; return true; }
        if (in(mx, my, r - 126, t, r - 66, t + 16)) { addFriend(fName); return true; }
        if (in(mx, my, r - 62, t, r, t + 16)) { addTargeted(); return true; }
        int rowsTop = t + 34;
        if (my >= rowsTop && my <= listBottom()) {
            for (int i = 0; i < FriendStore.names.size(); i++) {
                int y = rowsTop + i * 22 - scroll;
                if (in(mx, my, r - 18, y + 3, r - 4, y + 17)) {
                    FriendStore.remove(FriendStore.names.get(i));
                    setStatus("Друг удалён");
                    return true;
                }
            }
        }
        return false;
    }

    // ---------- вкладка Markers: метки в мире ----------
    private String markerName() {
        String n = mf[0].trim();
        return n.isEmpty() ? "Метка " + (MarkerStore.markers.size() + 1) : n;
    }

    private void addMarkerHere() {
        if (client == null || client.player == null || client.world == null) { setStatus("Зайди в мир, чтобы поставить метку"); return; }
        MarkerStore.add(markerName(), client.player.getX(), client.player.getY(), client.player.getZ(),
                client.world.getRegistryKey().getValue().toString());
        mf[0] = ""; mFocus = -1;
        setStatus("Метка поставлена");
    }

    private void addMarkerFromFields() {
        if (client == null || client.world == null) { setStatus("Зайди в мир, чтобы поставить метку"); return; }
        try {
            double x = Double.parseDouble(mf[1]), z = Double.parseDouble(mf[3]);
            double y = mf[2].isEmpty() ? (client.player != null ? client.player.getY() : 64) : Double.parseDouble(mf[2]);
            MarkerStore.add(markerName(), x, y, z, client.world.getRegistryKey().getValue().toString());
            mf[0] = ""; mf[1] = ""; mf[2] = ""; mf[3] = ""; mFocus = -1;
            setStatus("Метка добавлена");
        } catch (NumberFormatException e) {
            setStatus("Проверь координаты X и Z");
        }
    }

    private void field(DrawContext ctx, int x1, int x2, int y, int idx, String placeholder) {
        if (mFocus == idx) rr(ctx, x1 - 1, y - 1, x2 + 1, y + 17, 7, LAV2);
        rr(ctx, x1, y, x2, y + 16, 6, FIELD);
        boolean blink = mFocus == idx && (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = mf[idx].isEmpty() && mFocus != idx ? placeholder : mf[idx] + (blink ? "_" : "");
        txt(ctx, textRenderer.trimToWidth(shown, x2 - x1 - 8), x1 + 5, y + 4, mf[idx].isEmpty() ? MUTED : TEXT);
    }

    private void renderMarkers(DrawContext ctx) {
        int l = listLeft(), r = listRight(), t = listTop(), bot = listBottom();
        field(ctx, l, r - 62, t, 0, "Название метки");
        rr(ctx, r - 58, t, r, t + 16, 6, LAV2);
        txt(ctx, "Здесь", r - 58 + (58 - textRenderer.getWidth("Здесь")) / 2, t + 4, DARK);
        int[] fx = {l, l + 64, l + 128};
        String[] ph = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) field(ctx, fx[i], fx[i] + 60, t + 20, i + 1, ph[i]);
        rr(ctx, l + 192, t + 20, r, t + 36, 6, LAV2);
        txt(ctx, "Добавить", l + 192 + (r - l - 192 - textRenderer.getWidth("Добавить")) / 2, t + 24, DARK);
        boolean st = System.currentTimeMillis() < statusUntil;
        txt(ctx, st ? status : "Y можно пропустить: возьмётся твоя высота", l + 2, t + 42, st ? LAV : MUTED);

        int rowsTop = t + 54;
        int max = Math.max(0, MarkerStore.markers.size() * 22 - (bot - rowsTop));
        scroll = Math.max(0, Math.min(scroll, max));
        ctx.enableScissor(l - 2, rowsTop, r + 2, bot);
        if (MarkerStore.markers.isEmpty()) txt(ctx, "Меток пока нет", l + 2, rowsTop + 6, MUTED);
        for (int i = 0; i < MarkerStore.markers.size(); i++) {
            MarkerStore.Marker m = MarkerStore.markers.get(i);
            int y = rowsTop + i * 22 - scroll;
            if (y + 20 < rowsTop || y > bot) continue;
            rr(ctx, l, y, r, y + 20, 6, FIELD);
            rr(ctx, l + 6, y + 6, l + 14, y + 14, 4, 0xFF000000 | m.color);
            String xyz = Streamer.hideCoords() ? "***" : (int) m.x + " " + (int) m.y + " " + (int) m.z;
            int cx = r - 56 - textRenderer.getWidth(xyz);
            txt(ctx, textRenderer.trimToWidth(m.name, cx - (l + 20) - 6), l + 20, y + 6, TEXT);
            txt(ctx, xyz, cx, y + 6, MUTED);
            rr(ctx, r - 50, y + 3, r - 22, y + 17, 5, m.visible ? LAV2 : 0xFF3A3450);
            String vis = m.visible ? "Вкл" : "Выкл";
            txt(ctx, vis, r - 50 + (28 - textRenderer.getWidth(vis)) / 2, y + 6, m.visible ? DARK : TEXT);
            rr(ctx, r - 18, y + 3, r - 4, y + 17, 5, 0xFF4A2A44);
            txt(ctx, "×", r - 11 - textRenderer.getWidth("×") / 2, y + 6, TEXT);
        }
        ctx.disableScissor();
    }

    private boolean markersClick(double mx, double my) {
        int l = listLeft(), r = listRight(), t = listTop();
        mFocus = -1;
        if (in(mx, my, l, t, r - 62, t + 16)) { mFocus = 0; searchFocus = false; return true; }
        if (in(mx, my, r - 58, t, r, t + 16)) { addMarkerHere(); return true; }
        int[] fx = {l, l + 64, l + 128};
        for (int i = 0; i < 3; i++) {
            if (in(mx, my, fx[i], t + 20, fx[i] + 60, t + 36)) { mFocus = i + 1; searchFocus = false; return true; }
        }
        if (in(mx, my, l + 192, t + 20, r, t + 36)) { addMarkerFromFields(); return true; }
        int rowsTop = t + 54;
        if (my >= rowsTop && my <= listBottom()) {
            for (int i = 0; i < MarkerStore.markers.size(); i++) {
                MarkerStore.Marker m = MarkerStore.markers.get(i);
                int y = rowsTop + i * 22 - scroll;
                if (in(mx, my, l + 4, y + 4, l + 16, y + 16)) { // смена цвета
                    int idx = 0;
                    for (int k = 0; k < MarkerStore.COLORS.length; k++) if (MarkerStore.COLORS[k] == m.color) idx = k;
                    m.color = MarkerStore.COLORS[(idx + 1) % MarkerStore.COLORS.length];
                    MarkerStore.save();
                    return true;
                }
                if (in(mx, my, r - 50, y + 3, r - 22, y + 17)) { m.visible = !m.visible; MarkerStore.save(); return true; }
                if (in(mx, my, r - 18, y + 3, r - 4, y + 17)) { MarkerStore.markers.remove(i); MarkerStore.save(); setStatus("Метка удалена"); return true; }
            }
        }
        return false;
    }

    // ---------- вкладка Configs: сохранение и загрузка конфигов ----------
    private int cfgInputX2() { return listRight() - 106; }

    private void setStatus(String s) { status = s; statusUntil = System.currentTimeMillis() + 3000; }

    private void saveCurrent() {
        String n = ConfigStore.sanitize(cfgName);
        if (n == null) { setStatus("Введи название конфига"); return; }
        if (ConfigStore.save(n)) { saved = ConfigStore.list(); setStatus("Сохранено: " + n); cfgName = ""; nameFocus = false; }
        else setStatus("Не удалось сохранить");
    }

    private void renderConfigs(DrawContext ctx) {
        int l = listLeft(), r = listRight(), t = listTop(), bot = listBottom();
        rr(ctx, l, t, cfgInputX2(), t + 16, 6, FIELD);
        boolean blink = nameFocus && (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = cfgName.isEmpty() && !nameFocus ? "Название конфига" : cfgName + (blink ? "_" : "");
        txt(ctx, textRenderer.trimToWidth(shown, cfgInputX2() - l - 10), l + 6, t + 4, cfgName.isEmpty() ? MUTED : TEXT);
        rr(ctx, r - 98, t, r - 44, t + 16, 6, LAV2);
        txt(ctx, "Сохранить", r - 98 + (54 - textRenderer.getWidth("Сохранить")) / 2, t + 4, DARK);
        rr(ctx, r - 40, t, r, t + 16, 6, 0xFF3A3450);
        txt(ctx, "Сброс", r - 40 + (40 - textRenderer.getWidth("Сброс")) / 2, t + 4, TEXT);
        boolean st = System.currentTimeMillis() < statusUntil;
        txt(ctx, st ? status : "Сохранённые конфиги", l + 2, t + 22, st ? LAV : MUTED);

        int rowsTop = t + 34;
        int max = Math.max(0, saved.size() * 22 - (bot - rowsTop));
        scroll = Math.max(0, Math.min(scroll, max));
        ctx.enableScissor(l - 2, rowsTop, r + 2, bot);
        if (saved.isEmpty()) txt(ctx, "Сохранённых конфигов пока нет", l + 2, rowsTop + 6, MUTED);
        for (int i = 0; i < saved.size(); i++) {
            int y = rowsTop + i * 22 - scroll;
            if (y + 20 < rowsTop || y > bot) continue;
            rr(ctx, l, y, r, y + 20, 6, FIELD);
            txt(ctx, textRenderer.trimToWidth(saved.get(i), r - l - 90), l + 8, y + 6, TEXT);
            rr(ctx, r - 70, y + 3, r - 22, y + 17, 5, LAV2);
            txt(ctx, "Загрузить", r - 70 + (48 - textRenderer.getWidth("Загрузить")) / 2, y + 6, DARK);
            rr(ctx, r - 18, y + 3, r - 4, y + 17, 5, 0xFF4A2A44);
            txt(ctx, "×", r - 11 - textRenderer.getWidth("×") / 2, y + 6, TEXT);
        }
        ctx.disableScissor();
    }

    private boolean configsClick(double mx, double my) {
        int l = listLeft(), r = listRight(), t = listTop();
        if (in(mx, my, l, t, cfgInputX2(), t + 16)) { nameFocus = true; searchFocus = false; return true; }
        nameFocus = false;
        if (in(mx, my, r - 98, t, r - 44, t + 16)) { saveCurrent(); return true; }
        if (in(mx, my, r - 40, t, r, t + 16)) { AmselianConfig.reset(); setStatus("Настройки сброшены"); return true; }
        int rowsTop = t + 34;
        if (my >= rowsTop && my <= listBottom()) {
            for (int i = 0; i < saved.size(); i++) {
                int y = rowsTop + i * 22 - scroll;
                String n = saved.get(i);
                if (in(mx, my, r - 70, y + 3, r - 22, y + 17)) {
                    setStatus(ConfigStore.load(n) ? "Загружен: " + n : "Не удалось загрузить");
                    return true;
                }
                if (in(mx, my, r - 18, y + 3, r - 4, y + 17)) {
                    ConfigStore.delete(n); saved = ConfigStore.list(); setStatus("Удалён: " + n);
                    return true;
                }
            }
        }
        return false;
    }

    // ---------- панель настроек модуля ----------
    private static String hintFor(String n) {
        if (n.equals("Freelook")) return "Клавиша: " + keyHint();
        if (n.equals("Item Physics")) return "Предметы лежат и кувыркаются";
        if (n.equals("Aspect Ratio")) return "Руки и интерфейс не растягиваются";
        if (n.equals("Zoom")) {
            String a = AmselianVisuals.zoomHold().getBoundKeyLocalizedText().getString();
            return "Клавиша: " + a + (AmselianVisuals.zoomToggle().isUnbound() ? "" : " / " + AmselianVisuals.zoomToggle().getBoundKeyLocalizedText().getString());
        }
        return "Меньше частиц и графики";
    }

    private static String keyHint() {
        return AmselianVisuals.freelookKey() != null ? AmselianVisuals.freelookKey().getBoundKeyLocalizedText().getString() : "—";
    }

    // Текстовое поле в окне настроек: ник для Streamer Mode или своё соотношение сторон для Aspect Ratio.
    private boolean isAspectField() { return settings != null && settings.name.equals("Aspect Ratio"); }

    private boolean hasField() {
        if (settings == null) return false;
        if (settings.name.equals("Streamer Mode")) return true;
        return isAspectField() && AmselianConfig.aspectMode == AspectRatio.NAMES.length - 1;
    }

    private String fieldGet() { return isAspectField() ? AmselianConfig.aspectCustom : AmselianConfig.streamerNick; }

    private void fieldSet(String v) {
        if (isAspectField()) AmselianConfig.aspectCustom = v; else AmselianConfig.streamerNick = v;
        AmselianConfig.save();
    }

    private boolean fieldAllows(char c) {
        if (isAspectField()) return Character.isDigit(c) || c == ':' || c == '.' || c == ',' || c == '/';
        return (Character.isLetterOrDigit(c) && c < 128) || c == '_';
    }

    private int fieldMax() { return isAspectField() ? 9 : 16; }

    private String fieldLabel() {
        if (settings.name.equals("Streamer Mode")) return "Подменный ник";
        if (isAspectField() && hasField()) return "Своё: 1.5, 3:2 или 16/9";
        return "Управление";
    }

    private void nickField(DrawContext ctx, int px, int py) {
        if (nickFocus) rr(ctx, px + 9, py + 35, px + 171, py + 53, 7, LAV2);
        rr(ctx, px + 10, py + 36, px + 170, py + 52, 6, 0xFF241C34);
        boolean blink = nickFocus && (System.currentTimeMillis() / 500) % 2 == 0;
        String val = fieldGet();
        String shown = val.isEmpty() && !nickFocus ? (isAspectField() ? "1.5" : "Player") : val + (blink ? "_" : "");
        txt(ctx, shown, px + 16, py + 40, val.isEmpty() ? MUTED : TEXT);
    }

    private int panelX() { return x0 + SW + (ww - SW - 180) / 2; }
    private int panelY() { return y0 + (wh - panelH()) / 2; }
    private int panelH() { return picker && settings != null && settings.opts.color() != null ? 198 : 112; }

    private void renderSettings(DrawContext ctx) {
        Opts o = settings.opts;
        int px = panelX(), py = panelY();
        rr(ctx, x0, y0, x0 + ww, y0 + wh, 8, 0x99000000);
        HudAnim.begin(ctx, anim(settingsAt), px, py, 181, panelH() + 1);
        rr(ctx, px - 1, py - 1, px + 181, py + panelH() + 1, 9, 0xFF3A2F5A);
        rr(ctx, px, py, px + 180, py + panelH(), 8, FIELD);
        bold(ctx, settings.name, px + 10, py + 8, LAV);
        txt(ctx, o.color() != null ? "Цвет" : fieldLabel(), px + 10, py + 26, MUTED);
        if (o.color() != null) {
            rr(ctx, px + 118, py + 24, px + 170, py + 36, 5, 0xFF241C34);
            String bl = picker ? "Назад" : "Палитра";
            txt(ctx, bl, px + 144 - textRenderer.getWidth(bl) / 2, py + 26, TEXT);
        }
        int cur = o.color() != null ? o.color().getAsInt() : -1;
        if (o.color() == null) {
            if (hasField()) nickField(ctx, px, py);
            else txt(ctx, hintFor(settings.name), px + 10, py + 40, TEXT);
        }
        int cnt = o.rainbow() ? PALETTE.length + 1 : PALETTE.length, sp = cnt > 8 ? 17 : 20, sz = cnt > 8 ? 13 : 14;
        for (int i = 0; o.color() != null && i < cnt; i++) {
            int sx = px + 10 + i * sp, sy = py + 38;
            int col = i < PALETTE.length ? PALETTE[i] : -1; // -1 — радуга
            if (col == cur) rr(ctx, sx - 2, sy - 2, sx + sz + 2, sy + sz + 2, 5, 0xFFFFFFFF);
            if (col == -1) {
                int[] rc = {0xFFFF5A5A, 0xFFFFB45A, 0xFFFFEE5A, 0xFF5AFF8A, 0xFF5A8AFF, 0xFFB45AFF};
                for (int k = 0; k < rc.length; k++) ctx.fill(sx + k * sz / rc.length, sy, sx + (k + 1) * sz / rc.length, sy + sz, rc[k]);
            } else {
                rr(ctx, sx, sy, sx + sz, sy + sz, 4, 0xFF000000 | col);
            }
        }
        int my0 = picker && o.color() != null ? 150 : 60;
        if (picker && o.color() != null) drawPicker(ctx, px, py);
        txt(ctx, "Режим", px + 10, py + my0, MUTED);
        rr(ctx, px + 10, py + my0 + 12, px + 170, py + my0 + 28, 6, 0xFF241C34);
        String[] modes = o.modes();
        String label = "< " + modes[o.mode().getAsInt() % modes.length] + " >";
        txt(ctx, label, px + 90 - textRenderer.getWidth(label) / 2, py + my0 + 17, TEXT);
        txt(ctx, "ПКМ / Esc — закрыть", px + 10, py + my0 + 38, MUTED);
        HudAnim.end(ctx);
    }

    private boolean panelClick(double mx, double my, int button) {
        int px = panelX(), py = panelY();
        Opts o = settings.opts;
        if (button == 1 || !in(mx, my, px, py, px + 180, py + panelH())) { settings = null; nickFocus = false; return true; }
        nickFocus = hasField() && in(mx, my, px + 10, py + 36, px + 170, py + 52);
        if (nickFocus) return true;
        if (o.color() != null && in(mx, my, px + 118, py + 24, px + 170, py + 36)) {
            picker = !picker;
            if (picker) pickFromColor(o.color().getAsInt() == -1 ? 0xFFFFFF : o.color().getAsInt());
            return true;
        }
        if (picker && o.color() != null) {
            if (in(mx, my, px + 10, py + 58, px + 130, py + 134)) { pDrag = 1; dragPicker(mx, my); return true; }
            if (in(mx, my, px + 138, py + 58, px + 148, py + 134)) { pDrag = 2; dragPicker(mx, my); return true; }
        }
        int cnt = o.rainbow() ? PALETTE.length + 1 : PALETTE.length, sp = cnt > 8 ? 17 : 20, sz = cnt > 8 ? 13 : 14;
        for (int i = 0; i < cnt; i++) {
            int sx = px + 10 + i * sp;
            if (o.color() != null && in(mx, my, sx, py + 38, sx + sz, py + 52)) {
                o.setColor().accept(i < PALETTE.length ? PALETTE[i] : -1);
                if (picker && i < PALETTE.length) pickFromColor(PALETTE[i]);
                AmselianConfig.save();
                return true;
            }
        }
        int my0 = picker && o.color() != null ? 150 : 60;
        if (in(mx, my, px + 10, py + my0 + 12, px + 170, py + my0 + 28)) {
            o.setMode().accept((o.mode().getAsInt() + 1) % o.modes().length);
            AmselianConfig.save();
        }
        return true;
    }

    // ---------- полная палитра ----------
    private void drawPicker(DrawContext ctx, int px, int py) {
        int sx = px + 10, sy = py + 58, sw = 120, sh = 76;
        rr(ctx, sx - 1, sy - 1, sx + sw + 1, sy + sh + 1, 3, 0xFF3A2F5A);
        for (int i = 0; i < sw; i += 4) {
            for (int j = 0; j < sh; j += 4) {
                float s = (i + 2f) / sw, v = 1f - (j + 2f) / sh;
                ctx.fill(sx + i, sy + j, sx + i + 4, sy + j + 4, 0xFF000000 | MathHelper.hsvToRgb(pH, s, v));
            }
        }
        int mx2 = sx + Math.round(pS * (sw - 1)), my2 = sy + Math.round((1 - pV) * (sh - 1));
        rr(ctx, mx2 - 3, my2 - 3, mx2 + 3, my2 + 3, 2, 0xFFFFFFFF);
        rr(ctx, mx2 - 2, my2 - 2, mx2 + 2, my2 + 2, 1, 0xFF000000 | pickedRgb());

        int hx = px + 138;
        for (int j = 0; j < sh; j += 2) {
            ctx.fill(hx, sy + j, hx + 10, sy + j + 2, 0xFF000000 | MathHelper.hsvToRgb((j + 1f) / sh, 1f, 1f));
        }
        int hy = sy + Math.round(pH * (sh - 1));
        ctx.fill(hx - 2, hy - 1, hx + 12, hy + 1, 0xFFFFFFFF);

        rr(ctx, px + 156, py + 58, px + 170, py + 74, 4, 0xFF000000 | pickedRgb());
        txt(ctx, String.format("#%06X", pickedRgb()), px + 10, py + 142, TEXT);
    }

    private int pickedRgb() { return MathHelper.hsvToRgb(pH, pS, pV) & 0xFFFFFF; }

    private void pickFromColor(int c) {
        float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = 0f;
        if (d > 0) {
            if (max == r) h = ((g - b) / d) % 6f;
            else if (max == g) h = (b - r) / d + 2f;
            else h = (r - g) / d + 4f;
            h /= 6f;
            if (h < 0) h += 1f;
        }
        pH = h;
        pS = max == 0 ? 0f : d / max;
        pV = max;
    }

    private void dragPicker(double mx, double my) {
        int px = panelX(), py = panelY();
        if (pDrag == 1) {
            pS = (float) Math.max(0, Math.min(1, (mx - (px + 10)) / 120.0));
            pV = (float) Math.max(0, Math.min(1, 1 - (my - (py + 58)) / 76.0));
        } else if (pDrag == 2) {
            pH = (float) Math.max(0, Math.min(1, (my - (py + 58)) / 76.0));
        }
        settings.opts.setColor().accept(pickedRgb());
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (settings != null && pDrag != 0 && button == 0) {
            dragPicker(mx, my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (pDrag != 0) {
            pDrag = 0;
            AmselianConfig.save();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    // ---------- ввод ----------
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        layout();
        if (settings != null) return panelClick(mx, my, button);
        if (tab == 3 && query.isEmpty() && button == 0 && markersClick(mx, my)) return true;
        if (tab == 4 && query.isEmpty() && button == 0 && friendsClick(mx, my)) return true;
        if (tab == 5 && query.isEmpty() && button == 0 && configsClick(mx, my)) return true;
        if (button == 1) { // правая кнопка по модулю → настройки
            if (my >= listTop() && my <= listBottom()) {
                List<Mod> v = visible();
                for (int i = 0; i < v.size(); i++) {
                    if (in(mx, my, itemX(i), itemY(i), itemX(i) + colW(), itemY(i) + 29) && v.get(i).opts != null) {
                        settings = v.get(i);
                        settingsAt = System.currentTimeMillis();
                        picker = false;
                        return true;
                    }
                }
            }
            return super.mouseClicked(mx, my, button);
        }
        if (button == 0) {
            for (int i = 0; i < TABS.length; i++) {
                int ny = tabY(i);
                if (in(mx, my, x0 + 6, ny, x0 + SW - 6, ny + 18)) {
                    if (i == 6) { if (client != null) client.setScreen(new BindsScreen(this)); return true; }
                    tab = i; query = ""; scroll = 0; searchFocus = false; nameFocus = false; mFocus = -1; fFocus = false;
                    return true;
                }
            }
            if (in(mx, my, searchX1(), searchY1(), searchX2(), searchY2())) { searchFocus = true; nameFocus = false; mFocus = -1; fFocus = false; return true; }
            searchFocus = false;
            if (my >= listTop() && my <= listBottom()) {
                List<Mod> v = visible();
                for (int i = 0; i < v.size(); i++) {
                    if (in(mx, my, itemX(i), itemY(i), itemX(i) + colW(), itemY(i) + 29)) {
                        Mod m = v.get(i);
                        if (m.action != null) m.action.run();
                        else { boolean nv = !m.get.getAsBoolean(); m.set.accept(nv); AmselianConfig.save(); Notifications.toggled(m.name(), nv); }
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, scroll - (int) (vertical * 16));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (nickFocus && settings != null) {
            if (fieldGet().length() < fieldMax() && fieldAllows(chr)) fieldSet(fieldGet() + chr);
            return true;
        }
        if (fFocus) {
            if (fName.length() < 16 && ((Character.isLetterOrDigit(chr) && chr < 128) || chr == '_')) fName += chr;
            return true;
        }
        if (mFocus >= 0) {
            boolean ok = mFocus == 0
                    ? (mf[0].length() < 20 && (Character.isLetterOrDigit(chr) || chr == ' ' || chr == '-' || chr == '_'))
                    : (mf[mFocus].length() < 9 && (Character.isDigit(chr) || chr == '-' || chr == '.'));
            if (ok) mf[mFocus] += chr;
            return true;
        }
        if (nameFocus) {
            if (cfgName.length() < 24 && (Character.isLetterOrDigit(chr) || chr == ' ' || chr == '-' || chr == '_')) cfgName += chr;
            return true;
        }
        if (searchFocus && chr >= 32 && query.length() < 24) { query += chr; scroll = 0; return true; }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (nickFocus && settings != null) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                String n = fieldGet();
                if (!n.isEmpty()) fieldSet(n.substring(0, n.length() - 1));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER) { nickFocus = false; AmselianConfig.save(); return true; }
        }
        if (settings != null && keyCode == GLFW.GLFW_KEY_ESCAPE) { settings = null; nickFocus = false; return true; }
        if (fFocus) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) { if (!fName.isEmpty()) fName = fName.substring(0, fName.length() - 1); return true; }
            if (keyCode == GLFW.GLFW_KEY_ENTER) { addFriend(fName); return true; }
        }
        if (mFocus >= 0) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) { if (!mf[mFocus].isEmpty()) mf[mFocus] = mf[mFocus].substring(0, mf[mFocus].length() - 1); return true; }
            if (keyCode == GLFW.GLFW_KEY_TAB) { mFocus = (mFocus + 1) % 4; return true; }
            if (keyCode == GLFW.GLFW_KEY_ENTER) { addMarkerFromFields(); return true; }
        }
        if (nameFocus) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) { if (!cfgName.isEmpty()) cfgName = cfgName.substring(0, cfgName.length() - 1); return true; }
            if (keyCode == GLFW.GLFW_KEY_ENTER) { saveCurrent(); return true; }
        }
        if (searchFocus) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER) { searchFocus = false; return true; }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
