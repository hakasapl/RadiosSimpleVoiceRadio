package com.github.hakasapl.radiossimplevoiceradio;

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
import de.maxhenkel.voicechat.api.events.PlayerConnectedEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import net.minecraft.network.chat.Component;

import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.Enumeration;
import java.util.UUID;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;

import org.apache.logging.log4j.core.config.plugins.Plugin;

import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

public class RadiosSimpleVoiceRadioVoicechatPlugin implements VoicechatPlugin {

    public static VoicechatApi voicechatApi;
    public static VoicechatServerApi voicechatServerApi;
    public static VoicechatClientApi voicechatClientApi;

    public static String RADIO_STATIC_CATEGORY = "rsvr_static";
    public static String RADIO_DISC_CATEGORY = "rsvr_disc";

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
        registration.registerEvent(PlayerConnectedEvent.class, this::onPlayerConnected);
        registration.registerEvent(JoinGroupEvent.class, this::onJoinGroup);
        registration.registerEvent(CreateGroupEvent.class, this::onCreateGroup);
    }

    private void onServerStarted(VoicechatServerStartedEvent event) {
        voicechatServerApi = event.getVoicechat();

        VolumeCategory radioStaticCat = voicechatServerApi.volumeCategoryBuilder()
                .setId(RADIO_STATIC_CATEGORY)
                .setName("Radio")
                .setDescription("The volume of directly tuned-in radio stations")
                .setIcon(getIcon("category_radio.png"))
                .build();
        voicechatServerApi.registerVolumeCategory(radioStaticCat);

        VolumeCategory radioDiscCat = voicechatServerApi.volumeCategoryBuilder()
                .setId(RADIO_DISC_CATEGORY)
                .setName("Radio Discs")
                .setDescription("The volume of music disc tuned radio stations")
                .setIcon(getIcon("category_radio_disc.png"))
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

        final var senderPlayer = PlayerList.getPlayerByVoicechatConnection(event.getSenderConnection());

        // Check if whispering
        final var micPacket = event.getPacket();
        if (micPacket.isWhispering()) {
            // If whispering, we don't want to forward packets at all
            return;
        }

        final var upStation = StationUtil
                .getLiveStationByHosts(senderPlayer, true);
        if (upStation == null) {
            // No station is up and broadcasting for this user
            return;
        }

        // send packet to every channel for this radio
        final var statChannel = upStation.getStaticChannel();
        if (statChannel == null) {
            return;
        }

        statChannel.setFilter(p -> !p.getUuid().equals(senderPlayer.getUUID()));
        statChannel.send(micPacket);
        statChannel.setFilter(null);

        for (final var c : upStation.getDiscChannels()) {
            c.send(micPacket);
        }

        // Restrict mic packets to the radio ONLY
        event.cancel();
    }

    private void onPlayerConnected(PlayerConnectedEvent event) {
        final var playerVC = event.getConnection();
        executeOnServerThread(() -> {
            PlayerList.addPlayer(playerVC);
        });
    }

    private void onPlayerDisconnected(PlayerDisconnectedEvent event) {
        executeOnServerThread(() -> removePlayerFromStations(event.getPlayerUuid()));
    }

    public static void removePlayerFromStations(UUID playerUuid) {
        final var disconPlayer = PlayerList.getPlayerByUUID(playerUuid);
        if (disconPlayer == null) {
            // player was never tracked
            RadiosSimpleVoiceRadio.LOGGER.debug("Disconnect cleanup for untracked player {}",
                    playerUuid);
            return;
        }

        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return;
        }

        for (final var s : pState.getStations()) {
            if (!s.isUp()) {
                // if station isn't up, nothing to do
                continue;
            }

            if (s.getHost().equals(disconPlayer)) {
                // the disconnected player owns this channel
                // set it down
                s.bringDown();
                continue;
            }

            // refresh the host's call log when a caller leaves the station
            final var wasOnCall = s.delCaller(disconPlayer) || s.delPendingCaller(disconPlayer);
            s.delStaticListener(disconPlayer);
            if (wasOnCall) {
                RadioNetworking.syncCallLog(s.getHost());
            }
        }

        // no operations can be using this object after it gets deleted here
        PlayerList.delPlayer(playerUuid);
    }

    private void onJoinGroup(JoinGroupEvent event) {
        final var player = PlayerList.getPlayerByVoicechatConnection(event.getConnection());
        denyGroupIfHosting(player, event::cancel);
    }

    private void onCreateGroup(CreateGroupEvent event) {
        final var player = PlayerList.getPlayerByVoicechatConnection(event.getConnection());
        denyGroupIfHosting(player, event::cancel);
    }

    private void denyGroupIfHosting(RSVRPlayer player, Runnable deny) {
        if (!StationUtil.isHostingStation(player, true)) {
            return;
        }

        deny.run();

        if (player.getPlayer() instanceof net.minecraft.server.level.ServerPlayer mcPlayer) {
            final var msgCmp = Component.translatable("radios_simple_voice_radio.error.group_while_hosting");
            executeOnServerThread(() -> {
                mcPlayer.sendSystemMessage(msgCmp);
            });
        }
    }

    private void executeOnServerThread(Runnable runnable) {
        final var server = RadiosSimpleVoiceRadio.SERVER;
        if (server == null) {
            return;
        }

        if (Thread.currentThread() == server.getRunningThread()) {
            // if the current thread is the server thread, we can just run
            runnable.run();
            return;
        }

        server.execute(runnable);
    }

    @Nullable
    private int[][] getIcon(String path) {
        try {
            Enumeration<URL> resources = Plugin.class.getClassLoader().getResources(path);
            while (resources.hasMoreElements()) {
                BufferedImage bufferedImage = ImageIO.read(resources.nextElement().openStream());
                if (bufferedImage.getWidth() != 16) {
                    continue;
                }
                if (bufferedImage.getHeight() != 16) {
                    continue;
                }
                int[][] image = new int[16][16];
                for (int x = 0; x < bufferedImage.getWidth(); x++) {
                    for (int y = 0; y < bufferedImage.getHeight(); y++) {
                        image[x][y] = bufferedImage.getRGB(x, y);
                    }
                }
                return image;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}
