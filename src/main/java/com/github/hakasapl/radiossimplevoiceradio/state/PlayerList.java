package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

import net.minecraft.server.level.ServerPlayer;

/**
 * The known RSVR players by UUID. Only used on the server thread.
 */
public final class PlayerList {
    private static final Map<UUID, RSVRPlayer> PLAYERS = new HashMap<>();

    private PlayerList() {
    }

    /**
     * @return the RSVR player, or null if they have no voice chat connection
     */
    @Nullable
    public static RSVRPlayer get(@Nullable ServerPlayer player) {
        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        if (player == null || serverApi == null) {
            return null;
        }

        return PLAYERS.computeIfAbsent(player.getUUID(), uuid -> {
            final var connection = serverApi.getConnectionOf(uuid);
            return connection == null ? null : new RSVRPlayer(player, connection);
        });
    }

    @Nullable
    public static RSVRPlayer getByUsername(String username) {
        final var server = RadiosSimpleVoiceRadio.SERVER;
        return server == null ? null : get(server.getPlayerList().getPlayerByName(username));
    }

    @Nullable
    public static RSVRPlayer remove(UUID uuid) {
        return PLAYERS.remove(uuid);
    }

    public static void clear() {
        PLAYERS.clear();
    }
}
