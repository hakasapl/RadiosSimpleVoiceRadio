package com.github.hakasapl.radiossimplevoiceradio.client.cfg;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

public final class RadioKeybinds {
    // our own category so the keybinding shows up under its own section
    // in the Controls menu
    public static final KeyMapping.Category RADIO_CATEGORY = KeyMapping.Category.register(
            RadiosSimpleVoiceRadio.id("radio"));

    public static final KeyMapping OPEN_STATION_SCREEN = new KeyMapping(
            "key.radios-simple-voice-radio.open_station_screen",
            InputConstants.KEY_F8,
            RADIO_CATEGORY);

    private RadioKeybinds() {
    }

    public static void register() {
        KeyMappingHelper.registerKeyMapping(OPEN_STATION_SCREEN);
    }
}
