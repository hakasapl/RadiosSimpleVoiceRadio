package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.UUID;

import net.minecraft.network.chat.Component;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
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

        final var logErrPrefix = String.format("Unable to text into station %s with user %s:", callsign,
                callerUUID.toString());

        // get radiostation
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return new ActionState(String.format("%s save state is null", logErrPrefix), 1)
                    .logMessage();
        }
        final var station = PersistentState.getSingleton().getStation(callsign);

        //
        // Action Logic
        //

        return textIn(callerUUID, message, station);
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

        final var callsign = station.getCallsign();

        final var logErrPrefix = String.format("Unable to text into station %s with user %s:", callsign,
                callerUUID.toString());

        // get owner of station
        final var ownerPlayer = station.getHost();
        if (ownerPlayer == null) {
            return new ActionState(String.format("%s ownerPlayer is null", logErrPrefix), 1)
                    .logMessage();
        }

        //
        // Action Logic
        //

        // Send to host
        final var msgString = String.format("[TextIn to %s] %s", callsign, message);
        ownerPlayer.sendSystemMessage(Component.literal(msgString));

        return new ActionState(String.format("Send message to station %s", callsign), 0);
    }
}
