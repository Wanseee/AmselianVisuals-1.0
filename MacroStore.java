package com.amselian.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.util.InputUtil;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Макросы: хранятся в config/amselian_visuals_macros.json. Макрос = название, клавиша и короткая цепочка сообщений/команд чата с паузами. */
public final class MacroStore {
    public static final class Action {
        public String text = "";
        public int delay = 500; // пауза после сообщения, мс
    }

    public static final class Macro {
        public String name = "";
        public int key = -1;           // код клавиши или номер кнопки мыши, -1: не назначена
        public boolean mouse = false;
        public boolean on = true;
        public List<Action> actions = new ArrayList<>();
        transient boolean prev = false;
    }

    public static final int MAX = 16, MAX_ACTIONS = 6, MAX_LEN = 100, MIN_DELAY = 300, MAX_DELAY = 10000;
    public static final List<Macro> list = new ArrayList<>();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("amselian_visuals_macros.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private MacroStore() {}

    public static void load() {
        list.clear();
        try {
            if (!Files.exists(FILE)) return;
            Macro[] arr = GSON.fromJson(Files.readString(FILE), Macro[].class);
            if (arr != null) for (Macro m : arr) if (m != null && m.actions != null) list.add(m);
        } catch (Exception ignored) {}
    }

    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(list)); } catch (Exception ignored) {}
    }

    public static String keyName(int key, boolean mouse) {
        if (key < 0) return "—";
        if (mouse) return "Мышь " + (key + 1);
        try {
            return InputUtil.fromKeyCode(key, 0).getLocalizedText().getString();
        } catch (Exception e) {
            return "Key " + key;
        }
    }
}
