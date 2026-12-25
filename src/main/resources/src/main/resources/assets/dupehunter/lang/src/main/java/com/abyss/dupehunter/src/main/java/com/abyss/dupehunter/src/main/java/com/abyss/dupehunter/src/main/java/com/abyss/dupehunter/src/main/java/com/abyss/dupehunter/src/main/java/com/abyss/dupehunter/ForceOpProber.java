package com.abyss.dupehunter;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ForceOpProber {
    public static boolean capturing;
    public static final List<String> captured = new ArrayList<>();
    public static final List<String> findings = new ArrayList<>();

    public static void startCapture() {
        capturing = true;
        captured.clear();
    }

    public static void capture(String message) {
        if (!capturing || captured.size() > 300) return;
        captured.add(message);
        ServerFingerprint.ingest(message);
    }

    public static void probe(Minecraft client) {
        startCapture();
        client.getConnection().sendCommand("plugins");
        client.getConnection().sendCommand("version");
        client.getConnection().sendCommand("op");
        client.getConnection().sendCommand("execute");
        client.getConnection().sendCommand("function");
        client.getConnection().sendCommand("team");

        Ticker.schedule(ForceOpProber::analyze, 40);
    }

    private static void analyze() {
        capturing = false;
        findings.clear();

        boolean creative = Minecraft.getInstance().player != null
                && Minecraft.getInstance().player.getAbilities().instabuild;
        boolean hasOpLevel = Minecraft.getInstance().player != null
                && Minecraft.getInstance().player.hasPermissions(2);

        findings.add("creative=" + creative + " opLevel>=2=" + hasOpLevel);

        for (String m : captured) {
            String lower = m.toLowerCase();
            if (lower.contains("unknown command") || lower.contains("unknown or incomplete command")) {
                findings.add("CMD_MISSING: " + trim(m));
            } else if (lower.contains("do not have permission") || lower.contains("permission denied")
                    || lower.contains("you cannot") || lower.contains("insufficient permission")) {
                findings.add("PERM_DENIED: " + trim(m));
            } else if (lower.contains("usage:") || lower.contains("correct usage")) {
                findings.add("CMD_EXISTS: " + trim(m));
            }
            if (lower.contains("plugins") && (lower.contains("server plugins") || m.contains("§"))) {
                findings.add("PLUGIN_LIST: " + trim(m));
            }
        }

        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal("§e[DupeHunter] §aForceOP surface findings:"), false);
            for (String f : findings) {
                client.player.displayClientMessage(Component.literal("§7- §f" + f), false);
            }
            if (creative) {
                client.player.displayClientMessage(Component.literal(
                        "§c[DupeHunter] §7Creative detected — sign/book command injection is possible only if an OP clicks it. Not automatic."), false);
            }
        }
    }

    private static String trim(String s) {
        String t = s.replaceAll("§.", "").replaceAll("\\s+", " ").trim();
        return t.length() > 120 ? t.substring(0, 120) + "..." : t;
    }
}
