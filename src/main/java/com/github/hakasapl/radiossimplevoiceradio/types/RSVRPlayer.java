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
        final var vcPlayer = (this.vc == null) ? null : this.vc.getPlayer();
        if (vcPlayer != null && vcPlayer.getPlayer() instanceof ServerPlayer serverPlayer) {
            this.player = serverPlayer;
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

        // players are considered equal on UUID only, other vars are irrelevant;
        // a null UUID means "not a valid player", which is never equal to anything
        RSVRPlayer other = (RSVRPlayer) o;
        final var otherUuid = other.getUUID();
        if (otherUuid != null && otherUuid.equals(this.uuid)) {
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
        return (uuid == null) ? 0 : uuid.hashCode();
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
