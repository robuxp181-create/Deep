package com.abyss.dupehunter;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public class DupeHunterClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(
                    ResourceLocation.fromNamespaceAndPath("dupehunter", "main")
            );

    private static KeyMapping scanKey, probeKey, forceKey, autoKey, reportKey, stopKey;

    @Override
    public void onInitializeClient() {
        Config.load();

        scanKey = bind("key.dupehunter.scan", GLFW.GLFW_KEY_G);
        probeKey = bind("key.dupehunter.probe", GLFW.GLFW_KEY_H);
        forceKey = bind("key.dupehunter.forceop", GLFW.GLFW_KEY_J);
        autoKey = bind("key.dupehunter.auto", GLFW.GLFW_KEY_K);
        reportKey = bind("key.dupehunter.report", GLFW.GLFW_KEY_L);
        stopKey = bind("key.dupehunter.stop", GLFW.GLFW_KEY_O);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Ticker.tick();
            AutoRunner.tick(client);

            while (scanKey.consumeClick()) fullScan(client);
            while (probeKey.consumeClick()) runProbes(client);
            while (forceKey.consumeClick()) ForceOpProber.probe(client);
            while (autoKey.consumeClick()) {
                Config.get().autoLoop = !Config.get().autoLoop;
                Config.save();
                msg(client, "Auto-loop " + (Config.get().autoLoop ? "§aON" : "§cOFF"));
            }
            while (reportKey.consumeClick()) dumpReport(client);
            while (stopKey.consumeClick()) {
                AutoRunner.stop();
                Ticker.clear();
            }
        });
    }

    private static KeyMapping bind(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                name, InputConstants.Type.KEYSYM, key, CATEGORY));
    }

    private static void fullScan(Minecraft client) {
        msg(client, "§e[DupeHunter] §7Fingerprinting server...");
        ServerFingerprint.scan(client);

        Ticker.schedule(() -> {
            msg(client, "§e[DupeHunter] §7Plugins: §f" + String.join(", ", ServerFingerprint.plugins));
            msg(client, "§e[DupeHunter] §7Commands: §f" + ServerFingerprint.commands.size());
            DupeDB.search(ServerFingerprint.serverIp).thenAccept(list -> DupeDB.report(client, list));
        }, 40);
    }

    private static void runProbes(Minecraft client) {
        DesyncProber.clear();
        for (DesyncProber.ProbeType t : DesyncProber.ProbeType.values()) {
            DesyncProber.run(t, client);
        }
    }

    private static void dumpReport(Minecraft client) {
        if (DesyncProber.results.isEmpty()) {
            msg(client, "§7No probe results yet.");
            return;
        }
        for (DesyncProber.ProbeResult r : DesyncProber.results) {
            msg(client, (r.flagged() ? "§a" : "§7") + r.name() + " → " + r.detail());
        }
    }

    private static void msg(Minecraft client, String text) {
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(text), false);
        }
    }
}
