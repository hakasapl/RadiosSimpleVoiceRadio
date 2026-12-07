package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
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
        var stations = PersistentState.getSingleton().getStations();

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
     * @param invokePlayer Player who invoked this action
     * @param callsign     Callsign of station to add
     * @return ActionState about success
     */
    public static ActionState stationAdd(RSVRPlayer invokePlayer, String callsign) {
        if (!Validation.validateCallsign(callsign)) {
            return new ActionState("Callsign must be 4 characters and all letters", 1);
        }

        final var newStation = new RadioStation(callsign, invokePlayer.getUsername(), invokePlayer.getUUID());

        final var saveState = PersistentState.getSingleton();
        if (saveState.addStation(newStation)) {
            return new ActionState(String.format("Added station %s", callsign), 0);
        } else {
            return new ActionState(String.format("Station %s already exists", callsign), 1);
        }
    }

    /**
     * Deletes a station from the persistent state
     * 
     * @param invokePlayer Player who invoked this action
     * @param callsign     Callsign of station to delete
     * @return ActionState about success
     */
    public static ActionState stationDel(RSVRPlayer invokePlayer, String callsign) {
        // get radio station
        final var saveState = PersistentState.getSingleton();
        var station = saveState.getStation(callsign);
        if (station == null) {
            return new ActionState(String.format("Station %s does not exist", callsign), 1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, invokePlayer)) {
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
     * @param invokePlayer Player who invoked this action
     * @param callsign     Callsign of station to bring up
     * @return ActionState about success
     */
    public static ActionState stationUp(RSVRPlayer invokePlayer, String callsign) {
        final var station = PersistentState.getSingleton().getStation(callsign);
        if (station == null) {
            return new ActionState(String.format("Station %s does not exist", callsign), 1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, invokePlayer)) {
            return new ActionState("You do not have permission to operate this station", 1);
        }

        if (station.isUp()) {
            return new ActionState("Station is already up", 1);
        }

        // Create static audio channel
        station.bringUp(invokePlayer);

        return new ActionState(String.format("Station %s is up", callsign), 0);
    }

    /**
     * Bring down a radio station (static audio channel - global broadcast)
     * 
     * @param invokePlayer Player who invoked this action
     * @param callsign     Callsign of radio station to bring down
     * @return ActionState about success
     */
    public static ActionState stationDown(RSVRPlayer invokePlayer, String callsign) {
        final var station = PersistentState.getSingleton().getStation(callsign);
        if (station == null) {
            return new ActionState(String.format("Station %s does not exist", callsign), 1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, invokePlayer)) {
            return new ActionState("You do not have permission to operate this station",
                    1);
        }

        if (!station.isUp()) {
            // station is already down
            return new ActionState("Station is already down",
                    1);
        }

        station.bringDown();

        return new ActionState(String.format("Station %s is down", callsign), 0);
    }
}
