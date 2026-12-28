package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import net.minecraft.server.level.ServerPlayer;

public class PlayerList {
    // statics
    private static Set<RSVRPlayer> playerList = ConcurrentHashMap.newKeySet();

    public static boolean addPlayer(VoicechatConnection vc) {
        final var newPlayer = new RSVRPlayer(vc);
        if (!newPlayer.isValid()) {
            return false;
        }

        final var oldPlayer = getPlayerByUUID(newPlayer.getUUID());
        if (oldPlayer != null) {
            // player already known, so replace it
            playerList.remove(oldPlayer);
            refreshStationConnections(oldPlayer, newPlayer);
        }

        return playerList.add(newPlayer);
    }

    private static void refreshStationConnections(RSVRPlayer oldPlayer, RSVRPlayer newPlayer) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return;
        }

        for (final var s : pState.getStations()) {
            s.refreshPlayerConnection(oldPlayer, newPlayer);
        }
    }

    public static boolean delPlayer(UUID player) {
        final var oldPlayer = getPlayerByUUID(player);
        return playerList.remove(oldPlayer);
    }

    public static void clear() {
        playerList.clear();
    }

    public static Set<RSVRPlayer> getPlayerList() {
        return playerList;
    }

    public static RSVRPlayer getPlayerByVoicechatConnection(VoicechatConnection vc) {
        if (vc == null) {
            return null;
        }

        final var argPlayer = vc.getPlayer();
        if (argPlayer == null) {
            return null;
        }

        for (var p : getPlayerList()) {
            final var checkPlayer = p.getVoicechatConnection().getPlayer();
            if (checkPlayer != null && checkPlayer.getUuid().equals(argPlayer.getUuid())) {
                return p;
            }
        }

        return null;
    }

    public static RSVRPlayer getPlayerByServerPlayer(ServerPlayer sp) {
        if (sp == null) {
            return null;
        }

        for (var p : getPlayerList()) {
            // a stale entry may have lost its player reference, never NPE on it
            final var mcPlayer = p.getPlayer();
            if (mcPlayer != null && mcPlayer.getUUID().equals(sp.getUUID())) {
                return p;
            }
        }

        return null;
    }

    public static RSVRPlayer getPlayerByUUID(UUID player) {
        for (var p : getPlayerList()) {
            if (p.getUUID().equals(player)) {
                return p;
            }
        }

        return null;
    }

    public static RSVRPlayer getPlayerByUsername(String username) {
        for (var p : getPlayerList()) {
            if (p.getUsername().equals(username)) {
                return p;
            }
        }

        return null;
    }
}
