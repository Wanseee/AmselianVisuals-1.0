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
    public static boolean autoSprint = false;
    public static boolean itemPhysics = false;
    public static int itemPhysicsMode = 0; // 0 полная, 1 только лёжа
    public static boolean jumpCircle = true;
    public static int jumpColor = 0xB69CFF, jumpMode = 0; // цвет -1 = радуга; режимы: ко
