package com.abyss.dupehunter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("dupehunter.json");
    private static Config instance = new Config();

    public int burstCount = 3;
    public int clickGapTicks = 1;
    public int waitAfterProbeTicks = 10;
    public int confirmSlot = 0;
    public boolean autoLoop = false;
    public int maxAutoCycles = 5;
    public int autoCycleDelayTicks = 20;

    public static Config get() { return instance; }

    public static void load() {
        try {
            if (Files.exists(PATH)) {
                instance = GSON.fromJson(Files.readString(PATH), Config.class);
                if (instance == null) instance = new Config();
            } else save();
        } catch (Exception e) { instance = new Config(); }
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(instance));
        } catch (Exception ignored) {}
    }
}
