package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.function.BiFunction;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsStation;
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
            // host log panel actions; the callsign field carries the target's
            // username
            case RadioActionPayload.CALL_ACCEPT -> result = callOnTarget(rsvrPlayer, payload.callsign(),
                    ActionsCall::callAccept);
            case RadioActionPayload.CALL_DENY -> result = callOnTarget(rsvrPlayer, payload.callsign(),
                    ActionsCall::callDeny);
            case RadioActionPayload.CALL_END -> result = callOnTarget(rsvrPlayer, payload.callsign(),
                    ActionsCall::callOut);
            // the host's stop broadcasting button; the callsign field carries
            // the hosted station's callsign
            case RadioActionPayload.STATION_DOWN -> result = ActionsStation.stationDown(rsvrPlayer,
                    payload.callsign());
            // the station list's start broadcasting button; no broadcast
            // message, the station list update already goes out
            case RadioActionPayload.STATION_UP -> result = ActionsStation.stationUp(rsvrPlayer,
                    payload.callsign(), false);
            default -> {
                RadiosSimpleVoiceRadio.LOGGER.warn("Unknown radio GUI action id: {}", payload.action());
                return;
            }
        }

        RadioNetworking.sendActionResult(player, result);
    }

    /**
     * Runs one of the host's call actions on another player resolved by
     * username
     */
    private static ActionResult callOnTarget(RSVRPlayer invokePlayer, String targetName,
            BiFunction<RSVRPlayer, RSVRPlayer, ActionResult> action) {
        final var targetPlayer = PlayerList.getPlayerByUsername(targetName);
        if (targetPlayer == null) {
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.error.no_voicechat_player"), 1);
        }

        return action.apply(invokePlayer, targetPlayer);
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
