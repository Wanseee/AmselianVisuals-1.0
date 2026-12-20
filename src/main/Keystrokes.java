package com.amselian.visuals;

import java.util.ArrayDeque;
import java.util.Deque;

/** Подсчёт кликов за последнюю секунду (CPS) для левой и правой кнопки мыши. */
public final class Keystrokes {
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();

    private Keystrokes() {}

    private static void trim(Deque<Long> q, long now) {
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
    }

    public static synchronized void click(int button) {
        long now = System.currentTimeMillis();
        Deque<Long> q = button == 0 ? LEFT : button == 1 ? RIGHT : null;
        if (q == null) return;
        q.addLast(now);
        trim(q, now);
    }

    public static synchronized int cps(int button) {
        Deque<Long> q = button == 0 ? LEFT : RIGHT;
        trim(q, System.currentTimeMillis());
        return q.size();
    }
}
