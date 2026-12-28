package com.github.hakasapl.radiossimplevoiceradio.client.cfg;

import com.github.hakasapl.radiossimplevoiceradio.cfg.ConfigFile;

/**
 * The settings of the player's own client
 */
public final class RadiosSimpleVoiceRadioClientConfig {
    private static final String FILE_NAME = "radios-simple-voice-radio-client.json";
    private static final RadiosSimpleVoiceRadioClientConfig INSTANCE = ConfigFile.load(FILE_NAME,
            RadiosSimpleVoiceRadioClientConfig.class, RadiosSimpleVoiceRadioClientConfig::new);

    private boolean showIconWhenHosting = true;
    private boolean showIconWhenTunedIn = true;

    private RadiosSimpleVoiceRadioClientConfig() {
    }

    public static RadiosSimpleVoiceRadioClientConfig get() {
        return INSTANCE;
    }

    public boolean isShowIconWhenHosting() {
        return showIconWhenHosting;
    }

    public void setShowIconWhenHosting(boolean value) {
        this.showIconWhenHosting = value;
        ConfigFile.save(FILE_NAME, this);
    }

    public boolean isShowIconWhenTunedIn() {
        return showIconWhenTunedIn;
    }

    public void setShowIconWhenTunedIn(boolean value) {
        this.showIconWhenTunedIn = value;
        ConfigFile.save(FILE_NAME, this);
    }
}
