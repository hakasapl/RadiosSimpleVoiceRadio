package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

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
    private @Nullable RadioStation tunedStation;
    private @Nullable RadioStation pendingStation;
    // also read by the voice chat threads
    private volatile @Nullable RadioStation liveStation;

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

    /**
     * Plays a note block sound that only this player hears. It has the volume of
     * note blocks in the sound settings.
     */
    public void playNote(Holder<SoundEvent> note) {
        final var player = getPlayer();
        if (player != null) {
            player.connection.send(new ClientboundSoundEntityPacket(note, SoundSource.RECORDS, player, 1.0F, 1.0F,
                    player.getRandom().nextLong()));
        }
    }

    public boolean isInVoiceGroup() {
        final var connection = getCurrentConnection();
        return connection != null && connection.isInGroup();
    }

    /**
     * Whether the player can neither hear nor be heard, because they disabled
     * voice chat or did not finish its first-time setup
     */
    public boolean isVoiceChatDisabled() {
        final var connection = getCurrentConnection();
        return connection != null && connection.isDisabled();
    }

    // a connection only knows the state from when it was created, so this needs
    // a fresh one
    @Nullable
    private VoicechatConnection getCurrentConnection() {
        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.getServerApi();
        return serverApi == null ? null : serverApi.getConnectionOf(uuid);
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
