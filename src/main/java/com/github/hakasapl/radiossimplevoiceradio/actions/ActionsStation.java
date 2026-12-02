package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.UUID;

import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;
import com.github.hakasapl.radiossimplevoiceradio.util.Validation;

public class ActionsStation {
    /**
     * Lists all stations in the persistent state
     * 
     * @return String of stations to output (one for each line)
     */
    public static ActionState stationList() {
        //
        // Get Required Objects
        //

        final var logErrPrefix = "Unable to list stations with host:";

        // Construct station list string
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return new ActionState(String.format("%s save state is null", logErrPrefix), 1)
                    .logMessage();
        }
        var stations = PersistentState.getSingleton().getStations();

        //
        // Action Logic
        //

        String outList = String.format("There are %o radio stations\n", stations.size());
        for (var s : stations) {
            outList += String.format("%s (%s)\n", s.getCallsign(), s.getOwner());
        }
        // remove the last newline
        outList = outList.substring(0, outList.length() - 1);

        return new ActionState(outList, 0);
    }

    /**
     * Adds a station to the persistent state
     * 
     * @param callsign   Callsign of station to add
     * @param owner      Username who requested this action
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState stationAdd(String callsign, String owner, UUID callerUUID) {
        //
        // Get Required Objects
        //

        final var logErrPrefix = String.format("Unable to create station %s with host %s:", callsign,
                callerUUID.toString());

        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return new ActionState(String.format("%s save state is null", logErrPrefix), 1)
                    .logMessage();
        }

        //
        // Action Logic
        //

        if (!Validation.validateCallsign(callsign)) {
            return new ActionState("Callsign must be 4 characters and all letters", 1);
        }

        final var newStation = new RadioStation(callsign, owner, callerUUID);
        if (saveState.addStation(newStation)) {
            return new ActionState(String.format("Added station %s", callsign), 0);
        } else {
            return new ActionState(String.format("Station %s already exists", callsign), 1);
        }
    }

    /**
     * Deletes a station from the persistent state
     * 
     * @param callsign   Callsign of station to delete
     * @param callerUUID UUID who requested this action
     * @return ActionState about success
     */
    public static ActionState stationDel(String callsign, UUID callerUUID) {
        //
        // Get Required Objects
        //

        final var logErrPrefix = String.format("Unable to delete station %s with host %s:", callsign,
                callerUUID.toString());

        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return new ActionState(String.format("%s save state is null", logErrPrefix), 1)
                    .logMessage();
        }

        //
        // Action Logic
        //

        // get radio station
        var station = saveState.getStation(callsign);
        if (station == null) {
            return new ActionState(String.format("Station %s does not exist", callsign), 1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, callerUUID)) {
            return new ActionState("You do not have permission to operate this station",
                    1);
        }

        if (saveState.removeStation(station)) {
            return new ActionState(String.format("Deleted station %s", callsign), 0);
        } else {
            return new ActionState(String.format("Unable to remove station %s", callsign), 1);
        }
    }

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
}
