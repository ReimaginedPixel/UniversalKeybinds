package com.pixelgameyt.universalkeybinds;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class UKConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static UKConfig instance;

    public boolean useSprites = true;
    public boolean modIcons = true;
    public boolean fancyCategoryNames = true;
    public boolean showDeltaMarker = true;
    public boolean confirmResetAll = true;
    public boolean replaceVanillaScreen = true;
    /** Empty string = default to the game directory (.minecraft). */
    public String savePath = "";

    public static UKConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public Path resolveSaveDir() {
        if (savePath != null && !savePath.isBlank()) {
            Path p = Path.of(savePath);
            if (Files.isDirectory(p)) {
                return p;
            }
        }
        return FabricLoader.getInstance().getGameDir();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("universalkeybinds.json");
    }

    private static UKConfig load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                UKConfig c = GSON.fromJson(Files.readString(f), UKConfig.class);
                if (c != null) {
                    return c;
                }
            }
        } catch (Exception e) {
            UniversalKeybinds.LOGGER.warn("Could not read config, using defaults", e);
        }
        UKConfig c = new UKConfig();
        c.save();
        return c;
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            UniversalKeybinds.LOGGER.warn("Could not save config", e);
        }
    }
}
