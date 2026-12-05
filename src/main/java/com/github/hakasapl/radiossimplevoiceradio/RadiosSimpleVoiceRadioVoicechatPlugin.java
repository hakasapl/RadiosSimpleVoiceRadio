package com.github.hakasapl.radiossimplevoiceradio;

import de.maxhenkel.voicechat.api.ServerPlayer;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatClientApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.events.ClientVoicechatInitializationEvent;
import de.maxhenkel.voicechat.api.events.CreateGroupEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.JoinGroupEvent;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import net.minecraft.network.chat.Component;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

public class RadiosSimpleVoiceRadioVoicechatPlugin implements VoicechatPlugin {

    public static VoicechatApi voicechatApi;
    public static VoicechatServerApi voicechatServerApi;
    public static VoicechatClientApi voicechatClientApi;

    public static String RADIO_STATIC_CATEGORY = "rsvr_radio_static";
    public static String RADIO_DISC_CATEGORY = "rsvr_radio_disc";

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
        registration.registerEvent(JoinGroupEvent.class, this::onJoinGroup);
        registration.registerEvent(CreateGroupEvent.class, this::onCreateGroup);
    }

    private void onServerStarted(VoicechatServerStartedEvent event) {
        voicechatServerApi = event.getVoicechat();

        VolumeCategory radioStaticCat = voicechatServerApi.volumeCategoryBuilder()
                .setId(RADIO_STATIC_CATEGORY)
                .setName("Radio Station Global Volume")
                .setDescription("The volume of directly tuned-in radio stations")
                .build();
        voicechatServerApi.registerVolumeCategory(radioStaticCat);

        VolumeCategory radioDiscCat = voicechatServerApi.volumeCategoryBuilder()
                .setId(RADIO_DISC_CATEGORY)
                .setName("Radio Station Music Disc Volume")
                .setDescription("The volume of music disc tuned radio stations")
                .build();
        voicechatServerApi.registerVolumeCategory(radioDiscCat);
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
                s.bringDown();
                continue;
            }

            s.delStaticListenerByUUID(event.getPlayerUuid());
        }
    }

    private void onJoinGroup(JoinGroupEvent event) {
        if (event.getConnection() == null || event.getConnection().getPlayer() == null) {
            return;
        }

        denyGroupIfHosting(event.getConnection().getPlayer(), event::cancel);
    }

    private void onCreateGroup(CreateGroupEvent event) {
        if (event.getConnection() == null || event.getConnection().getPlayer() == null) {
            return;
        }

        denyGroupIfHosting(event.getConnection().getPlayer(), event::cancel);
    }

    private void denyGroupIfHosting(ServerPlayer player, Runnable deny) {
        if (!StationUtil.isHostingStation(player.getUuid())) {
            return;
        }

        deny.run();

        if (player.getPlayer() instanceof net.minecraft.server.level.ServerPlayer mcPlayer) {
            mcPlayer.sendSystemMessage(
                    Component.literal("You cannot join a group while hosting a radio station."));
        }
    }
}
