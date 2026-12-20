package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.Optional;

/**
 * Streamer Mode: прячет ник и координаты на твоём экране.
 * Ник заменяется на выбранный в чате, списке игроков и в меню мода; координаты скрываются в HUD мода,
 * в списке меток и в экране отладки (F3). Это изменения только на твоём экране: другие игроки и сервер видят настоящий ник.
 */
public final class Streamer {
    private Streamer() {}

    public static boolean hideNick() { return AmselianConfig.streamer && AmselianConfig.streamerMode != 2; }

    public static boolean hideCoords() { return AmselianConfig.streamer && AmselianConfig.streamerMode != 1; }

    private static String realName() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getSession() != null ? mc.getSession().getUsername() : null;
    }

    /** Заменяет настоящий ник в тексте на выбранный, сохраняя цвета и стили. */
    public static Text replace(Text text) {
        if (text == null || !hideNick()) return text;
        String real = realName();
        if (real == null || real.isEmpty() || !text.getString().contains(real)) return text;
        String fake = AmselianConfig.fakeNick();
        MutableText out = Text.empty();
        text.visit((style, str) -> {
            out.append(Text.literal(str.replace(real, fake)).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }
}
