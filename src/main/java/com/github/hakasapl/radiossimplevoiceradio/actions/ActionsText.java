package com.github.hakasapl.radiossimplevoiceradio.actions;

import net.minecraft.network.chat.Component;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

public class ActionsText {
    /**
     * Text into the currently connected radio station
     * 
     * @param invokePlayer Player who invoked this action
     * @param message      message to send to host
     * @return ActionState about success
     */
    public static ActionState textIn(RSVRPlayer invokePlayer, String message) {
        final var listeningStation = StationUtil.getTunedInStation(invokePlayer);
        if (listeningStation == null) {
            return new ActionState("You are not tuned into a station", 1).logMessage();
        }

        return textIn(invokePlayer, message, listeningStation);
    }

    /**
     * Text into the currently connected radio station
     * 
     * @param invokePlayer Player who invoked this action
     * @param message      message to send to host
     * @param callsign     callsign of radio station to send message to
     * @return ActionState about success
     */
    public static ActionState textIn(RSVRPlayer invokePlayer, String message, String callsign) {
        final var station = PersistentState.getSingleton().getStation(callsign);
        return textIn(invokePlayer, message, station);
    }

    /**
     * Text into the currently connected radio station
     * 
     * @param invokePlayer Player who invoked this action
     * @param message      message to send to host
     * @param station      radio station to send message to
     * @return ActionState about success
     */
    private static ActionState textIn(RSVRPlayer invokePlayer, String message, RadioStation station) {
        if (station == null) {
            return new ActionState("This station was not found", 1);
        }

        if (!station.isUp()) {
            return new ActionState(String.format("Station %s is down", station.getCallsign()), 1);
        }

        // Send to host
        final var host = station.getHost().getPlayer();
        final var msgString = String.format("[Text from \"%s\"] %s", invokePlayer.getUsername(), message);
        host.sendSystemMessage(Component.literal(msgString));

        return new ActionState(String.format("Sent message to station %s", station.getCallsign()), 0);
    }
}
