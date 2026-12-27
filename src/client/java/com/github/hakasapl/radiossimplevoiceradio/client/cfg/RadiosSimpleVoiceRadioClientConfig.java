package com.github.hakasapl.radiossimplevoiceradio.client.cfg;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class RadiosSimpleVoiceRadioClientConfig {

    public static final Path FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("radios-simple-voice-radio-client.json");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static RadiosSimpleVoiceRadioClientConfig instance;

    private boolean showIconWhenHosting = true;

    private boolean showIconWhenTunedIn = true;

    private RadiosSimpleVoiceRadioClientConfig() {
    }

    public static void init() {
        instance = new RadiosSimpleVoiceRadioClientConfig();
        instance.load();
    }

    public static RadiosSimpleVoiceRadioClientConfig get() {
        if (instance == null) {
            init();
        }
        return instance;
    }

    public boolean isShowIconWhenHosting() {
        return showIconWhenHosting;
    }

    public void setShowIconWhenHosting(boolean value) {
        if (this.showIconWhenHosting != value) {
            this.showIconWhenHosting = value;
            save();
        }
    }

    public boolean isShowIconWhenTunedIn() {
        return showIconWhenTunedIn;
    }

    public void setShowIconWhenTunedIn(boolean value) {
        if (this.showIconWhenTunedIn != value) {
            this.showIconWhenTunedIn = value;
            save();
        }
    }

    public void load() {
        if (!Files.exists(FILE)) {
            // first run, keep defaults
            return;
        }

        try (Reader reader = Files.newBufferedReader(FILE)) {
            final RadiosSimpleVoiceRadioClientConfig loaded = GSON.fromJson(reader,
                    RadiosSimpleVoiceRadioClientConfig.class);
            if (loaded != null) {
                // assign directly to avoid triggering a save while loading
                this.showIconWhenHosting = loaded.showIconWhenHosting;
                this.showIconWhenTunedIn = loaded.showIconWhenTunedIn;
            }
        } catch (Exception e) {
            RadiosSimpleVoiceRadio.LOGGER.warn("Failed to read client config, using defaults", e);
        }
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            RadiosSimpleVoiceRadio.LOGGER.warn("Failed to save client config", e);
        }
    }
}
