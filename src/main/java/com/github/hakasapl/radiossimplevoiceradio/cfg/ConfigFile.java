package com.github.hakasapl.radiossimplevoiceradio.cfg;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Reads and writes config objects as JSON files in the config folder
 */
public final class ConfigFile {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigFile() {
    }

    /**
     * Fields that are missing from the file keep their defaults
     */
    public static <T> T load(String fileName, Class<T> type, Supplier<T> defaults) {
        final var file = resolve(fileName);
        if (!Files.exists(file)) {
            final var config = defaults.get();
            // gives the admin of a dedicated server something to edit
            if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
                save(fileName, config);
            }
            return config;
        }

        try {
            final var config = GSON.fromJson(Files.readString(file), type);
            return config == null ? defaults.get() : config;
        } catch (IOException | JsonParseException e) {
            RadiosSimpleVoiceRadio.LOGGER.warn("Failed to read {}, using defaults", fileName, e);
            return defaults.get();
        }
    }

    public static void save(String fileName, Object config) {
        final var file = resolve(fileName);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(config));
        } catch (IOException e) {
            RadiosSimpleVoiceRadio.LOGGER.warn("Failed to save {}", fileName, e);
        }
    }

    private static Path resolve(String fileName) {
        return FabricLoader.getInstance().getConfigDir().resolve(fileName);
    }
}
