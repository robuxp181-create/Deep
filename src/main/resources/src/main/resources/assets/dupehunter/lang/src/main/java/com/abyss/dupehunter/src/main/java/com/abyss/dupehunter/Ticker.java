package com.abyss.dupehunter;

import java.util.ArrayDeque;
import java.util.Queue;

public class Ticker {
    private record Scheduled(int at, Runnable r) {}
    private static final Queue<Scheduled> queue = new ArrayDeque<>();
    private static int tick;

    public static void schedule(Runnable r, int delay) {
        queue.add(new Scheduled(tick + Math.max(0, delay), r));
    }

    public static void tick() {
        tick++;
        while (!queue.isEmpty() && queue.peek().at() <= tick) {
            queue.poll().r().run();
        }
    }

    public static void clear() { queue.clear(); }
}
