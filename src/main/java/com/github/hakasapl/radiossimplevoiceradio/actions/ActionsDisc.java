package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

public class ActionsDisc {
    /**
     * Burn a radio callsign on to the currently held disc
     * 
     * @param invokePlayer player who requested this action
     * @param callsign     callsign of radio station to burn on disc
     * @return ActionState about success
     */
    public static ActionState burnDisc(RSVRPlayer invokePlayer, String callsign) {
        // TODO!
        return null;
    }

    /**
     * Reset a burned-in music disc back to stock
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionState resetDisc(RSVRPlayer invokePlayer) {
        // TODO!
        return null;
    }
}
