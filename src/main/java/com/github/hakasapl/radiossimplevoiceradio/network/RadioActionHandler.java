package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.function.Function;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsStation;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsTune;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

/**
 * Runs the actions the client's radio GUI asks for, the same ones the commands
 * run
 */
public final class RadioActionHandler {
    private RadioActionHandler() {
    }

    /**
     * @param allowed false if the player is sending too many actions
     */
    static void handle(ServerPlayer mcPlayer, boolean allowed, Function<RSVRPlayer, ActionResult> action) {
        if (!mcPlayer.isAlive()) {
            return;
        }

        final var player = PlayerList.get(mcPlayer);
        final ActionResult result;
        if (!allowed) {
            result = ActionResult.fail("error.too_fast");
        } else if (player == null) {
            result = ActionResult.fail("error.no_voicechat");
        } else {
            result = action.apply(player);
        }

        final var color = result.success() ? ChatFormatting.GREEN : ChatFormatting.RED;
        mcPlayer.sendSystemMessage(result.message().copy().withStyle(color), true);
    }

    static ActionResult run(RadioActionPayload payload, RSVRPlayer player) {
        final var target = payload.target();
        return switch (payload.action()) {
            case TUNE_IN -> ActionsTune.tuneIn(player, target);
            case TUNE_OUT -> ActionsTune.tuneOut(player);
            case CALL_IN -> ActionsCall.callIn(player, target);
            case CALL_OUT -> ActionsCall.callOut(player);
            case CALL_ACCEPT -> ActionsCall.callAccept(player, PlayerList.getByUsername(target));
            case CALL_DENY -> ActionsCall.callDeny(player, PlayerList.getByUsername(target));
            case CALL_END -> ActionsCall.callOut(player, PlayerList.getByUsername(target));
            case STATION_DOWN -> ActionsStation.stationDown(player, target);
            case STATION_UP -> ActionsStation.stationUp(player, target);
            case STATION_ADD -> ActionsStation.stationAdd(player, target);
            case STATION_DEL -> ActionsStation.stationDel(player, target);
        };
    }
}
