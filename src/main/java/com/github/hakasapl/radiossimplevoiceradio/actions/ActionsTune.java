package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public class ActionsTune {
    /**
     * Tune into a radio station that is up
     * 
     * @param invokePlayer player who requested this action
     * @param callsign     Callsign of radio station to tune into
     * @return ActionState about success
     */
    public static ActionResult tuneIn(RSVRPlayer invokePlayer, String callsign) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        final var station = pState.getStation(callsign);
        if (station == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.station_missing", callsign),
                    1);
        }

        if (!station.isUp()) {
            // station is down
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.station_down", callsign),
                    1);
        }

        if (station.isStaticListener(invokePlayer)) {
            // already tuned into this station, nothing to do
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.tune.in_already", callsign), 1);
        }

        if (StationUtil.isHostingStation(invokePlayer, true)) {
            // hosting or called into another station
            return new ActionResult(Component.translatable("radios_simple_voice_radio.tune.in_hosting"), 1);
        }

        // tune out anything they are tuned into
        tuneOutAllStations(invokePlayer);
        station.addStaticListener(invokePlayer);

        return new ActionResult(Component.translatable("radios_simple_voice_radio.tune.in_success", callsign), 0);
    }

    /**
     * Tune out of the current listening station. Tuning out also hangs up a
     * live call on the station, the same as calling out does.
     *
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult tuneOut(RSVRPlayer invokePlayer) {
        // end a live call on the station first, tuning out hangs up as well
        boolean callEnded = false;
        final var callerStation = StationUtil.getLiveStationByHosts(invokePlayer, true);
        if (callerStation != null && callerStation.delCaller(invokePlayer)) {
            callEnded = true;

            // refresh the host's call log (the caller is gone)
            RadioNetworking.syncCallLog(callerStation.getHost());

            // only notify the host directly if they are a different player
            // and have the host log panel hidden, which does not show it
            final var msgCmp = Component
                    .translatable("radios_simple_voice_radio.call.out_success", invokePlayer.getUsername(),
                            callerStation.getCallsign())
                    .withStyle(ChatFormatting.DARK_GRAY);
            if (!callerStation.getHost().equals(invokePlayer)
                    && !RadioNetworking.hostSuppressesChat(callerStation.getHost())) {
                ChatUtil.sendMessage(callerStation.getHost(), msgCmp);
            }
        } else {
            // no live call - a pending one may still be ringing, and it must not
            // stay live for a player who is tuning out (the host could otherwise
            // still accept it into them)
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

                callEnded = true;
            }
        }

        // tune out anything they are tuned into
        if (tuneOutAllStations(invokePlayer) || callEnded) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.tune.out_success"), 0);
        }

        return new ActionResult(Component.translatable("radios_simple_voice_radio.tune.out_nothing"), 1);
    }

    /**
     * Helper that tunes out a voicechat client from all stations
     * 
     * @param invokePlayer player to tune out of all stations
     * @return true if client was tuned out of anything
     */
    private static boolean tuneOutAllStations(RSVRPlayer invokePlayer) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return false;
        }

        boolean result = false;
        for (final var s : pState.getStations()) {
            result |= s.delStaticListener(invokePlayer);
        }

        return result;
    }
}
