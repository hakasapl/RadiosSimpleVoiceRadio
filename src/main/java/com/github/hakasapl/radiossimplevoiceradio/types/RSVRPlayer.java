package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.UUID;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import net.minecraft.server.level.ServerPlayer;

public class RSVRPlayer {
    private VoicechatConnection vc = null;
    private ServerPlayer player = null;
    private UUID uuid = null;
    private String username = null;

    public RSVRPlayer(VoicechatConnection vc) {
        this.vc = vc;

        // find player
        if (this.vc != null && vc.getPlayer().getPlayer() instanceof ServerPlayer) {
            this.player = (ServerPlayer) vc.getPlayer().getPlayer();
        }

        if (this.player != null) {
            this.uuid = this.player.getUUID();
            this.username = this.player.getName().getString();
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

    public boolean isValid() {
        return vc != null && player != null && uuid != null && username != null;
    }

    @Override
    public int hashCode() {
        return uuid.hashCode();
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
