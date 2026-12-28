package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

import net.minecraft.server.level.ServerPlayer;

/**
 * The known RSVR players by UUID. Only used on the server thread, except for
 * {@link #getLiveStation}.
 */
public final class PlayerList {
    private static final Map<UUID, RSVRPlayer> PLAYERS = new ConcurrentHashMap<>();

    private PlayerList() {
    }

    /**
     * @return the RSVR player, or null if they are not connected to the voice chat
     */
    @Nullable
    public static RSVRPlayer get(@Nullable ServerPlayer player) {
        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.getServerApi();
        if (player == null || serverApi == null) {
            return null;
        }

        // voice chat also has a connection for players who do not use it
        final var connection = serverApi.getConnectionOf(player.getUUID());
        if (connection == null || !connection.isConnected()) {
            return null;
        }

        return PLAYERS.computeIfAbsent(player.getUUID(), uuid -> new RSVRPlayer(player, connection));
    }

    @Nullable
    public static RSVRPlayer getByUsername(String username) {
        final var server = RadiosSimpleVoiceRadio.getServer();
        return server == null ? null : get(server.getPlayerList().getPlayerByName(username));
    }

    /**
     * The station a player is on the air with. Safe to call from the voice chat
     * threads.
     */
    @Nullable
    public static RadioStation getLiveStation(UUID uuid) {
        final var player = PLAYERS.get(uuid);
        return player == null ? null : player.getLiveStation();
    }

    @Nullable
    public static RSVRPlayer remove(UUID uuid) {
        return PLAYERS.remove(uuid);
    }

    public static void clear() {
        PLAYERS.clear();
    }
}
