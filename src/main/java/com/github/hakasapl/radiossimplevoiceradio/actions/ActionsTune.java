package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

public class ActionsTune {
    /**
     * Tune into a radio station that is up
     * 
     * @param invokePlayer player who requested this action
     * @param callsign     Callsign of radio station to tune into
     * @return ActionState about success
     */
    public static ActionResult tuneIn(RSVRPlayer invokePlayer, String callsign) {
        final var station = PersistentState.getSingleton().getStation(callsign);
        if (station == null) {
            return new ActionResult(String.format("Station %s does not exist", callsign), 1);
        }

        if (StationUtil.isHostingStation(invokePlayer, true)) {
            // station is down
            return new ActionResult("You cannot tune into a station while hosting one or called into one", 1);
        }

        if (!station.isUp()) {
            // station is down
            return new ActionResult(String.format("Station %s is down", callsign), 1);
        }

        // tune out anything they are tuned into
        tuneOutAllStations(invokePlayer);
        station.addStaticListener(invokePlayer);

        return new ActionResult(String.format("Tuned into station %s", callsign), 0);
    }

    /**
     * Tune out of the current listening station
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult tuneOut(RSVRPlayer invokePlayer) {
        // tune out anything they are tuned into
        if (tuneOutAllStations(invokePlayer)) {
            return new ActionResult("Tuned out successfully", 0);
        }

        return new ActionResult("You are not tuned into anything", 1);
    }

    /**
     * Helper that tunes out a voicechat client from all stations
     * 
     * @param invokePlayer player to tune out of all stations
     * @return true if client was tuned out of anything
     */
    private static boolean tuneOutAllStations(RSVRPlayer invokePlayer) {
        boolean result = false;
        for (final var s : PersistentState.getSingleton().getStations()) {
            result |= s.delStaticListener(invokePlayer);
        }

        return result;
    }
}
