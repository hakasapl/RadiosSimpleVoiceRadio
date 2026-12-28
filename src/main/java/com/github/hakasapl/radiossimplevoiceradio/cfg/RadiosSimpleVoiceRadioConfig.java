package com.github.hakasapl.radiossimplevoiceradio.cfg;

/**
 * The settings of the server, or of the local world in singleplayer
 */
public final class RadiosSimpleVoiceRadioConfig {
    // 0 means unlimited stations per user
    public static final int UNLIMITED_STATIONS = 0;

    // highest value offered by the Mod Menu slider
    public static final int MAX_STATIONS_PER_USER_CAP = 32;

    private static final String FILE_NAME = "radios-simple-voice-radio-server.json";
    private static final RadiosSimpleVoiceRadioConfig INSTANCE = ConfigFile.load(FILE_NAME,
            RadiosSimpleVoiceRadioConfig.class, RadiosSimpleVoiceRadioConfig::new);

    private int maxStationsPerUser = 1;
    private boolean quickCommands = true;

    private RadiosSimpleVoiceRadioConfig() {
    }

    public static RadiosSimpleVoiceRadioConfig get() {
        return INSTANCE;
    }

    public int getMaxStationsPerUser() {
        return maxStationsPerUser;
    }

    public void setMaxStationsPerUser(int value) {
        this.maxStationsPerUser = value;
        ConfigFile.save(FILE_NAME, this);
    }

    public boolean isQuickCommandsEnabled() {
        return quickCommands;
    }

    public void setQuickCommands(boolean value) {
        this.quickCommands = value;
        ConfigFile.save(FILE_NAME, this);
    }
}
