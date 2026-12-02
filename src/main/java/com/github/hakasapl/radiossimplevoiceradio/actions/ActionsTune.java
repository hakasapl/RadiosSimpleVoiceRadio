package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;

import de.maxhenkel.voicechat.api.VoicechatConnection;

public class ActionsTune {
    /**
     * Tune into a radio station that is up
     * 
     * @param callsign   Callsign of radio station to tune into
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState tuneIn(String callsign, UUID callerUUID) {
        //
        // Get Required Objects
        //

        final var logErrPrefix = String.format("Unable to tune into station %s with user %s:", callsign,
                callerUUID.toString());

        // get SVC server API
        final var serverAPI = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        if (serverAPI == null) {
            return new ActionState(String.format("%s SVC server API is null", logErrPrefix), 1)
                    .logMessage();
        }

        // get radiostation
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return new ActionState(String.format("%s save state is null", logErrPrefix), 1)
                    .logMessage();
        }
        final var station = PersistentState.getSingleton().getStation(callsign);

        // get listener connection
        final var listenConn = serverAPI.getConnectionOf(callerUUID);

        //
        // Action Logic
        //

        if (station == null) {
            return new ActionState(String.format("Station %s does not exist", callsign), 1);
        }

        if (isHostingStation(callerUUID)) {
            // station is down
            return new ActionState("You cannot tune into a station while hosting one", 1);
        }

        if (!station.isUp()) {
            // station is down
            return new ActionState(String.format("Station %s is down", callsign), 1);
        }

        // tune out anything they are tuned into
        tuneOutAllStations(listenConn);
        station.addStaticListener(listenConn);

        return new ActionState(String.format("Tuned into station %s", callsign), 0);
    }

    /**
     * Tune out of the current listening station
     * 
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState tuneOut(UUID callerUUID) {
        //
        // Get Required Objects
        //

        final var logErrPrefix = String.format("Unable to tune out of current station with user %s:",
                callerUUID.toString());

        // get SVC server API
        final var serverAPI = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        if (serverAPI == null) {
            return new ActionState(String.format("%s SVC server API is null", logErrPrefix), 1)
                    .logMessage();
        }

        // get listener connection
        final var listenConn = serverAPI.getConnectionOf(callerUUID);

        //
        // Action Logic
        //

        // tune out anything they are tuned into
        if (tuneOutAllStations(listenConn)) {
            return new ActionState("Tuned out successfully", 0);
        } else {
            return new ActionState("You are not tuned into anything", 1);
        }
    }

    /**
     * Helper that tunes out a voicechat client from all stations
     * 
     * @param listener Client to tune out
     * @return true if client was tuned out of anything
     */
    private static boolean tuneOutAllStations(VoicechatConnection listener) {
        // get radiostation
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return false;
        }

        boolean result = false;
        for (final var s : saveState.getStations()) {
            result |= s.delStaticListener(listener);
        }

        return result;
    }

    /**
     * Helper that checks if a certain UUID is hosting any station
     * 
     * @param owner UUID of owner
     * @return true if owner is hosting any radio station, false otherwise
     */
    private static boolean isHostingStation(UUID owner) {
        // get radiostation
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return false;
        }

        for (final var s : saveState.getStations()) {
            if (s.getOwnerUUID() == owner) {
                return true;
            }
        }

        return false;
    }
}
