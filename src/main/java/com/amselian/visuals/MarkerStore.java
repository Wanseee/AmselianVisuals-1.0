package com.amselian.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Метки в мире: хранятся в config/amselian_visuals_markers.json */
public final class MarkerStore {
    public static final class Marker {
        public String name;
        public double x, y, z;
        public String dim;
        public int color;
        public boolean visible = true;
    }

    public static final int[] COLORS = {0xB69CFF, 0xE4D9FF, 0xF0C6FF, 0x8D80FF, 0xFF8AE6, 0x7A5CE6, 0x9FE3E3, 0xFFFFFF};
    public static final List<Marker> markers = new ArrayList<>();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("amselian_visuals_markers.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private MarkerStore() {}

    public static void load() {
        markers.clear();
        try {
            if (!Files.exists(FILE)) return;
            Marker[] arr = GSON.fromJson(Files.readString(FILE), Marker[].class);
            if (arr != null) markers.addAll(Arrays.asList(arr));
        } catch (Exception ignored) {}
    }

    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(markers)); } catch (Exception ignored) {}
    }

    public static Marker add(String name, double x, double y, double z, String dim) {
        Marker m = new Marker();
        m.name = name; m.x = Math.floor(x); m.y = Math.floor(y); m.z = Math.floor(z); m.dim = dim;
        m.color = COLORS[markers.size() % COLORS.length];
        markers.add(m);
        save();
        return m;
    }
}
