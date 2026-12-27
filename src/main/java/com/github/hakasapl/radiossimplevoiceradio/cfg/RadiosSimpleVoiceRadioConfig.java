package com.github.hakasapl.radiossimplevoiceradio.cfg;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class RadiosSimpleVoiceRadioConfig {

    public static final Path FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("radios-simple-voice-radio-server.json");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // 0 means unlimited stations per user
    public static final int UNLIMITED_STATIONS = 0;

    public static final int DEFAULT_MAX_STATIONS_PER_USER = 1;

    // highest value offered by the Mod Menu slider
    public static final int MAX_STATIONS_PER_USER_CAP = 32;

    public static final boolean DEFAULT_QUICK_COMMANDS = true;

    private static RadiosSimpleVoiceRadioConfig instance;

    private int maxStationsPerUser = DEFAULT_MAX_STATIONS_PER_USER;

    private boolean quickCommands = DEFAULT_QUICK_COMMANDS;

    private RadiosSimpleVoiceRadioConfig() {
    }

    public static void init() {
        instance = new RadiosSimpleVoiceRadioConfig();
        instance.load();
    }

    public static RadiosSimpleVoiceRadioConfig get() {
        if (instance == null) {
            init();
        }
        return instance;
    }

    public int getMaxStationsPerUser() {
        return maxStationsPerUser;
    }

    public void setMaxStationsPerUser(int value) {
        if (this.maxStationsPerUser != value) {
            this.maxStationsPerUser = value;
            save();
        }
    }

    public boolean isStationsPerUserUnlimited() {
        return maxStationsPerUser <= UNLIMITED_STATIONS;
    }

    public boolean isQuickCommandsEnabled() {
        return quickCommands;
    }

    public void setQuickCommands(boolean value) {
        if (this.quickCommands != value) {
            this.quickCommands = value;
            save();
        }
    }

    public void load() {
        if (!Files.exists(FILE)) {
            if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
                save();
            }
            return;
        }

        try (Reader reader = Files.newBufferedReader(FILE)) {
            final RadiosSimpleVoiceRadioConfig loaded = GSON.fromJson(reader, RadiosSimpleVoiceRadioConfig.class);
            if (loaded != null) {
                // assign directly to avoid triggering a save while loading.
                // fields missing from older config files keep their defaults
                this.maxStationsPerUser = loaded.maxStationsPerUser;
                this.quickCommands = loaded.quickCommands;
            }
        } catch (Exception e) {
            RadiosSimpleVoiceRadio.LOGGER.warn("Failed to read server config, using defaults", e);
        }
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            RadiosSimpleVoiceRadio.LOGGER.warn("Failed to save server config", e);
        }
    }
}
