package com.amselian.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Друзья: хранятся в config/amselian_visuals_friends.json */
public final class FriendStore {
    public static final List<String> names = new ArrayList<>();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("amselian_visuals_friends.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private FriendStore() {}

    public static void load() {
        names.clear();
        try {
            if (!Files.exists(FILE)) return;
            String[] arr = GSON.fromJson(Files.readString(FILE), String[].class);
            if (arr != null) names.addAll(Arrays.asList(arr));
        } catch (Exception ignored) {}
    }

    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(names)); } catch (Exception ignored) {}
    }

    public static boolean isFriend(String name) {
        for (String n : names) if (n.equalsIgnoreCase(name)) return true;
        return false;
    }

    /** 0 — добавлен, 1 — неверный ник, 2 — уже в списке. */
    public static int add(String raw) {
        String n = raw == null ? "" : raw.trim();
        if (!n.matches("[A-Za-z0-9_]{3,16}")) return 1;
        if (isFriend(n)) return 2;
        names.add(n);
        save();
        return 0;
    }

    public static void remove(String name) {
        names.removeIf(n -> n.equalsIgnoreCase(name));
        save();
    }
}
