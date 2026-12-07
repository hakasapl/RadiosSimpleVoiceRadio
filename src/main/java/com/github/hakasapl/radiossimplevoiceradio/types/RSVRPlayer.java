package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.ArrayList;
import java.util.UUID;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import net.minecraft.server.level.ServerPlayer;

public class RSVRPlayer {
    // statics
    private static ArrayList<RSVRPlayer> playerList = new ArrayList<>();

    public static boolean addPlayer(VoicechatConnection vc) {
        final var newPlayer = new RSVRPlayer(vc);
        return playerList.add(newPlayer);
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

    private VoicechatConnection vc = null;
    private ServerPlayer player = null;
    private UUID uuid = null;
    private String username = null;

    public RSVRPlayer(VoicechatConnection vc) {
        if (this.vc == null) {
            return;
        }

        this.vc = vc;

        // find player
        if (this.vc != null && vc.getPlayer() instanceof ServerPlayer) {
            this.player = (ServerPlayer) vc.getPlayer();
        }

        if (this.player != null) {
            this.uuid = this.player.getUUID();
            this.username = this.player.getName().toString();
        }
    }

    public boolean equals(Object o) {
        // if itself, is equal
        if (o == this) {
            return true;
        }

        // if not a radio station object, not equal
        if (!(o instanceof RSVRPlayer)) {
            return false;
        }

        // we consider radio stations equal on callsign only, other vars are irrelevant
        RSVRPlayer player = (RSVRPlayer) o;
        if (player.getUUID().equals(this.getUUID())) {
            return true;
        }

        // otherwise not equal
        return false;
    }

    public VoicechatConnection getVoicechatConnection() {
        return vc;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public UUID getUUID() {
        return uuid;
    }

    public String getUsername() {
        return username;
    }
}
