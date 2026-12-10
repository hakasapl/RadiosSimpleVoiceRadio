package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

import net.minecraft.network.chat.Component;

public class ActionsCall {
    /**
     * Call into currently connected radio station
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult callIn(RSVRPlayer invokePlayer) {
        final var listeningStation = StationUtil.getTunedInStation(invokePlayer);
        if (listeningStation == null) {
            return new ActionResult("You are not tuned into a station", 1);
        }

        return callIn(invokePlayer, listeningStation);
    }

    /**
     * Call into currently connected radio station
     * 
     * @param invokePlayer player who requested this action
     * @param callsign     Station to call into
     * @return ActionState about success
     */
    public static ActionResult callIn(RSVRPlayer invokePlayer, String callsign) {
        // get radiostation
        final var station = PersistentState.getSingleton().getStation(callsign);

        // down the line we go
        return callIn(invokePlayer, station);
    }

    /**
     * Call into currently connected radio station
     * 
     * @param invokePlayer player who requested this action
     * @param station      Station to call into
     * @return ActionState about success
     */
    public static ActionResult callIn(RSVRPlayer invokePlayer, RadioStation station) {
        // check if station exists
        if (station == null) {
            return new ActionResult("This station does not exist", 1);
        }

        if (StationUtil.isCallPendingAnywhere(invokePlayer, station)) {
            return new ActionResult("You already have a call pending with a different station", 1);
        }

        if (station.isPendingCaller(invokePlayer)) {
            return new ActionResult("You already have a call pending with this station", 1);
        }

        // initiate pending call to station
        if (!station.addPendingCaller(invokePlayer)) {
            return new ActionResult("This station is not up", 1);
        }

        // send message to host
        final var msgString = String.format("Incoming CallIn request from %s", invokePlayer.getUsername());
        station.getHost().getPlayer().sendSystemMessage(Component.literal(msgString));

        return new ActionResult(String.format("Calling station %s...", station.getCallsign()), 0);
    }

    /**
     * Call out of the current station called into, or end a pending callIn
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult callOut(RSVRPlayer invokePlayer) {
        final var callerStation = StationUtil.getLiveStationByHosts(invokePlayer, true);
        if (callerStation == null) {
            return new ActionResult("You are not currently called into a station", 1);
        }

        if (!callerStation.delCaller(invokePlayer)) {
            return new ActionResult(
                    String.format("Unknown error calling out of station %s", callerStation.getCallsign()),
                    1);
        }

        // send message to host
        final var msgString = String.format("%s has called out", invokePlayer.getUsername());
        callerStation.getHost().getPlayer().sendSystemMessage(Component.literal(msgString));

        return new ActionResult(String.format("You have called out station %s", callerStation.getCallsign()), 0);
    }

    /**
     * Accept a callin into a running station you are hosting (the host calls this
     * action)
     * 
     * @param invokePlayer player who requested this action
     * @param playerStr    Player to accept call from
     * @return ActionState about success
     */
    public static ActionResult callAccept(RSVRPlayer invokePlayer, RSVRPlayer callerPlayer) {
        // get current station
        final var liveStation = StationUtil.getLiveStationByHosts(invokePlayer, false);
        if (liveStation == null) {
            return new ActionResult("You are not currently hosting any station", 1);
        }

        if (callerPlayer == null) {
            return new ActionResult("This player has no valid voicechat connection", 1);
        }

        // check if user is an actual pending caller
        if (!liveStation.isPendingCaller(callerPlayer)) {
            return new ActionResult(String.format("Player %s is not a pending caller", callerPlayer.getUsername()), 1);
        }

        // accept caller
        if (!liveStation.acceptPendingCaller(callerPlayer)) {
            return new ActionResult(String.format("Unknown error accepting call from %s", callerPlayer.getUsername()),
                    1);
        }

        // Send message to caller
        final var msgString = String.format("You are now called into station %s", liveStation.getCallsign());
        callerPlayer.getPlayer().sendSystemMessage(Component.literal(msgString));

        return new ActionResult(String.format("User %s is on the line", callerPlayer.getUsername()), 0);
    }

    /**
     * Deny a callin into a running station you are hosting (the host calls this
     * action)
     * 
     * @param invokePlayer player who requested this action
     * @param playerStr    Player to deny call from
     * @return ActionState about success
     */
    public static ActionResult callDeny(RSVRPlayer invokePlayer, RSVRPlayer callerPlayer) {
        // get current station
        final var liveStation = StationUtil.getLiveStationByHosts(invokePlayer, false);
        if (liveStation == null) {
            return new ActionResult("You are not currently hosting any station", 1);
        }

        if (callerPlayer == null) {
            return new ActionResult("This player has no valid voicechat connection", 1);
        }

        // check if user is an actual pending caller
        if (!liveStation.isPendingCaller(callerPlayer)) {
            return new ActionResult(String.format("Player %s is not a pending caller", callerPlayer.getUsername()), 1);
        }

        // accept caller
        if (!liveStation.delPendingCaller(callerPlayer)) {
            return new ActionResult(String.format("Unknown error accepting call from %s", callerPlayer.getUsername()),
                    1);
        }

        // Send message to caller
        final var msgString = String.format("Your call to station %s has been denied", liveStation.getCallsign());
        callerPlayer.getPlayer().sendSystemMessage(Component.literal(msgString));

        return new ActionResult(String.format("CallIn from user %s has been denied", callerPlayer.getUsername()), 0);
    }

    /**
     * Get list of calls pending
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult callPendingList(RSVRPlayer invokePlayer) {
        // get current station
        final var liveStation = StationUtil.getLiveStationByHosts(invokePlayer, false);
        if (liveStation == null) {
            return new ActionResult("You are not currently hosting any station", 1);
        }

        String outMsg = "Pending Callers:\n";
        for (var c : liveStation.getPendingCallers()) {
            outMsg += String.format("%s\n", c.getUsername());
        }
        outMsg = outMsg.substring(0, outMsg.length() - 1);

        return new ActionResult(outMsg, 0);
    }

    /**
     * Get list of pending calls pending
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult callList(RSVRPlayer invokePlayer) {
        // get current station
        final var liveStation = StationUtil.getLiveStationByHosts(invokePlayer, false);
        if (liveStation == null) {
            return new ActionResult("You are not currently hosting any station", 1);
        }

        String outMsg = "Active Callers:\n";
        for (var c : liveStation.getCallers()) {
            outMsg += String.format("%s\n", c.getUsername());
        }
        outMsg = outMsg.substring(0, outMsg.length() - 1);

        return new ActionResult(outMsg, 0);
    }
}
