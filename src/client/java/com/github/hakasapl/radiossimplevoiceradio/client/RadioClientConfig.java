package com.github.hakasapl.radiossimplevoiceradio.client;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
public class RadioClientConfig {

    public static final Path FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("radios-simple-voice-radio-client.json");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static RadioClientConfig instance;

    private boolean showIconWhenHosting = true;

    private boolean showIconWhenTunedIn = true;

    private RadioClientConfig() {
    }

    public static void init() {
        instance = new RadioClientConfig();
        instance.load();
    }

    public static RadioClientConfig get() {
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
            final RadioClientConfig loaded = GSON.fromJson(reader, RadioClientConfig.class);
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
