package com.github.hakasapl.radiossimplevoiceradio.network;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsTune;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.VoiceChatUtil;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class RadioActionHandler {

    private RadioActionHandler() {
    }

    public static void handle(RadioActionPayload payload, ServerPlayNetworking.Context context) {
        final var player = context.player();
        if (player == null || !player.isAlive()) {
            return;
        }

        final var rsvrPlayer = resolvePlayer(player);
        if (rsvrPlayer == null) {
            // no voicechat connection (or RSVR not yet initialized) - same guard as the CLI
            RadioNetworking.sendActionResult(player, new ActionResult(
                    Component.translatable("radios_simple_voice_radio.error.no_voicechat"),
                    1));
            return;
        }

        final ActionResult result;
        switch (payload.action()) {
            case RadioActionPayload.TUNE_IN -> result = ActionsTune.tuneIn(rsvrPlayer, payload.callsign());
            case RadioActionPayload.TUNE_OUT -> result = ActionsTune.tuneOut(rsvrPlayer);
            case RadioActionPayload.CALL_IN -> result = ActionsCall.callIn(rsvrPlayer);
            case RadioActionPayload.CALL_OUT -> result = ActionsCall.callOut(rsvrPlayer);
            default -> {
                RadiosSimpleVoiceRadio.LOGGER.warn("Unknown radio GUI action id: {}", payload.action());
                return;
            }
        }

        RadioNetworking.sendActionResult(player, result);
    }

    private static RSVRPlayer resolvePlayer(ServerPlayer player) {
        var rsvrPlayer = PlayerList.getPlayerByServerPlayer(player);

        // if for some reason the original player never made it in due to some race
        // condition BS we catch up here.
        if (rsvrPlayer == null || rsvrPlayer.getPlayer() != player) {
            rsvrPlayer = null;
            final var connection = VoiceChatUtil.getVCFromServerPlayer(player);
            if (connection != null && PlayerList.addPlayer(connection)) {
                rsvrPlayer = PlayerList.getPlayerByServerPlayer(player);
            }
        }

        return rsvrPlayer;
    }
}
