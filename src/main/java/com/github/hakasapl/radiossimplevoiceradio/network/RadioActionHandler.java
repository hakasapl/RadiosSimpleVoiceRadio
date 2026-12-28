package com.github.hakasapl.radiossimplevoiceradio.network;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsStation;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsTune;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;

/**
 * Runs the actions the client's radio GUI asks for, the same ones the commands
 * run
 */
public final class RadioActionHandler {
    private RadioActionHandler() {
    }

    public static void handle(RadioActionPayload payload, ServerPlayNetworking.Context context) {
        final var mcPlayer = context.player();
        if (!mcPlayer.isAlive()) {
            return;
        }

        final var player = PlayerList.get(mcPlayer);
        final var result = player == null ? ActionResult.fail("error.no_voicechat") : run(payload, player);

        final var color = result.success() ? ChatFormatting.GREEN : ChatFormatting.RED;
        mcPlayer.sendSystemMessage(result.message().copy().withStyle(color), true);
    }

    private static ActionResult run(RadioActionPayload payload, RSVRPlayer player) {
        final var target = payload.target();
        return switch (payload.action()) {
            case TUNE_IN -> ActionsTune.tuneIn(player, target);
            case TUNE_OUT -> ActionsTune.tuneOut(player);
            case CALL_IN -> ActionsCall.callIn(player);
            case CALL_OUT -> ActionsCall.callOut(player);
            case CALL_ACCEPT -> ActionsCall.callAccept(player, PlayerList.getByUsername(target));
            case CALL_DENY -> ActionsCall.callDeny(player, PlayerList.getByUsername(target));
            case CALL_END -> ActionsCall.callOut(player, PlayerList.getByUsername(target));
            case STATION_DOWN -> ActionsStation.stationDown(player, target);
            case STATION_UP -> ActionsStation.stationUp(player, target);
        };
    }
}
