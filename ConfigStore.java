package com.amselian.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/** Именованные конфиги: файлы config/amselian_visuals/<имя>.json */
public final class ConfigStore {
    private ConfigStore() {}

    private static Path dir() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("amselian_visuals");
        try { Files.createDirectories(p); } catch (Exception ignored) {}
        return p;
    }

    /** Оставляет буквы, цифры, пробел, «-» и «_». Пустое имя → null. */
    public static String sanitize(String raw) {
        if (raw == null) return null;
        String s = raw.replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
        if (s.length() > 24) s = s.substring(0, 24).trim();
        return s.isEmpty() ? null : s;
    }

    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> st = Files.list(dir())) {
            st.forEach(p -> {
                String n = p.getFileName().toString();
                if (n.endsWith(".json")) out.add(n.substring(0, n.length() - 5));
            });
        } catch (Exception ignored) {}
        Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static boolean save(String name) {
        try { Files.writeString(dir().resolve(name + ".json"), AmselianConfig.toJson()); return true; }
        catch (Exception e) { return false; }
    }

    public static boolean load(String name) {
        try {
            AmselianConfig.applyJson(Files.readString(dir().resolve(name + ".json")));
            AmselianConfig.save();
            return true;
        } catch (Exception e) { return false; }
    }

    public static void delete(String name) {
        try { Files.deleteIfExists(dir().resolve(name + ".json")); } catch (Exception ignored) {}
    }
}
