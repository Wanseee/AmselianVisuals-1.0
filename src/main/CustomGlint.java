package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.ResourceTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * Custom Glint: своя подсветка зачарований. Мод подменяет две текстуры блика (для предметов и для брони/сущностей)
 * собственной картинкой выбранного цвета. Режимы: 0 цвет, 1 радуга, 2 пульс, 3 градиент, 4 искры.
 * Анимированные режимы обновляют текстуру несколько раз в секунду. При выключении возвращается обычная текстура.
 */
public final class CustomGlint {
    private static final Identifier ITEM = Identifier.ofVanilla("textures/misc/enchanted_glint_item.png");
    private static final Identifier ENTITY = Identifier.ofVanilla("textures/misc/enchanted_glint_entity.png");
    private static final int SIZE = 64;
    private static final double TAU = Math.PI * 2;

    private static NativeImageBackedTexture texItem, texEntity;
    private static boolean applied = false;
    private static long lastUpdate = 0;
    private static int lastKey = 0;

    private CustomGlint() {}

    public static void tick(MinecraftClient mc) {
        TextureManager tm = mc.getTextureManager();
        if (tm == null) return;
        if (!AmselianConfig.customGlint) {
            if (applied) restore(tm);
            return;
        }
        long now = System.currentTimeMillis();
        int mode = AmselianConfig.glintMode;
        boolean animated = mode >= 1 && mode <= 3;
        int key = AmselianConfig.glintColor * 31 + mode;
        // текстуры могли быть сброшены перезагрузкой ресурсов (F3 + T): тогда создаём заново
        boolean lost = !applied || texItem == null || tm.getTexture(ITEM) != texItem || tm.getTexture(ENTITY) != texEntity;
        if (lost) {
            texItem = new NativeImageBackedTexture(SIZE, SIZE, true);
            texEntity = new NativeImageBackedTexture(SIZE, SIZE, true);
            tm.registerTexture(ITEM, texItem);
            tm.registerTexture(ENTITY, texEntity);
            applied = true;
        }
        if (lost || key != lastKey || (animated && now - lastUpdate > 60)) {
            paint(texItem.getImage(), now);
            paint(texEntity.getImage(), now);
            texItem.upload();
            texEntity.upload();
            lastKey = key;
            lastUpdate = now;
        }
    }

    private static void restore(TextureManager tm) {
        tm.registerTexture(ITEM, new ResourceTexture(ITEM));
        tm.registerTexture(ENTITY, new ResourceTexture(ENTITY));
        texItem = null;
        texEntity = null;
        applied = false;
    }

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Рисует бесшовный узор из диагональных полос выбранного цвета. */
    private static void paint(NativeImage img, long now) {
        if (img == null) return;
        int mode = AmselianConfig.glintMode, base = AmselianConfig.glintColor & 0xFFFFFF;
        double t = now / 1000.0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double lum = 0.5 + 0.5 * Math.sin((x + y) * TAU * 2 / SIZE);
                lum *= 0.6 + 0.4 * Math.sin((x - y) * TAU / SIZE);
                lum = Math.max(0, Math.min(1, lum));
                int rgb;
                switch (mode) {
                    case 1 -> rgb = MathHelper.hsvToRgb((float) ((((x + y) / (2.0 * SIZE) + t * 0.2) % 1.0 + 1.0) % 1.0), 0.7f, 1f);
                    case 2 -> {
                        rgb = base;
                        lum *= 0.55 + 0.45 * Math.sin(t * 3);
                    }
                    case 3 -> rgb = mix(base, mix(base, 0xFFFFFF, 0.65f), (float) (0.5 + 0.5 * Math.sin((x + y) * TAU / SIZE + t * 1.5)));
                    case 4 -> {
                        rgb = base;
                        long h = (x * 73856093L) ^ (y * 19349663L);
                        double rnd = ((h * 2654435761L) >>> 8 & 0xFFFF) / 65535.0;
                        lum = rnd > 0.93 ? 1.0 : lum * 0.22;
                    }
                    default -> rgb = base;
                }
                double s = 0.45 + 0.75 * lum;
                int r = Math.min(255, (int) (((rgb >> 16) & 255) * s));
                int g = Math.min(255, (int) (((rgb >> 8) & 255) * s));
                int b = Math.min(255, (int) ((rgb & 255) * s));
                img.setColorArgb(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
        }
    }
}
