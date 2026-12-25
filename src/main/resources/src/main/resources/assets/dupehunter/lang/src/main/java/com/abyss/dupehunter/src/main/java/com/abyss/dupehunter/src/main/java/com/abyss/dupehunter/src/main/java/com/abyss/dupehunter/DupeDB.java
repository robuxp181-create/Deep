package com.abyss.dupehunter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class DupeDB {
    public record Exploit(String id, String name, String plugin, String status, String versions) {}

    public static CompletableFuture<List<Exploit>> search(String ip) {
        HttpClient client = HttpClient.newHttpClient();
        String url = "https://dupedb.net/api/public/exploits?edition=java&platform=multiplayer&serverIp="
                + URLEncoder.encode(ip, StandardCharsets.UTF_8);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "DupeHunter/1.0")
                .GET().build();

        return client.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenApply(r -> parse(r.body()))
                .exceptionally(e -> List.of());
    }

    private static List<Exploit> parse(String body) {
        List<Exploit> out = new ArrayList<>();
        try {
            JsonElement root = JsonParser.parseString(body);
            JsonArray arr;
            if (root.isJsonArray()) arr = root.getAsJsonArray();
            else if (root.isJsonObject() && root.getAsJsonObject().has("exploits"))
                arr = root.getAsJsonObject().getAsJsonArray("exploits");
            else return out;

            for (JsonElement el : arr) {
                if (!el.isJsonObject()) continue;
                JsonObject o = el.getAsJsonObject();
                out.add(new Exploit(
                        str(o, "id"), str(o, "name"), str(o, "plugin"),
                        str(o, "status"), str(o, "versions")
                ));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    public static void report(Minecraft client, List<Exploit> exploits) {
        client.execute(() -> {
            if (client.player == null) return;
            if (exploits.isEmpty()) {
                client.player.displayClientMessage(Component.literal("§e[DupeHunter] §7DupeDB: no public exploits for this IP."), false);
                return;
            }
            client.player.displayClientMessage(Component.literal("§e[DupeHunter] §aDupeDB matches: §f" + exploits.size()), false);
            for (int i = 0; i < Math.min(exploits.size(), 8); i++) {
                Exploit e = exploits.get(i);
                client.player.displayClientMessage(Component.literal(
                        "§7- §b" + e.name() + " §7[" + e.plugin() + "] §8" + e.status() + " §7" + e.versions()), false);
            }
        });
    }
}
