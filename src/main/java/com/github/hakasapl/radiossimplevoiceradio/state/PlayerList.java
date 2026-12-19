package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.ArrayList;
import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import net.minecraft.server.level.ServerPlayer;

public class PlayerList {
    // statics
    private static ArrayList<RSVRPlayer> playerList = new ArrayList<>();

    public static boolean addPlayer(VoicechatConnection vc) {
        final var newPlayer = new RSVRPlayer(vc);
        if (newPlayer.isValid()) {
            return playerList.add(newPlayer);
        }

        return false;
    }

    public static boolean delPlayer(UUID player) {
        final var oldPlayer = getPlayerByUUID(player);
        return playerList.remove(oldPlayer);
    }

    public static ArrayList<RSVRPlayer> getPlayerList() {
        return playerList;
    }

    public static RSVRPlayer getPlayerByVoicechatConnection(VoicechatConnection vc) {
        if (vc == null) {
            return null;
        }

        for (var p : getPlayerList()) {
            final var checkUUID = p.getVoicechatConnection().getPlayer().getUuid();
            if (checkUUID.equals(vc.getPlayer().getUuid())) {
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
            final var checkUUID = p.getPlayer().getUUID();
            if (checkUUID.equals(sp.getUUID())) {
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
