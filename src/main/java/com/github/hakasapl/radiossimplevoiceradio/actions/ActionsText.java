package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

public class ActionsText {
    /**
     * Text into the currently connected radio station
     * 
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState textIn(UUID callerUUID, String message) {
        final var listeningStation = StationUtil.getTunedInStation(callerUUID);
        if (listeningStation == null) {
            return new ActionState("You are not tuned into a station", 1).logMessage();
        }

        return textIn(callerUUID, message, listeningStation);
    }

    /**
     * Text into the currently connected radio station
     * 
     * @param callerUUID UUID who requested this action
     * @param callsign   callsign of radio station to text into
     * @return ActionState about success
     */
    public static ActionState textIn(UUID callerUUID, String message, String callsign) {
        //
        // Get Required Objects
        //

        //
        // Action Logic
        //

        // TODO!
        return null;
    }

    /**
     * Text into the currently connected radio station
     * 
     * @param callerUUID UUID who requested this action
     * @param callsign   callsign of radio station to text into
     * @return ActionState about success
     */
    private static ActionState textIn(UUID callerUUID, String message, RadioStation station) {
        //
        // Get Required Objects
        //

        //
        // Action Logic
        //

        // TODO!
        return null;
    }
}
