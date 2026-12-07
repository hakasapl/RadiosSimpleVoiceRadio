package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import net.minecraft.server.level.ServerPlayer;

public class VoiceChatUtil {
    public static boolean hasSVCConnection(ServerPlayer player) {
        return getVCFromServerPlayer(player) != null;
    }

    public static boolean hasSVCConnection(UUID player) {
        final var serverAPI = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        if (serverAPI == null) {
            return false;
        }

        if (player == null) {
            return false;
        }

        return serverAPI.getConnectionOf(player) != null;
    }

    public static ServerPlayer getServerPlayerFromVC(VoicechatConnection vc) {
        if (vc == null || vc.getPlayer() == null || vc.getPlayer().getPlayer() == null) {
            return null;
        }

        if (vc.getPlayer().getPlayer() instanceof ServerPlayer vcPlayer) {
            return vcPlayer;
        }

        return null;
    }

    public static UUID getUUIDFromVC(VoicechatConnection vc) {
        final var vcPlayer = getServerPlayerFromVC(vc);
        if (vcPlayer == null) {
            return null;
        }

        return vcPlayer.getUUID();
    }

    public static String getUsernameFromVC(VoicechatConnection vc) {
        final var vcPlayer = getServerPlayerFromVC(vc);
        if (vcPlayer == null) {
            return null;
        }

        return vcPlayer.getName().toString();
    }

    public static VoicechatConnection getVCFromServerPlayer(ServerPlayer sp) {
        if (sp == null) {
            return null;
        }

        return getVCFromUUID(sp.getUUID());
    }

    public static VoicechatConnection getVCFromUUID(UUID vcUUID) {
        final var serverAPI = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        if (serverAPI == null) {
            return null;
        }

        return serverAPI.getConnectionOf(vcUUID);
    }
}
