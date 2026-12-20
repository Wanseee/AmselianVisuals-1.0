package com.amselian.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class AmselianConfig {
    // Visuals
    public static boolean hitEffects = true;
    public static boolean trails = true;
    public static boolean crosshair = true;
    public static boolean sky = true;
    public static boolean titleScreen = true;
    public static boolean markers = true;
    public static boolean friends = true;
    public static boolean freelook = true, chinaHat = true;
    public static int freelookMode = 0;                 // 0 удержание, 1 переключатель
    public static int chinaColor = 0xB69CFF, chinaMode = 0; // 0 цвет, 1 радуга
    public static boolean prediction = true;
    public static int predColor = 0xB69CFF, predMode = 0; // 0 только мои, 1 все снаряды
    public static boolean handGlow = true;
    public static int handGlowColor = 0xE4D9FF, handGlowMode = 0; // 0 цвет, 1 радуга
    public static boolean targetEsp = true;
    public static int targetEspColor = 0xFFFFFF, targetEspMode = 0; // 0 цвет, 1 радуга
    public static boolean fullbright = false;
    // Custom Hitbox: игроки, мобы и животные, лежащие предметы (режим: 0 рамка, 1 заливка, 2 углы)
    public static boolean hbPlayer = false, hbMob = false, hbItem = false;
    public static int hbPlayerColor = 0xB69CFF, hbPlayerMode = 0;
    public static int hbMobColor = 0xFF8AE6, hbMobMode = 0;
    public static int hbItemColor = 0x9FE3E3, hbItemMode = 0;
    public static boolean optimization = false;
    public static int optMode = 0; // 0 авто, 1 мягко, 2 сильно, 3 максимум
    public static boolean autoSprint = false; itemPhysics = false; itemPhysicsMode = 0;
        jumpCircle = true; jumpColor = 0xB69CFF; jumpMode = 0;
        streamer = false; streamerMode = 0; streamerNick = "Player";
        zoom = true; zoomFactor = 0.25f; zoomMode = 0;
        blockOutline = true; outlineColor = 0xB69CFF; outlineMode = 0;
        damageNumbers = true; dmgColor = 0xFF8AE6; dmgMode = 0;
        customTab = true; tabColor = 0xB69CFF; tabMode = 0;
        notifications = true; notifColor = 0xB69CFF; notifMode = 0;
        globals = false; globalsColor = 0xB69CFF; globalsMode = 0;
        graffiti = true; graffitiMode = 1;
        itemScroller = false; itemScrollerMode = 0;
        aspect = false; aspectMode = 0; aspectCustom = "1.5";
        customGlint = false; glintColor = 0xB69CFF; glintMode = 0;
    public static boolean itemPhysics = false;
    public static int itemPhysicsMode = 0; // 0 полная, 1 только лёжа
    public static boolean jumpCircle = true;
    public static int jumpColor = 0xB69CFF, jumpMode = 0; // цвет -1 = радуга; режимы: кольцо, двойное, волна, сегменты, диск
    public static boolean streamer = false;
    public static int streamerMode = 0; // 0 всё, 1 только ник, 2 только координаты
    public static String streamerNick = "Player";
    public static boolean zoom = true;
    public static float zoomFactor = 0.25f; // доля обычного FOV: 0.25 = приближение в 4 раза
    public static int zoomMode = 0; // 0 плавный, 1 мгновенный
    public static boolean blockOutline = true;
    public static int outlineColor = 0xB69CFF, outlineMode = 0; // режимы: цвет, пульс, радуга, космос, плазма, огонь
    public static boolean damageNumbers = true;
    public static int dmgColor = 0xFF8AE6, dmgMode = 0; // цвет -1 = радуга; режим: 0 мои удары, 1 все
    public static boolean customTab = true;
    public static boolean notifications = true;
    public static int notifColor = 0xB69CFF, notifMode = 0; // положение: углы и центр сверху
    public static boolean globals = false;
    public static int globalsColor = 0xB69CFF, globalsMode = 0; // режимы: буква, в рамке, радуга
    public static boolean graffiti = true;
    public static int graffitiMode = 1; // размер: маленькое, среднее, большое
    public static boolean itemScroller = false;
    public static int itemScrollerMode = 0; // прокрутка; прокрутка + перетаскивание
    public static String globalsUrl = ""; // адрес сервера Globals (можно править в config/amselian_visuals.json)
    public static int tabColor = 0xB69CFF, tabMode = 0; // цвет -1 = радуга; анимация: 0 скольжение, 1 масштаб, 2 появление
    public static boolean aspect = false;
    public static int aspectMode = 0; // 4:3, 5:4, 3:2, 16:10, 1:1, 21:9, 32:9, своё
    public static String aspectCustom = "1.5"; // своё соотношение: 1.5, 3:2 или 16/9
    public static boolean customGlint = false;
    public static int glintColor = 0xB69CFF, glintMode = 0; // режимы: цвет, радуга, пульс, градиент, искры

    public static String fakeNick() {
        return streamerNick == null || streamerNick.isBlank() ? "Player" : streamerNick;
    }
    public static int friendColor = 0xF0C6FF, friendMode = 0;
    // Новые панели HUD
    public static boolean hudBinds = true, hudItems = true, hudCooldown = true, hudTeam = true, hudInventory = true;
    public static boolean hudKeys = true;
    public static int inventoryHudMode = 0; // угол инвентаря: 0 справа снизу, 1 слева снизу, 2 справа сверху, 3 слева сверху
    // Настройки модулей: цвет (RGB) и режим
    public static int hitColor = 0xB69CFF, hitMode = 2;
    public static int trailColor = 0xB69CFF, trailMode = 0;
    public static int crossColor = 0xB69CFF, crossMode = 0;
    public static int skyColor = 0x9B7FF0, skyMode = 1;
    // HUD
    public static boolean hud = true;
    public static boolean watermark = true;
    public static boolean coords = true;
    public static boolean moduleList = true;
    public static boolean effects = true;
    public static boolean target = true;
    public static boolean armor = true;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("amselian_visuals.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final class Data {
        boolean hitEffects = AmselianConfig.hitEffects, trails = AmselianConfig.trails,
                crosshair = AmselianConfig.crosshair, sky = AmselianConfig.sky, titleScreen = AmselianConfig.titleScreen, markers = AmselianConfig.markers, friends = AmselianConfig.friends, freelook = AmselianConfig.freelook, chinaHat = AmselianConfig.chinaHat, prediction = AmselianConfig.prediction, handGlow = AmselianConfig.handGlow, targetEsp = AmselianConfig.targetEsp, fullbright = AmselianConfig.fullbright,
                hbPlayer = AmselianConfig.hbPlayer, hbMob = AmselianConfig.hbMob, hbItem = AmselianConfig.hbItem, optimization = AmselianConfig.optimization, autoSprint = AmselianConfig.autoSprint, itemPhysics = AmselianConfig.itemPhysics, jumpCircle = AmselianConfig.jumpCircle, streamer = AmselianConfig.streamer, zoom = AmselianConfig.zoom, blockOutline = AmselianConfig.blockOutline, damageNumbers = AmselianConfig.damageNumbers, customTab = AmselianConfig.customTab, notifications = AmselianConfig.notifications, globals = AmselianConfig.globals, graffiti = AmselianConfig.graffiti, itemScroller = AmselianConfig.itemScroller, aspect = AmselianConfig.aspect, customGlint = AmselianConfig.customGlint,
                hudBinds = AmselianConfig.hudBinds, hudItems = AmselianConfig.hudItems, hudCooldown = AmselianConfig.hudCooldown,
                hudTeam = AmselianConfig.hudTeam, hudInventory = AmselianConfig.hudInventory, hudKeys = AmselianConfig.hudKeys,
                hud = AmselianConfig.hud, watermark = AmselianConfig.watermark, coords = AmselianConfig.coords,
                moduleList = AmselianConfig.moduleList, effects = AmselianConfig.effects,
                target = AmselianConfig.target, armor = AmselianConfig.armor;
        int inventoryHudMode = AmselianConfig.inventoryHudMode;
        int friendColor = AmselianConfig.friendColor, friendMode = AmselianConfig.friendMode,
                freelookMode = AmselianConfig.freelookMode, chinaColor = AmselianConfig.chinaColor, chinaMode = AmselianConfig.chinaMode,
                predColor = AmselianConfig.predColor, predMode = AmselianConfig.predMode,
                handGlowColor = AmselianConfig.handGlowColor, handGlowMode = AmselianConfig.handGlowMode,
                targetEspColor = AmselianConfig.targetEspColor, targetEspMode = AmselianConfig.targetEspMode,
                hbPlayerColor = AmselianConfig.hbPlayerColor, hbPlayerMode = AmselianConfig.hbPlayerMode,
                hbMobColor = AmselianConfig.hbMobColor, hbMobMode = AmselianConfig.hbMobMode,
                hbItemColor = AmselianConfig.hbItemColor, hbItemMode = AmselianConfig.hbItemMode,
                optMode = AmselianConfig.optMode,
                itemPhysicsMode = AmselianConfig.itemPhysicsMode,
                jumpColor = AmselianConfig.jumpColor, jumpMode = AmselianConfig.jumpMode,
                streamerMode = AmselianConfig.streamerMode;
        String streamerNick = AmselianConfig.streamerNick;
        float zoomFactor = AmselianConfig.zoomFactor;
        int zoomMode = AmselianConfig.zoomMode;
        int outlineColor = AmselianConfig.outlineColor, outlineMode = AmselianConfig.outlineMode;
        int dmgColor = AmselianConfig.dmgColor, dmgMode = AmselianConfig.dmgMode;
        int tabColor = AmselianConfig.tabColor, tabMode = AmselianConfig.tabMode;
        int aspectMode = AmselianConfig.aspectMode;
        String aspectCustom = AmselianConfig.aspectCustom;
        int glintColor = AmselianConfig.glintColor, glintMode = AmselianConfig.glintMode;
        int notifColor = AmselianConfig.notifColor, notifMode = AmselianConfig.notifMode;
        int globalsColor = AmselianConfig.globalsColor, globalsMode = AmselianConfig.globalsMode;
        String globalsUrl = AmselianConfig.globalsUrl;
        int graffitiMode = AmselianConfig.graffitiMode;
        int itemScrollerMode = AmselianConfig.itemScrollerMode;
        int hitColor = AmselianConfig.hitColor, hitMode = AmselianConfig.hitMode,
                trailColor = AmselianConfig.trailColor, trailMode = AmselianConfig.trailMode,
                crossColor = AmselianConfig.crossColor, crossMode = AmselianConfig.crossMode,
                skyColor = AmselianConfig.skyColor, skyMode = AmselianConfig.skyMode;
    }

    private AmselianConfig() {}

    private static void apply(Data d) {
        hitEffects = d.hitEffects; trails = d.trails; crosshair = d.crosshair; sky = d.sky; titleScreen = d.titleScreen; markers = d.markers; friends = d.friends; friendColor = d.friendColor; friendMode = d.friendMode;
        freelook = d.freelook; chinaHat = d.chinaHat; freelookMode = d.freelookMode; chinaColor = d.chinaColor; chinaMode = d.chinaMode;
        prediction = d.prediction; predColor = d.predColor; predMode = d.predMode;
        handGlow = d.handGlow; handGlowColor = d.handGlowColor; handGlowMode = d.handGlowMode;
        targetEsp = d.targetEsp; targetEspColor = d.targetEspColor; targetEspMode = d.targetEspMode;
        fullbright = d.fullbright;
        hbPlayer = d.hbPlayer; hbMob = d.hbMob; hbItem = d.hbItem;
        hbPlayerColor = d.hbPlayerColor; hbPlayerMode = d.hbPlayerMode; hbMobColor = d.hbMobColor; hbMobMode = d.hbMobMode;
        hbItemColor = d.hbItemColor; hbItemMode = d.hbItemMode;
        optimization = d.optimization; optMode = d.optMode; autoSprint = d.autoSprint; itemPhysics = d.itemPhysics; itemPhysicsMode = d.itemPhysicsMode;
        jumpCircle = d.jumpCircle; jumpColor = d.jumpColor; jumpMode = d.jumpMode;
        streamer = d.streamer; streamerMode = d.streamerMode; streamerNick = d.streamerNick;
        zoom = d.zoom; zoomFactor = d.zoomFactor; zoomMode = d.zoomMode;
        blockOutline = d.blockOutline; outlineColor = d.outlineColor; outlineMode = d.outlineMode;
        damageNumbers = d.damageNumbers; dmgColor = d.dmgColor; dmgMode = d.dmgMode;
        customTab = d.customTab; tabColor = d.tabColor; tabMode = d.tabMode;
        notifications = d.notifications; notifColor = d.notifColor; notifMode = d.notifMode;
        globals = d.globals; globalsColor = d.globalsColor; globalsMode = d.globalsMode; if (d.globalsUrl != null) globalsUrl = d.globalsUrl;
        graffiti = d.graffiti; graffitiMode = d.graffitiMode;
        itemScroller = d.itemScroller; itemScrollerMode = d.itemScrollerMode;
        aspect = d.aspect; aspectMode = d.aspectMode; aspectCustom = d.aspectCustom;
        customGlint = d.customGlint; glintColor = d.glintColor; glintMode = d.glintMode;
        hudBinds = d.hudBinds; hudItems = d.hudItems; hudCooldown = d.hudCooldown; hudTeam = d.hudTeam; hudInventory = d.hudInventory; hudKeys = d.hudKeys;
        inventoryHudMode = d.inventoryHudMode;
        hud = d.hud; watermark = d.watermark; coords = d.coords; moduleList = d.moduleList;
        effects = d.effects; target = d.target; armor = d.armor;
        hitColor = d.hitColor; hitMode = d.hitMode; trailColor = d.trailColor; trailMode = d.trailMode;
        crossColor = d.crossColor; crossMode = d.crossMode; skyColor = d.skyColor; skyMode = d.skyMode;
    }

    /** Текущие настройки в виде JSON (для сохранения в именованный конфиг). */
    public static String toJson() { return GSON.toJson(new Data()); }

    /** Применить настройки из JSON (загрузка именованного конфига). */
    public static void applyJson(String json) {
        Data d = GSON.fromJson(json, Data.class);
        if (d != null) apply(d);
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) { save(); return; }
            applyJson(Files.readString(FILE));
        } catch (Exception ignored) {}
    }

    public static void reset() {
        hitEffects = trails = crosshair = sky = titleScreen = markers = friends = freelook = chinaHat = prediction = handGlow = targetEsp = hudBinds = hudItems = hudCooldown = hudTeam = hudInventory = hudKeys = true;
        hud = watermark = coords = moduleList = effects = target = armor = true;
        hitColor = trailColor = crossColor = 0xB69CFF; skyColor = 0x9B7FF0;
        hitMode = 2; trailMode = 0; crossMode = 0; skyMode = 1; friendColor = 0xF0C6FF; friendMode = 0;
        freelookMode = 0; chinaColor = 0xB69CFF; chinaMode = 0;
        predColor = 0xB69CFF; predMode = 0;
        handGlowColor = 0xE4D9FF; handGlowMode = 0;
        targetEspColor = 0xFFFFFF; targetEspMode = 0;
        fullbright = false;
        hbPlayer = hbMob = hbItem = false;
        hbPlayerColor = 0xB69CFF; hbMobColor = 0xFF8AE6; hbItemColor = 0x9FE3E3;
        hbPlayerMode = 0; hbMobMode = 0; hbItemMode = 0;
        optimization = false; optMode = 0; autoSprint = false;
        save();
    }

    public static void save() {
        try { Files.writeString(FILE, toJson()); } catch (Exception ignored) {}
    }
}
