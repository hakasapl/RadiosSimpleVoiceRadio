package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;

public class ActionsDisc {
    /**
     * Burn a radio callsign on to the currently held disc
     * 
     * @param callsign   callsign of radio station to burn on disc
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState burnDisc(String callsign, UUID callerUUID) {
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
     * Reset a burned-in music disc back to stock
     * 
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState resetDisc(UUID callerUUID) {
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
