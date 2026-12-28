package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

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
            return ActionResult.fail("error.station_down", station.getCallsign());
        }

        if (player.getTunedStation() == station) {
            return ActionResult.fail("tune.in_already", station.getCallsign());
        }

        if (player.getLiveStation() != null) {
            return ActionResult.fail("tune.in_hosting");
        }

        station.addListener(player);
        return ActionResult.ok("tune.in_success", station.getCallsign());
    }

    /**
     * Tune out of the current station, which also ends a live or pending call
     */
    public static ActionResult tuneOut(RSVRPlayer player) {
        final boolean callEnded = ActionsCall.hangUp(player) != null;
        final var station = player.getTunedStation();
        final boolean tunedOut = station != null && station.removeListener(player);
        return callEnded || tunedOut ? ActionResult.ok("tune.out_success") : ActionResult.fail("tune.out_nothing");
    }
}
