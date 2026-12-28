package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.UUID;

import javax.annotation.Nullable;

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
        final var server = RadiosSimpleVoiceRadio.SERVER;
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
        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        final var connection = serverApi == null ? null : serverApi.getConnectionOf(uuid);
        return connection != null && connection.isInGroup();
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
