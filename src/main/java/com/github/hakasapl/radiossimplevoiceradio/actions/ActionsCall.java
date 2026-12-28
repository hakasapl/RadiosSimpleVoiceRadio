package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.ArrayList;
import java.util.Arrays;

import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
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
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.not_tuned_in"), 1);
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
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        final var station = pState.getStation(callsign);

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
            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.in_not_found"), 1);
        }

        if (StationUtil.isHostingStation(invokePlayer, true)) {
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.call.in_elsewhere"), 1);
        }

        if (StationUtil.isCallPendingAnywhere(invokePlayer, station)) {
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.call.in_pending_elsewhere"), 1);
        }

        if (station.isPendingCaller(invokePlayer)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.in_pending_here"), 1);
        }

        // initiate pending call to station
        if (!station.addPendingCaller(invokePlayer)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.in_not_up"), 1);
        }

        // tell the caller a call is now pending so their UI can offer to cancel it
        RadioNetworking.syncPendingCall(invokePlayer, station.getCallsign());

        // refresh the host's call log so the pending caller shows up in it
        RadioNetworking.syncCallLog(station.getHost());

        // send message to host (the host log panel already shows it while the
        // panel is up, so only chat it when the panel is hidden)
        if (!RadioNetworking.hostSuppressesChat(station.getHost())) {
            final var msgStringCmp = Component.translatable("radios_simple_voice_radio.call.incoming",
                    invokePlayer.getUsername());
            final var callAcceptCMD = "/radio call accept " + ChatUtil.escapeCommandArg(invokePlayer.getUsername());
            final var acceptCmp = ChatUtil.clickableLink(
                    Component.translatable("radios_simple_voice_radio.link.accept"), callAcceptCMD);
            final var callDenyCMD = "/radio call deny " + ChatUtil.escapeCommandArg(invokePlayer.getUsername());
            final var denyCmp = ChatUtil.clickableLink(
                    Component.translatable("radios_simple_voice_radio.link.deny"), callDenyCMD);
            final var msgCmp = msgStringCmp.append(" ").append(acceptCmp).append(" / ").append(denyCmp);
            ChatUtil.sendMessage(station.getHost(), msgCmp);
        }

        return new ActionResult(Component.translatable("radios_simple_voice_radio.call.in_success",
                station.getCallsign()), 0);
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
            // not a live caller - they may have a pending call they want to cancel instead
            final var pendingStation = StationUtil.getPendingStationByCaller(invokePlayer);
            if (pendingStation != null && pendingStation.delPendingCaller(invokePlayer)) {
                // the pending call is gone, tell the caller so their UI can update
                RadioNetworking.syncPendingCall(invokePlayer, null);

                // refresh the host's call log (the pending caller is gone)
                RadioNetworking.syncCallLog(pendingStation.getHost());

                final var pendingMsgCmp = Component
                        .translatable("radios_simple_voice_radio.call.out_pending_success",
                                pendingStation.getCallsign())
                        .withStyle(ChatFormatting.DARK_GRAY);

                // only notify the host directly if they are a different player
                // and have the host log panel hidden, which does not show it
                if (!pendingStation.getHost().equals(invokePlayer)
                        && !RadioNetworking.hostSuppressesChat(pendingStation.getHost())) {
                    ChatUtil.sendMessage(pendingStation.getHost(), pendingMsgCmp);
                }

                return new ActionResult(pendingMsgCmp, 0);
            }

            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.out_not_called"), 1);
        }

        // refresh the host's call log (the caller is gone)
        RadioNetworking.syncCallLog(callerStation.getHost());

        final var msgCmp = Component
                .translatable("radios_simple_voice_radio.call.out_success", invokePlayer.getUsername(),
                        callerStation.getCallsign())
                .withStyle(ChatFormatting.DARK_GRAY);

        // only notify the host directly if they are a different player and
        // have the host log panel hidden, which does not show it
        if (!callerStation.getHost().equals(invokePlayer)
                && !RadioNetworking.hostSuppressesChat(callerStation.getHost())) {
            ChatUtil.sendMessage(callerStation.getHost(), msgCmp);
        }

        return new ActionResult(msgCmp, 0);
    }

    /**
     * End a live caller's call into a station (pending callers are handled by
     * callDeny)
     * 
     * @param invokePlayer  player who requested this action
     * @param callEndPlayer player to end the call of
     * @return ActionState about success
     */
    public static ActionResult callOut(RSVRPlayer invokePlayer, RSVRPlayer callEndPlayer) {
        if (callEndPlayer == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_voicechat_player"), 1);
        }

        if (callEndPlayer.equals(invokePlayer)) {
            // calling out yourself
            return callOut(invokePlayer);
        }

        final var callerStation = StationUtil.getLiveStationByHosts(callEndPlayer, true);
        if (callerStation == null) {
            if (StationUtil.getPendingStationByCaller(callEndPlayer) != null) {
                // second %s is an embedded command arg, so it gets escaped;
                // the first stays the raw name for readability
                return new ActionResult(Component.translatable(
                        "radios_simple_voice_radio.call.out_pending_other", callEndPlayer.getUsername(),
                        ChatUtil.escapeCommandArg(callEndPlayer.getUsername())), 1);
            }

            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.out_not_called_other"), 1);
        }

        // check perms
        if (!Permissions.canOperateOnStation(callerStation, invokePlayer, true)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_permission_on"), 1);
        }

        if (!callerStation.delCaller(callEndPlayer)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.out_not_called_other"), 1);
        }

        // refresh the host's call log (the caller is gone)
        RadioNetworking.syncCallLog(callerStation.getHost());

        // send message
        final var msgCmp = Component
                .translatable("radios_simple_voice_radio.call.out_success", callEndPlayer.getUsername(),
                        callerStation.getCallsign())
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
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.not_hosting"), 1);
        }

        if (callerPlayer == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_voicechat_player"), 1);
        }

        // check if user is an actual pending caller
        if (!liveStation.isPendingCaller(callerPlayer)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.accept_not_pending",
                    callerPlayer.getUsername()), 1);
        }

        // the caller must not be hosting or on a call with another station
        if (StationUtil.isHostingStation(callerPlayer, true)) {
            return new ActionResult(Component.translatable(
                    "radios_simple_voice_radio.call.accept_hosting", callerPlayer.getUsername()), 1);
        }

        // tune the caller out of any other station they are tuned into,
        // same as tuning in does
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        for (final var s : pState.getStations()) {
            if (s != liveStation) {
                s.delStaticListener(callerPlayer);
            }
        }

        // accept caller
        if (!liveStation.acceptPendingCaller(callerPlayer)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.accept_error",
                    callerPlayer.getUsername()), 1);
        }

        // the pending call is now a live call (the host-state sync covers the
        // live part, clear the pending flag explicitly)
        RadioNetworking.syncPendingCall(callerPlayer, null);

        // refresh the host's call log (pending moved to live)
        RadioNetworking.syncCallLog(liveStation.getHost());

        // Send message
        final var msgCmp = Component
                .translatable("radios_simple_voice_radio.call.accept_success", callerPlayer.getUsername(),
                        liveStation.getCallsign())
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
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.not_hosting"), 1);
        }

        if (callerPlayer == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_voicechat_player"), 1);
        }

        // check if user is an actual pending caller
        if (!liveStation.isPendingCaller(callerPlayer)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.accept_not_pending",
                    callerPlayer.getUsername()), 1);
        }

        // accept caller
        if (!liveStation.delPendingCaller(callerPlayer)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.call.deny_error",
                    callerPlayer.getUsername()), 1);
        }

        // the denied caller no longer has a pending call
        RadioNetworking.syncPendingCall(callerPlayer, null);

        // refresh the host's call log (the pending caller is gone)
        RadioNetworking.syncCallLog(liveStation.getHost());

        // Send message
        final var msgCmp = Component
                .translatable("radios_simple_voice_radio.call.deny_success", callerPlayer.getUsername(),
                        liveStation.getCallsign())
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
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.not_hosting"), 1);
        }

        MutableComponent headerCmp = Component
                .translatable("radios_simple_voice_radio.call.pending_header")
                .withStyle(ChatFormatting.YELLOW);

        MutableComponent outList = Component.literal("");
        boolean atLeastOne = false;
        for (var s : liveStation.getPendingCallers()) {
            atLeastOne = true;
            outList.append(Component.literal("\n"));

            final var usernameCmp = Component.literal(s.getUsername());
            final var callAcceptCMD = "/radio call accept " + ChatUtil.escapeCommandArg(s.getUsername());
            final var acceptCmp = ChatUtil.clickableLink(
                    Component.translatable("radios_simple_voice_radio.link.accept"), callAcceptCMD);
            final var callDenyCMD = "/radio call deny " + ChatUtil.escapeCommandArg(s.getUsername());
            final var denyCmp = ChatUtil.clickableLink(
                    Component.translatable("radios_simple_voice_radio.link.deny"), callDenyCMD);

            outList.append(usernameCmp).append(Component.literal(" ")).append(acceptCmp).append(" / ").append(denyCmp);
        }

        if (atLeastOne) {
            outList = headerCmp.append(outList);
            return new ActionResult(outList, 0);
        }

        return new ActionResult(Component.translatable("radios_simple_voice_radio.call.pending_empty"), 0);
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
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.not_hosting"), 1);
        }

        MutableComponent headerCmp = Component
                .translatable("radios_simple_voice_radio.call.list_header")
                .withStyle(ChatFormatting.YELLOW);

        MutableComponent outList = Component.literal("");
        boolean atLeastOne = false;
        for (var s : liveStation.getCallers()) {
            atLeastOne = true;
            outList.append(Component.literal("\n"));

            final var usernameCmp = Component.literal(s.getUsername());
            final var callEndCMD = "/radio call end " + ChatUtil.escapeCommandArg(s.getUsername());
            final var callEndCmp = ChatUtil.clickableLink(
                    Component.translatable("radios_simple_voice_radio.link.end_call"), callEndCMD);

            outList.append(usernameCmp).append(Component.literal(" ")).append(callEndCmp);
        }

        if (atLeastOne) {
            outList = headerCmp.append(outList);
            return new ActionResult(outList, 0);
        }

        return new ActionResult(Component.translatable("radios_simple_voice_radio.call.list_empty"), 0);
    }
}
