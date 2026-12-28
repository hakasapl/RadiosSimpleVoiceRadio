package com.github.hakasapl.radiossimplevoiceradio.actions;

import static com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil.tr;

import java.util.ArrayList;

import javax.annotation.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class ActionsCall {
    private ActionsCall() {
    }

    /**
     * Call into the station the player is tuned into
     */
    public static ActionResult callIn(RSVRPlayer player) {
        final var station = StationUtil.getTunedInStation(player);
        return station == null ? ActionResult.fail("error.not_tuned_in") : callIn(player, station);
    }

    public static ActionResult callIn(RSVRPlayer player, String callsign) {
        final var station = PersistentState.findStation(callsign);
        return station == null ? ActionResult.fail("call.in_not_found") : callIn(player, station);
    }

    private static ActionResult callIn(RSVRPlayer player, RadioStation station) {
        if (RadioStation.getLive(player) != null) {
            return ActionResult.fail("call.in_elsewhere");
        }

        if (player.isInVoiceGroup()) {
            return ActionResult.fail("error.in_group");
        }

        final var pendingStation = StationUtil.getPendingStation(player);
        if (pendingStation != null) {
            return ActionResult.fail(
                    pendingStation == station ? "call.in_pending_here" : "call.in_pending_elsewhere");
        }

        if (!station.addPendingCaller(player)) {
            return ActionResult.fail("call.in_not_up");
        }

        ChatUtil.notifyHost(station, tr("call.incoming", player.getUsername())
                .append(" ").append(answerLinks(player)));

        return ActionResult.ok("call.in_success", station.getCallsign());
    }

    /**
     * End the player's own call, or cancel it while it is still pending
     */
    public static ActionResult callOut(RSVRPlayer player) {
        final var message = hangUp(player);
        return message == null ? ActionResult.fail("call.out_not_called") : ActionResult.ok(message);
    }

    /**
     * End another player's live call (pending calls are handled by callDeny)
     */
    public static ActionResult callOut(RSVRPlayer player, @Nullable RSVRPlayer caller) {
        if (caller == null) {
            return ActionResult.fail("error.no_voicechat_player");
        }

        if (caller.equals(player)) {
            return callOut(player);
        }

        final var station = RadioStation.getLive(caller);
        if (station == null) {
            if (StationUtil.getPendingStation(caller) != null) {
                // the second name is part of a command, so it gets escaped
                return ActionResult.fail("call.out_pending_other", caller.getUsername(),
                        StringArgumentType.escapeIfRequired(caller.getUsername()));
            }

            return ActionResult.fail("call.out_not_called_other");
        }

        if (!Permissions.canOperateOnStation(station, player, true)) {
            return ActionResult.fail("error.no_permission_on");
        }

        if (!station.removeCaller(caller)) {
            return ActionResult.fail("call.out_not_called_other");
        }

        final var message = callEndedMessage(caller, station);
        caller.sendMessage(message);
        if (!player.equals(station.getHost())) {
            ChatUtil.notifyHost(station, message);
        }

        return ActionResult.ok(message);
    }

    /**
     * Accept a pending call into the station the player is hosting
     */
    public static ActionResult callAccept(RSVRPlayer host, @Nullable RSVRPlayer caller) {
        final var station = RadioStation.getHosted(host);
        final var error = checkPendingCaller(station, caller);
        if (error != null) {
            return error;
        }

        if (RadioStation.getLive(caller) != null) {
            return ActionResult.fail("call.accept_hosting", caller.getUsername());
        }

        if (caller.isInVoiceGroup()) {
            return ActionResult.fail("call.accept_in_group", caller.getUsername());
        }

        if (!station.acceptPendingCaller(caller)) {
            return ActionResult.fail("call.accept_error", caller.getUsername());
        }

        // a player is only ever tuned into one station
        for (final var other : PersistentState.getStations()) {
            if (other != station) {
                other.removeListener(caller);
            }
        }

        final var message = tr("call.accept_success", caller.getUsername(), station.getCallsign())
                .withStyle(ChatFormatting.DARK_GREEN);
        caller.sendMessage(message);
        return ActionResult.ok(message);
    }

    /**
     * Deny a pending call into the station the player is hosting
     */
    public static ActionResult callDeny(RSVRPlayer host, @Nullable RSVRPlayer caller) {
        final var station = RadioStation.getHosted(host);
        final var error = checkPendingCaller(station, caller);
        if (error != null) {
            return error;
        }

        station.removePendingCaller(caller);

        final var message = tr("call.deny_success", caller.getUsername(), station.getCallsign())
                .withStyle(ChatFormatting.DARK_RED);
        caller.sendMessage(message);
        return ActionResult.ok(message);
    }

    public static ActionResult callPendingList(RSVRPlayer host) {
        final var station = RadioStation.getHosted(host);
        if (station == null) {
            return ActionResult.fail("error.not_hosting");
        }

        final var lines = new ArrayList<Component>();
        for (final var caller : station.getPendingCallers()) {
            lines.add(Component.literal(caller.getUsername() + " ").append(answerLinks(caller)));
        }
        return ChatUtil.list(tr("call.pending_header").withStyle(ChatFormatting.YELLOW), lines, "call.pending_empty");
    }

    public static ActionResult callList(RSVRPlayer host) {
        final var station = RadioStation.getHosted(host);
        if (station == null) {
            return ActionResult.fail("error.not_hosting");
        }

        final var lines = new ArrayList<Component>();
        for (final var caller : station.getCallers()) {
            lines.add(Component.literal(caller.getUsername() + " ")
                    .append(ChatUtil.commandLink(tr("link.end_call"), "/radio call end", caller.getUsername())));
        }
        return ChatUtil.list(tr("call.list_header").withStyle(ChatFormatting.YELLOW), lines, "call.list_empty");
    }

    /**
     * Ends a player's live or pending call and tells the host
     *
     * @return the message for the player, or null if they had no call
     */
    @Nullable
    static Component hangUp(RSVRPlayer player) {
        final var liveStation = RadioStation.getLive(player);
        if (liveStation != null && liveStation.removeCaller(player)) {
            final var message = callEndedMessage(player, liveStation);
            ChatUtil.notifyHost(liveStation, message);
            return message;
        }

        final var pendingStation = StationUtil.getPendingStation(player);
        if (pendingStation != null && pendingStation.removePendingCaller(player)) {
            ChatUtil.notifyHost(pendingStation,
                    tr("call.out_pending_host", player.getUsername(), pendingStation.getCallsign())
                            .withStyle(ChatFormatting.DARK_GRAY));
            return tr("call.out_pending_success", pendingStation.getCallsign()).withStyle(ChatFormatting.DARK_GRAY);
        }

        return null;
    }

    private static Component callEndedMessage(RSVRPlayer caller, RadioStation station) {
        return tr("call.out_success", caller.getUsername(), station.getCallsign())
                .withStyle(ChatFormatting.DARK_GRAY);
    }

    /**
     * @return what is wrong with answering this call, or null if nothing is
     */
    @Nullable
    private static ActionResult checkPendingCaller(@Nullable RadioStation station, @Nullable RSVRPlayer caller) {
        if (station == null) {
            return ActionResult.fail("error.not_hosting");
        }

        if (caller == null) {
            return ActionResult.fail("error.no_voicechat_player");
        }

        return station.isPendingCaller(caller) ? null
                : ActionResult.fail("call.accept_not_pending", caller.getUsername());
    }

    private static MutableComponent answerLinks(RSVRPlayer caller) {
        return Component.empty()
                .append(ChatUtil.commandLink(tr("link.accept"), "/radio call accept", caller.getUsername()))
                .append(" / ")
                .append(ChatUtil.commandLink(tr("link.deny"), "/radio call deny", caller.getUsername()));
    }
}
