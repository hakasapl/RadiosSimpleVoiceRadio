package com.github.hakasapl.radiossimplevoiceradio.actions;

import net.minecraft.network.chat.Component;

import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

public class ActionsText {
    /**
     * Text into the currently connected radio station
     * 
     * @param invokePlayer Player who invoked this action
     * @param message      message to send to host
     * @return ActionState about success
     */
    public static ActionResult textIn(RSVRPlayer invokePlayer, String message) {
        final var listeningStation = StationUtil.getTunedInStation(invokePlayer);
        if (listeningStation == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.not_tuned_in"), 1);
        }

        return textIn(invokePlayer, message, listeningStation);
    }

    /**
     * Text into the currently connected radio station
     * 
     * @param invokePlayer Player who invoked this action
     * @param message      message to send to host
     * @param callsign     callsign of radio station to send message to
     * @return ActionState about success
     */
    public static ActionResult textIn(RSVRPlayer invokePlayer, String message, String callsign) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        final var station = pState.getStation(callsign);
        return textIn(invokePlayer, message, station);
    }

    /**
     * Text into the currently connected radio station
     * 
     * @param invokePlayer Player who invoked this action
     * @param message      message to send to host
     * @param station      radio station to send message to
     * @return ActionState about success
     */
    private static ActionResult textIn(RSVRPlayer invokePlayer, String message, RadioStation station) {
        if (station == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.text.in_not_found"), 1);
        }

        if (!station.isUp()) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.station_down",
                    station.getCallsign()), 1);
        }

        // the host sees the message in their text log panel while it is up;
        // chat it when the panel is hidden so nothing is lost
        final var hostPlayer = station.getHost();
        RadioNetworking.sendTextEntry(hostPlayer, invokePlayer.getUsername(), message);
        if (!RadioNetworking.hostSuppressesChat(hostPlayer)) {
            final var msgCmp = Component.translatable("radios_simple_voice_radio.text.incoming",
                    invokePlayer.getUsername(), message);
            hostPlayer.getPlayer().sendSystemMessage(msgCmp);
        }

        return new ActionResult(Component.translatable("radios_simple_voice_radio.text.in_success",
                station.getCallsign()), 0);
    }
}
