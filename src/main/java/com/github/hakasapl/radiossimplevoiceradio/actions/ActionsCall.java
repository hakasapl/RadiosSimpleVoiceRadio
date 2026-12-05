package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;

public class ActionsCall {
    /**
     * Call into currently connected radio station
     * 
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState callIn(UUID callerUUID) {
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
