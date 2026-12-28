package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

public final class ActionsTune {
    private ActionsTune() {
    }

    /**
     * Tune into a station that is up, and out of the one the player was tuned
     * into before
     */
    public static ActionResult tuneIn(RSVRPlayer player, String callsign) {
        final var station = PersistentState.findStation(callsign);
        if (station == null) {
            return ActionResult.fail("error.station_missing", callsign);
        }

        if (!station.isUp()) {
            return ActionResult.fail("error.station_down", callsign);
        }

        if (station.isListener(player)) {
            return ActionResult.fail("tune.in_already", callsign);
        }

        if (RadioStation.getLive(player) != null) {
            return ActionResult.fail("tune.in_hosting");
        }

        removeListener(player);
        station.addListener(player);
        return ActionResult.ok("tune.in_success", callsign);
    }

    /**
     * Tune out of the current station, which also ends a live or pending call
     */
    public static ActionResult tuneOut(RSVRPlayer player) {
        final boolean callEnded = ActionsCall.hangUp(player) != null;
        final boolean tunedOut = removeListener(player);
        return callEnded || tunedOut ? ActionResult.ok("tune.out_success") : ActionResult.fail("tune.out_nothing");
    }

    private static boolean removeListener(RSVRPlayer player) {
        final var station = StationUtil.getTunedInStation(player);
        return station != null && station.removeListener(player);
    }
}
