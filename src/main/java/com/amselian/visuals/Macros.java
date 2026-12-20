package com.amselian.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Запуск макросов. Нажал клавишу макроса: сообщения уходят в чат по очереди, после каждого пауза, заданная в макросе.
 * Повторное нажатие той же клавиши во время работы отменяет макрос. Одновременно работает один макрос, повторов и циклов нет.
 * Макрос отменяется, если открылось любое окно (чат, меню, инвентарь) или ты вышел из мира.
 * Макросы отправляют только текст в чат: никаких действий с предметами, инвентарём или боем.
 * Некоторые серверы запрещают макросы в правилах, проверяй правила своего сервера.
 */
public final class Macros {
    private static MacroStore.Macro running = null;
    private static int idx = 0;
    private static long nextAt = 0;

    private Macros() {}

    public static boolean isRunning(MacroStore.Macro m) { return running == m; }

    public static void cancel() { running = null; }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.getNetworkHandler() == null) { running = null; return; }
        long h = mc.getWindow().getHandle();
        boolean free = mc.currentScreen == null;
        long now = System.currentTimeMillis();
        if (!free) running = null;

        for (MacroStore.Macro m : MacroStore.list) {
            if (m.key < 0 || !m.on || m.actions.isEmpty()) { m.prev = false; continue; }
            boolean down = m.mouse ? GLFW.glfwGetMouseButton(h, m.key) == GLFW.GLFW_PRESS : InputUtil.isKeyPressed(h, m.key);
            if (down && !m.prev && free) {
                if (running == m) {
                    running = null;
                    Notifications.info("Макрос", "Остановлен: " + m.name);
                } else if (running == null) {
                    running = m; idx = 0; nextAt = now;
                    Notifications.info("Макрос", m.name);
                }
            }
            m.prev = down;
        }

        if (running != null && now >= nextAt) {
            if (idx >= running.actions.size()) { running = null; return; }
            MacroStore.Action a = running.actions.get(idx++);
            send(mc, a.text);
            nextAt = now + Math.max(0, Math.min(MacroStore.MAX_DELAY, a.delay));
        }
    }

    private static void send(MinecraftClient mc, String text) {
        String s = text == null ? "" : text.trim();
        if (s.isEmpty()) return;
        if (s.startsWith("/")) mc.getNetworkHandler().sendChatCommand(s.substring(1));
        else mc.getNetworkHandler().sendChatMessage(s);
    }
}
