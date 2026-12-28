package com.github.hakasapl.radiossimplevoiceradio;

import java.io.IOException;
import java.util.UUID;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;
import javax.imageio.ImageIO;

import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.CreateGroupEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.JoinGroupEvent;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import net.minecraft.server.MinecraftServer;

/**
 * The connection to Simple Voice Chat. Its events can run on the voice chat
 * threads.
 */
public final class RadiosSimpleVoiceRadioVoicechatPlugin implements VoicechatPlugin {

    public static final String RADIO_STATIC_CATEGORY = "rsvr_static";
    public static final String RADIO_DISC_CATEGORY = "rsvr_disc";

    private static volatile @Nullable VoicechatServerApi voicechatServerApi;

    /**
     * The voice chat API, or null before the voice chat server has started
     */
    @Nullable
    public static VoicechatServerApi getServerApi() {
        return voicechatServerApi;
    }

    @Override
    public String getPluginId() {
        return RadiosSimpleVoiceRadio.MOD_ID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, this::onServerStarted);
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
        registration.registerEvent(PlayerDisconnectedEvent.class, this::onPlayerDisconnected);
        registration.registerEvent(JoinGroupEvent.class,
                event -> denyGroupIfLive(event.getConnection(), event::cancel));
        registration.registerEvent(CreateGroupEvent.class,
                event -> denyGroupIfLive(event.getConnection(), event::cancel));
    }

    private void onServerStarted(VoicechatServerStartedEvent event) {
        final var serverApi = event.getVoicechat();
        registerCategory(serverApi, RADIO_STATIC_CATEGORY, "category.radio", "Radio",
                "The volume of directly tuned-in radio stations", "radio.png");
        registerCategory(serverApi, RADIO_DISC_CATEGORY, "category.radio_disc", "Radio Discs",
                "The volume of music disc tuned radio stations", "radio_disc.png");
        voicechatServerApi = serverApi;
    }

    /**
     * The name and description are for players who do not have the translation
     */
    private static void registerCategory(VoicechatServerApi serverApi, String id, String key, String name,
            String description, String icon) {
        final var translationKey = ChatUtil.KEY_PREFIX + key;
        serverApi.registerVolumeCategory(serverApi.volumeCategoryBuilder()
                .setId(id)
                .setName(name)
                .setNameTranslationKey(translationKey)
                .setDescription(description)
                .setDescriptionTranslationKey(translationKey + ".description")
                .setIcon(readIcon(icon))
                .build());
    }

    /**
     * Sends the voice of hosts and live callers to their station instead of the
     * players around them. Whispering stays off the radio.
     */
    private void onMicrophonePacket(MicrophonePacketEvent event) {
        final var sender = getUUID(event.getSenderConnection());
        final var station = sender == null ? null : PlayerList.getLiveStation(sender);
        if (station == null || event.getPacket().isWhispering()) {
            return;
        }

        station.broadcast(sender, event.getPacket());
        event.cancel();
    }

    private void onPlayerDisconnected(PlayerDisconnectedEvent event) {
        final var uuid = event.getPlayerUuid();
        executeOnServerThread(server -> RadiosSimpleVoiceRadio.removePlayer(uuid));
    }

    private void denyGroupIfLive(@Nullable VoicechatConnection connection, Runnable deny) {
        final var uuid = getUUID(connection);
        if (uuid == null || PlayerList.getLiveStation(uuid) == null) {
            return;
        }

        deny.run();
        executeOnServerThread(server -> {
            final var player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                player.sendSystemMessage(
                        ChatUtil.tr("error.group_while_live").withStyle(ChatUtil.COLOR_ERROR));
            }
        });
    }

    @Nullable
    private static UUID getUUID(@Nullable VoicechatConnection connection) {
        return connection == null ? null : connection.getPlayer().getUuid();
    }

    private static void executeOnServerThread(Consumer<MinecraftServer> action) {
        final var server = RadiosSimpleVoiceRadio.getServer();
        if (server != null) {
            // runs right away when this already is the server thread
            server.execute(() -> action.accept(server));
        }
    }

    /**
     * Reads a 16x16 icon. A server has no resource packs, so it comes straight
     * from the jar.
     */
    private static int @Nullable [][] readIcon(String fileName) {
        final var path = "/assets/" + RadiosSimpleVoiceRadio.MOD_ID + "/textures/category/" + fileName;
        try (var stream = RadiosSimpleVoiceRadioVoicechatPlugin.class.getResourceAsStream(path)) {
            final var image = ImageIO.read(stream);
            final var icon = new int[16][16];
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    icon[x][y] = image.getRGB(x, y);
                }
            }
            return icon;
        } catch (IOException | RuntimeException e) {
            RadiosSimpleVoiceRadio.LOGGER.warn("Failed to read the volume category icon {}", path, e);
            return null;
        }
    }
}
