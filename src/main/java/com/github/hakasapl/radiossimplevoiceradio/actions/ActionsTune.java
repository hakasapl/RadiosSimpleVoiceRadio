package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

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
     * Tune out of the current listening station
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult tuneOut(RSVRPlayer invokePlayer) {
        // tune out anything they are tuned into
        if (tuneOutAllStations(invokePlayer)) {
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
