package com.abyss.dupehunter;

import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;

import java.util.ArrayList;
import java.util.List;

public class ServerFingerprint {
    public static String serverIp = "";
    public static String version = "";
    public static final List<String> plugins = new ArrayList<>();
    public static final List<String> commands = new ArrayList<>();

    public static void scan(Minecraft client) {
        if (client.getCurrentServer() != null) {
            serverIp = client.getCurrentServer().ip;
        }
        commands.clear();
        try {
            ClientboundCommandsPacket packet = client.getConnection().getCommands();
            if (packet != null && packet.getRoot() != null) {
                for (CommandNode<SharedSuggestionProvider> node : packet.getRoot().getChildren()) {
                    commands.add(node.getName());
                }
            }
        } catch (Exception ignored) {}

        ForceOpProber.startCapture();
        client.getConnection().sendCommand("plugins");
        client.getConnection().sendCommand("version");
    }

    public static void ingest(String message) {
        String lower = message.toLowerCase();
        if (lower.contains("server version") || lower.contains("this server is running")) {
            version = message;
        }
        if (lower.contains("plugins") || message.contains("§")) {
            String stripped = message.replaceAll("§.", "").replaceAll("[\\[\\]]", "");
            for (String token : stripped.split("[, ]")) {
                String t = token.trim();
                if (t.length() > 2 && t.matches("[A-Za-z0-9_-]+")) {
                    if (!plugins.contains(t)) plugins.add(t);
                }
            }
        }
    }
}
