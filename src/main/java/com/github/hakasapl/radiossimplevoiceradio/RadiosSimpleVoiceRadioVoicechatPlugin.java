package com.github.hakasapl.radiossimplevoiceradio;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatClientApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.ClientVoicechatInitializationEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;

public class RadiosSimpleVoiceRadioVoicechatPlugin implements VoicechatPlugin {

    public static VoicechatApi voicechatApi;
    public static VoicechatServerApi voicechatServerApi;
    public static VoicechatClientApi voicechatClientApi;

    /**
     * @return the unique ID for this voice chat plugin
     */
    @Override
    public String getPluginId() {
        return RadiosSimpleVoiceRadio.MOD_ID;
    }

    /**
     * Called when the voice chat initializes the plugin.
     *
     * @param api the voice chat API
     */
    @Override
    public void initialize(VoicechatApi api) {
        voicechatApi = api;
        RadiosSimpleVoiceRadio.LOGGER.info("Radio's Simple Voice Radio Voicechat Plugin Initialized!");
    }

    /**
     * Called once by the voice chat to register all events.
     *
     * @param registration the event registration
     */
    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, this::onServerStarted);
        registration.registerEvent(ClientVoicechatInitializationEvent.class, this::onClientStarted);
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
        registration.registerEvent(PlayerDisconnectedEvent.class, this::onPlayerDisconnected);
        // TODO event for player disconnect to clean up listeners
        // TODO event for joining groups to prevent it for hosts
        // TODO event for setting volume group for radio
    }

    private void onServerStarted(VoicechatServerStartedEvent event) {
        voicechatServerApi = event.getVoicechat();
    }

    private void onClientStarted(ClientVoicechatInitializationEvent event) {
        voicechatClientApi = event.getVoicechat();
    }

    /**
     * For the purposes of this plugin, this event hook ensures microphone packets
     * go to the relevant radio channels. If no station is up for the client the
     * packet is coming from, this handler does nothing.
     * 
     * @param event
     */
    private void onMicrophonePacket(MicrophonePacketEvent event) {
        // Required null checks
        if (event == null || voicechatServerApi == null) {
            return;
        }

        // Define connection and save state
        final var savedRadioData = PersistentState.getSingleton();
        final var senderConnection = event.getSenderConnection();
        if (senderConnection == null || savedRadioData == null) {
            return;
        }

        // Check if whispering
        final var micPacket = event.getPacket();
        if (micPacket.isWhispering()) {
            // If whispering, we don't want to forward packets at all
            // TODO whispers should go to people that are called-in only
            return;
        }

        // Check if station is up
        final var senderUUID = senderConnection.getPlayer().getUuid();
        final var upStation = savedRadioData.getLiveStationByOwner(senderUUID);
        if (upStation == null) {
            // No station is up and broadcasting for this user
            return;
        }

        // send packet to every channel for this radio
        for (final var c : upStation.getAudioChannels()) {
            c.send(micPacket);
        }

        // Restrict mic packets to the radio ONLY
        event.cancel();
    }

    private void onPlayerDisconnected(PlayerDisconnectedEvent event) {
        final var savedRadioData = PersistentState.getSingleton();
        if (savedRadioData == null) {
            return;
        }

        final var disconUUID = event.getPlayerUuid();
        if (disconUUID == null) {
            return;
        }

        for (final var s : savedRadioData.getStations()) {
            if (!s.isUp()) {
                // if station isn't up, nothing to do
                continue;
            }

            if (s.getOwnerUUID() == event.getPlayerUuid()) {
                // the disconnected player owns this channel
                // set it down
                s.setDown();
                continue;
            }

            s.delStaticListenerByUUID(event.getPlayerUuid());
        }
    }
}
