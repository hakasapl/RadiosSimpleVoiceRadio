package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.ArrayList;
import java.util.Arrays;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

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
        final var msgStringCmp = Component.literal(String.format("[ Incoming Call ] %s", invokePlayer.getUsername()));
        final var callAcceptCMD = String.format("/radio call accept %s", invokePlayer.getUsername());
        final var acceptCmp = ChatUtil.clickableLink("Accept", callAcceptCMD);
        final var callDenyCMD = String.format("/radio call deny %s", invokePlayer.getUsername());
        final var denyCmp = ChatUtil.clickableLink("Deny", callDenyCMD);
        final var msgCmp = msgStringCmp.append(" ").append(acceptCmp).append(" / ").append(denyCmp);
        ChatUtil.sendMessage(station.getHost(), msgCmp);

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
        if (callerStation == null || !callerStation.delCaller(invokePlayer)) {
            return new ActionResult("You are not currently called into a station", 1);
        }

        // send message
        final var msgCmp = Component
                .literal(String.format("%s called out of station %s", invokePlayer.getUsername(),
                        callerStation.getCallsign()))
                .withStyle(ChatFormatting.DARK_GRAY);

        // only notify the host directly if they are a different player
        if (!callerStation.getHost().equals(invokePlayer)) {
            ChatUtil.sendMessage(callerStation.getHost(), msgCmp);
        }

        return new ActionResult(msgCmp, 0);
    }

    /**
     * Call out of the current station called into, or end a pending callIn
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult callOut(RSVRPlayer invokePlayer, RSVRPlayer callEndPlayer) {
        final var callerStation = StationUtil.getLiveStationByHosts(callEndPlayer, true);
        if (callerStation == null || !callerStation.delCaller(callEndPlayer)) {
            return new ActionResult("This player is not currently called into a station", 1);
        }

        // check perms
        if (!Permissions.canOperateOnStation(callerStation, invokePlayer)) {
            return new ActionResult("You do not have permission to operate on this station", 1);
        }

        // send message
        final var msgCmp = Component
                .literal(String.format("%s called out of station %s", invokePlayer.getUsername(),
                        callerStation.getCallsign()))
                .withStyle(ChatFormatting.DARK_GRAY);
        final var msgPlayerList = new ArrayList<>(Arrays.asList(callerStation.getHost(), callEndPlayer));

        // exclude them from the direct send to avoid a duplicate
        msgPlayerList.remove(invokePlayer);
        ChatUtil.sendMessageToList(msgPlayerList, msgCmp);

        return new ActionResult(msgCmp, 0);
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

        // Send message
        final var msgCmp = Component.literal(
                String.format("%s called into station %s", callerPlayer.getUsername(), liveStation.getCallsign()))
                .withStyle(ChatFormatting.DARK_GREEN);
        ChatUtil.sendMessage(callerPlayer, msgCmp);

        return new ActionResult(msgCmp, 0);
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

        // Send message
        final var msgCmp = Component.literal(
                String.format("%s call rejected by station %s", callerPlayer.getUsername(), liveStation.getCallsign()))
                .withStyle(ChatFormatting.DARK_RED);
        ChatUtil.sendMessage(callerPlayer, msgCmp);

        return new ActionResult(msgCmp, 0);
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

        MutableComponent headerCmp = Component
                .literal("Pending Callers:")
                .withStyle(ChatFormatting.YELLOW);

        MutableComponent outList = Component.literal("");
        boolean atLeastOne = false;
        for (var s : liveStation.getPendingCallers()) {
            atLeastOne = true;
            outList.append(Component.literal("\n"));

            final var usernameCmp = Component.literal(s.getUsername());
            final var callAcceptCMD = String.format("/radio call accept %s", s.getUsername());
            final var acceptCmp = ChatUtil.clickableLink("Accept", callAcceptCMD);
            final var callDenyCMD = String.format("/radio call deny %s", s.getUsername());
            final var denyCmp = ChatUtil.clickableLink("Deny", callDenyCMD);

            outList.append(usernameCmp).append(Component.literal(" ")).append(acceptCmp).append(" / ").append(denyCmp);
        }

        if (atLeastOne) {
            outList = headerCmp.append(outList);
            return new ActionResult(outList, 0);
        }

        return new ActionResult("There are no pending callers", 1);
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

        MutableComponent headerCmp = Component
                .literal("Live Callers:")
                .withStyle(ChatFormatting.YELLOW);

        MutableComponent outList = Component.literal("");
        boolean atLeastOne = false;
        for (var s : liveStation.getCallers()) {
            atLeastOne = true;
            outList.append(Component.literal("\n"));

            final var usernameCmp = Component.literal(s.getUsername());
            final var callEndCMD = String.format("/radio call end %s", s.getUsername());
            final var callEndCmp = ChatUtil.clickableLink("End Call", callEndCMD);

            outList.append(usernameCmp).append(Component.literal(" ")).append(callEndCmp);
        }

        if (atLeastOne) {
            outList = headerCmp.append(outList);
            return new ActionResult(outList, 0);
        }

        return new ActionResult("There are no live callers", 1);
    }
}
