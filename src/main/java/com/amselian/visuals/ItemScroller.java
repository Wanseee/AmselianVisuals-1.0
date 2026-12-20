package com.amselian.visuals;

import com.amselian.visuals.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

/**
 * Item Scroller: перенос предметов между инвентарями колёсиком мыши.
 * Колёсико вниз над стопкой: один предмет уходит в другой инвентарь (из сундука в твой, из твоего в сундук;
 * в окне инвентаря между хотбаром и основным). Колёсико вверх: один такой же предмет приходит из другого инвентаря.
 * С Shift переносится вся стопка. Режим «Прокрутка + перетаскивание»: зажми Shift и левую кнопку и проведи мышью по слотам,
 * каждая стопка, над которой прошёл курсор, переносится один раз.
 * Каждое действие вызвано твоим колёсиком или движением мыши, ничего не происходит само. Пауза между действиями 45 мс.
 * Некоторые серверы ограничивают быстрые перемещения предметов, проверяй правила своего сервера.
 */
public final class ItemScroller {
    private static final int NONE = 0, HOTBAR = 1, MAIN = 2, CONT = 3;
    private static final long GAP = 45;
    private static long last = 0;
    private static boolean dragging = false;
    private static final Set<Integer> visited = new HashSet<>();

    private ItemScroller() {}

    public static void init() {
        ScreenEvents.BEFORE_INIT.register((client, screen, w, h) -> {
            if (screen instanceof HandledScreen<?>) {
                ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, hAmt, vAmt) -> !onScroll(client, (HandledScreen<?>) s, vAmt));
            }
        });
    }

    private static int group(Slot s) {
        if (s.inventory instanceof PlayerInventory) {
            int i = s.getIndex();
            return i < 9 ? HOTBAR : i < 36 ? MAIN : NONE;
        }
        if (s.inventory instanceof CraftingResultInventory || s.inventory instanceof CraftingInventory) return NONE;
        return CONT;
    }

    private static boolean hasContainer(ScreenHandler h) {
        for (Slot s : h.slots) if (group(s) == CONT) return true;
        return false;
    }

    /** Подходит ли слот t как «другая сторона» для слота из группы hovGroup. */
    private static boolean isOther(Slot t, int hovGroup, boolean hasCont) {
        int g = group(t);
        if (g == NONE) return false;
        if (hovGroup == CONT) return g == HOTBAR || g == MAIN;
        return hasCont ? g == CONT : g != hovGroup;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && ItemStack.areItemsAndComponentsEqual(a, b);
    }

    private static void click(MinecraftClient mc, ScreenHandler h, int slotId, int button, SlotActionType type) {
        mc.interactionManager.clickSlot(h.syncId, slotId, button, type, mc.player);
    }

    /** Один предмет из слота from в слот to: взять стопку, правым кликом положить один, остаток вернуть. */
    private static void moveOne(MinecraftClient mc, ScreenHandler h, Slot from, Slot to) {
        click(mc, h, from.id, 0, SlotActionType.PICKUP);
        click(mc, h, to.id, 1, SlotActionType.PICKUP);
        click(mc, h, from.id, 0, SlotActionType.PICKUP);
    }

    private static boolean onScroll(MinecraftClient mc, HandledScreen<?> scr, double v) {
        if (!AmselianConfig.itemScroller || mc.player == null || mc.interactionManager == null || v == 0) return false;
        Slot hov = ((HandledScreenAccessor) scr).amselian$getFocusedSlot();
        ScreenHandler h = scr.getScreenHandler();
        if (hov == null || !hov.hasStack() || !h.getCursorStack().isEmpty()) return false;
        int g = group(hov);
        if (g == NONE) return false;
        long now = System.currentTimeMillis();
        if (now - last < GAP) return true; // лишние тики колёсика поглощаем, чтобы не сыпать пакеты
        boolean hasCont = hasContainer(h);
        boolean whole = Screen.hasShiftDown();
        ItemStack stack = hov.getStack();
        if (v < 0) { // вниз: из этого слота в другой инвентарь
            if (whole) { click(mc, h, hov.id, 0, SlotActionType.QUICK_MOVE); last = now; return true; }
            Slot t = null;
            for (Slot s : h.slots) if (s != hov && isOther(s, g, hasCont) && s.hasStack() && same(s.getStack(), stack) && s.getStack().getCount() < s.getStack().getMaxCount() && s.canInsert(stack)) { t = s; break; }
            if (t == null) for (Slot s : h.slots) if (s != hov && isOther(s, g, hasCont) && !s.hasStack() && s.canInsert(stack)) { t = s; break; }
            if (t != null) moveOne(mc, h, hov, t);
        } else { // вверх: такой же предмет из другого инвентаря в этот слот
            Slot src = null;
            for (Slot s : h.slots) if (s != hov && isOther(s, g, hasCont) && same(s.getStack(), stack)) { src = s; break; }
            if (src != null) {
                if (whole) click(mc, h, src.id, 0, SlotActionType.QUICK_MOVE);
                else if (stack.getCount() < stack.getMaxCount()) moveOne(mc, h, src, hov);
            }
        }
        last = now;
        return true;
    }

    /** Перетаскивание: Shift + левая кнопка + движение мыши по слотам. */
    public static void tick(MinecraftClient mc) {
        boolean on = AmselianConfig.itemScroller && AmselianConfig.itemScrollerMode >= 1;
        if (!on || !(mc.currentScreen instanceof HandledScreen<?> scr) || mc.player == null || mc.interactionManager == null) {
            dragging = false;
            visited.clear();
            return;
        }
        long w = mc.getWindow().getHandle();
        boolean lmb = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!(lmb && Screen.hasShiftDown())) {
            dragging = false;
            visited.clear();
            return;
        }
        Slot hov = ((HandledScreenAccessor) scr).amselian$getFocusedSlot();
        if (!dragging) { // первый слот уже обработан обычным Shift+клик
            dragging = true;
            visited.clear();
            if (hov != null) visited.add(hov.id);
            return;
        }
        if (hov == null || visited.contains(hov.id)) return;
        ScreenHandler h = scr.getScreenHandler();
        visited.add(hov.id);
        if (!hov.hasStack() || group(hov) == NONE || !h.getCursorStack().isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - last < GAP) { visited.remove(hov.id); return; }
        click(mc, h, hov.id, 0, SlotActionType.QUICK_MOVE);
        last = now;
    }
}
