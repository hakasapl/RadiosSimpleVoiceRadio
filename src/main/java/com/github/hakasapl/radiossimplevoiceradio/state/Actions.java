package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;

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
        final var saveState = SavedRadioData.getSingleton();
        if (saveState == null) {
            return new ActionState(String.format("%s save state is null", logErrPrefix), 1)
                    .logMessage();
        }
        final var station = SavedRadioData.getSingleton().getStation(callsign);
        if (station == null) {
            return new ActionState(String.format("%s station is null", logErrPrefix), 1)
                    .logMessage();
        }

        //
        // Action Logic
        //

        // validate permissions
        if (!Permissions.canOperateOnStation(station, callerUUID)) {
            return new ActionState(String.format("%s you do not have permission to operate this station", logErrPrefix),
                    1)
                    .logMessage();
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
        final var saveState = SavedRadioData.getSingleton();
        if (saveState == null) {
            return new ActionState(String.format("%s save state is null", logErrPrefix), 1)
                    .logMessage();
        }
        final var station = SavedRadioData.getSingleton().getStation(callsign);
        if (station == null) {
            return new ActionState(String.format("%s station is null", logErrPrefix), 1)
                    .logMessage();
        }

        //
        // Action Logic
        //

        // validate permissions
        if (!Permissions.canOperateOnStation(station, callerUUID)) {
            return new ActionState(String.format("%s you do not have permission to operate this station", logErrPrefix),
                    1)
                    .logMessage();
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
        final var saveState = SavedRadioData.getSingleton();
        if (saveState == null) {
            return new ActionState(String.format("%s save state is null", logErrPrefix), 1)
                    .logMessage();
        }
        final var station = SavedRadioData.getSingleton().getStation(callsign);
        if (station == null) {
            return new ActionState(String.format("%s station is null", logErrPrefix), 1)
                    .logMessage();
        }

        // get listener connection
        final var listenConn = serverAPI.getConnectionOf(callerUUID);

        //
        // Action Logic
        //

        if (!station.isUp()) {
            // station is down
            return new ActionState(String.format("Station %s is down", logErrPrefix), 1)
                    .logMessage();
        }

        if (!StaticListeners.tuneInListener(listenConn, station)) {
            return new ActionState(String.format("%s unknown error", logErrPrefix), 1)
                    .logMessage();
        }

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

        if (!StaticListeners.tuneOutListener(listenConn)) {
            return new ActionState(String.format("%s unknown error", logErrPrefix), 1)
                    .logMessage();
        }

        return new ActionState("Tuned out successfully", 0);
    }
}
