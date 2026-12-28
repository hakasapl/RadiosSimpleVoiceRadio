package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * A player with a voice chat connection. Two instances are equal when they are
 * the same player (UUID).
 */
public final class RSVRPlayer {
    private final UUID uuid;
    private final String username;
    private final VoicechatConnection voicechatConnection;

    // What the player is doing. Only RadioStation changes these, together with
    // its own lists, so a player can never be in two places at once.
    private RadioStation tunedStation;
    private RadioStation pendingStation;
    // also read by the voice chat threads
    private volatile RadioStation liveStation;

    // whether the player's client currently shows the host log panel
    private boolean hostPanelVisible = false;

    public RSVRPlayer(ServerPlayer player, VoicechatConnection voicechatConnection) {
        this.uuid = player.getUUID();
        this.username = player.getName().getString();
        this.voicechatConnection = voicechatConnection;
    }

    public UUID getUUID() {
        return uuid;
    }

    public String getUsername() {
        return username;
    }

    public VoicechatConnection getVoicechatConnection() {
        return voicechatConnection;
    }

    /**
     * The current player entity. It is looked up every time because the server
     * replaces it on respawn.
     *
     * @return the player, or null if they are no longer on the server
     */
    @Nullable
    public ServerPlayer getPlayer() {
        final var server = RadiosSimpleVoiceRadio.getServer();
        return server == null ? null : server.getPlayerList().getPlayer(uuid);
    }

    public void sendMessage(Component message) {
        final var player = getPlayer();
        if (player != null) {
            player.sendSystemMessage(message);
        }
    }

    public boolean isInVoiceGroup() {
        // a connection only knows the group from when it was created, so this
        // needs a fresh one
        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.getServerApi();
        final var connection = serverApi == null ? null : serverApi.getConnectionOf(uuid);
        return connection != null && connection.isInGroup();
    }

    /**
     * The station the player is tuned into
     */
    @Nullable
    public RadioStation getTunedStation() {
        return tunedStation;
    }

    void setTunedStation(@Nullable RadioStation station) {
        this.tunedStation = station;
    }

    /**
     * The station the player is calling, until the host accepts
     */
    @Nullable
    public RadioStation getPendingStation() {
        return pendingStation;
    }

    void setPendingStation(@Nullable RadioStation station) {
        this.pendingStation = station;
    }

    /**
     * The station the player is on the air with, either as host or as caller
     */
    @Nullable
    public RadioStation getLiveStation() {
        return liveStation;
    }

    void setLiveStation(@Nullable RadioStation station) {
        this.liveStation = station;
    }

    /**
     * The station the player is hosting
     */
    @Nullable
    public RadioStation getHostedStation() {
        final var station = liveStation;
        return station != null && equals(station.getHost()) ? station : null;
    }

    public boolean isHostPanelVisible() {
        return hostPanelVisible;
    }

    public void setHostPanelVisible(boolean visible) {
        this.hostPanelVisible = visible;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RSVRPlayer other && uuid.equals(other.uuid);
    }

    @Override
    public int hashCode() {
        return uuid.hashCode();
    }
}
