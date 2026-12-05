package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

public class ActionsCall {
    /**
     * Call into currently connected radio station
     * 
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState callIn(UUID callerUUID) {
        final var listeningStation = StationUtil.getTunedInStation(callerUUID);
        if (listeningStation == null) {
            return new ActionState("You are not tuned into a station", 1).logMessage();
        }

        return callIn(callerUUID, listeningStation);
    }

    /**
     * Call into currently connected radio station
     * 
     * @param callerUUID UUID who requested this action
     * @param callsign   Station to call into
     * @return ActionState about success
     */
    public static ActionState callIn(UUID callerUUID, String callsign) {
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
     * Call into currently connected radio station
     * 
     * @param callerUUID UUID who requested this action
     * @param station    Station to call into
     * @return ActionState about success
     */
    public static ActionState callIn(UUID callerUUID, RadioStation station) {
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
     * Call out of the current station called into, or end a pending callIn
     * 
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState callOut(UUID callerUUID) {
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
