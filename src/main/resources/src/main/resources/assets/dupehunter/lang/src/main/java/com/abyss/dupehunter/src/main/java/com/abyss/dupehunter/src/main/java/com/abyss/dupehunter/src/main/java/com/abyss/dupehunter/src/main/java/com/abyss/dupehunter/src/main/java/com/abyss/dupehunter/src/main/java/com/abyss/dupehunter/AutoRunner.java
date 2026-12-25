package com.abyss.dupehunter;

import net.minecraft.client.Minecraft;

public class AutoRunner {
    private static boolean active;
    private static int cycles;
    private static int cooldown;
    private static DesyncProber.ProbeType type;

    public static void start(DesyncProber.ProbeType t) {
        active = true;
        cycles = 0;
        cooldown = 0;
        type = t;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("§e[DupeHunter] §aAuto-loop armed for " + t), false);
        }
    }

    public static void stop() {
        active = false;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("§e[DupeHunter] §cAuto-loop stopped after " + cycles + " cycles"), false);
        }
    }

    public static void tick(Minecraft client) {
        if (!active) return;
        if (cooldown > 0) { cooldown--; return; }
        if (cycles >= Config.get().maxAutoCycles) { stop(); return; }
        if (DesyncProber.isBusy()) return;
        DesyncProber.run(type, client);
        cycles++;
        cooldown = Config.get().autoCycleDelayTicks;
    }

    public static boolean isActive() { return active; }
}
