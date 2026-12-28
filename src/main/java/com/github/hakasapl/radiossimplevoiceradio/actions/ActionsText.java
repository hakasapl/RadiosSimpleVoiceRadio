package com.github.hakasapl.radiossimplevoiceradio.actions;

import static com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil.tr;

import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

import net.minecraft.util.StringUtil;

public final class ActionsText {
    private ActionsText() {
    }

    /**
     * Send a message to the host of the station the player is tuned into
     */
    public static ActionResult textIn(RSVRPlayer player, String message) {
        final var station = StationUtil.getTunedInStation(player);
        return station == null ? ActionResult.fail("error.not_tuned_in") : textIn(player, message, station);
    }

    /**
     * Send a message to the host of a station
     */
    public static ActionResult textIn(RSVRPlayer player, String message, String callsign) {
        final var station = PersistentState.findStation(callsign);
        return station == null ? ActionResult.fail("text.in_not_found") : textIn(player, message, station);
    }

    private static ActionResult textIn(RSVRPlayer player, String message, RadioStation station) {
        if (!station.isUp()) {
            return ActionResult.fail("error.station_down", station.getCallsign());
        }

        // a command can be longer than a chat message, the packet cannot
        final var trimmed = StringUtil.trimChatMessage(message);
        RadioNetworking.sendTextEntry(station.getHost(), player.getUsername(), trimmed);
        ChatUtil.notifyHost(station, tr("text.incoming", player.getUsername(), trimmed));

        return ActionResult.ok("text.in_success", station.getCallsign());
    }
}
