package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;

public class Actions {
    /**
     * Bring up a radio station (static audio channel - global broadcast)
     * 
     * @param callsign   Callsign of radio station to bring up
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState stationUp(String callsign, UUID callerUUID) {
        //
        // Get Required Objects
        //

        final var logErrPrefix = String.format("Unable to bring station %s up with host %s:", callsign,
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

        //
        // Action Logic
        //

        if (station == null) {
            return new ActionState(String.format("Station %s does not exist", callsign), 1);
        }

        if (station.isUp()) {
            return new ActionState("Station is already up",
                    1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, callerUUID)) {
            return new ActionState("You do not have permission to operate this station",
                    1);
        }

        // Create static audio channel
        // TODO do we need to ensure this is unique?
        final var channelUUID = UUID.randomUUID();
        final var channel = serverAPI.createStaticAudioChannel(channelUUID);
        channel.setBypassGroupIsolation(true);
        station.addAudioChannel(channel);

        station.setUp(true);

        return new ActionState(String.format("Station %s is up", callsign), 0);
    }

    /**
     * Bring down a radio station (static audio channel - global broadcast)
     * 
     * @param callsign   Callsign of radio station to bring down
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState stationDown(String callsign, UUID callerUUID) {
        //
        // Get Required Objects
        //

        final var logErrPrefix = String.format("Unable to bring station %s down with host %s:", callsign,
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

        //
        // Action Logic
        //

        if (station == null) {
            return new ActionState(String.format("Station %s does not exist", callsign), 1);
        }

        if (!station.isUp()) {
            // station is already down
            return new ActionState("Station is already down",
                    1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, callerUUID)) {
            return new ActionState("You do not have permission to operate this station",
                    1);
        }

        // loop through channels
        for (var c : station.getAudioChannels()) {
            if (c instanceof StaticAudioChannel) {
                // if static channel, remove all
                ((StaticAudioChannel) c).clearTargets();
            }
            c.flush();
            station.delAudioChannel(c);
        }

        station.setUp(false);

        return new ActionState(String.format("Station %s is down", callsign), 0);
    }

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
