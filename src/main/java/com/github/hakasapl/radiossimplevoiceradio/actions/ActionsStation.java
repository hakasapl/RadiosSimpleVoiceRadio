package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;
import com.github.hakasapl.radiossimplevoiceradio.util.Validation;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class ActionsStation {
    /**
     * Lists all stations in the persistent state
     * 
     * @return String of stations to output (one for each line)
     */
    public static ActionResult stationList(boolean onlyUp) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        var stations = pState.getStations();

        MutableComponent headerCmp = Component
                .translatable(onlyUp ? "radios_simple_voice_radio.station.list_header_up"
                        : "radios_simple_voice_radio.station.list_header")
                .withStyle(ChatFormatting.GREEN);

        MutableComponent outList = Component.literal("");
        boolean atLeastOne = false;
        for (var s : stations) {
            if (onlyUp && !s.isUp()) {
                continue;
            }

            atLeastOne = true;
            outList.append(Component.literal("\n"));

            MutableComponent stationCmp = Component.literal(s.getCallsign());
            if (s.isUp()) {
                // only add join link if station is up
                final var stationUpCmd = "/radio tune start " + ChatUtil.escapeCommandArg(s.getCallsign());
                stationCmp = ChatUtil.clickableLink(s.getCallsign(), stationUpCmd);
            }
            final var stationOwnerCmp = Component.literal("( " + s.getOwner() + " )").withStyle(ChatFormatting.WHITE);

            outList.append(stationCmp).append(Component.literal(" ")).append(stationOwnerCmp);
        }

        if (atLeastOne) {
            outList = headerCmp.append(outList);
            return new ActionResult(outList, 0);
        }

        return new ActionResult(onlyUp ? Component.translatable("radios_simple_voice_radio.station.list_empty_up")
                : Component.translatable("radios_simple_voice_radio.station.list_empty"), 0);
    }

    /**
     * Adds a station to the persistent state
     * 
     * @param invokePlayer Player who invoked this action
     * @param callsign     Callsign of station to add
     * @return ActionState about success
     */
    public static ActionResult stationAdd(RSVRPlayer invokePlayer, String callsign) {
        if (!Validation.validateCallsign(callsign)) {
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.station.add_invalid_callsign"), 1);
        }

        final var newStation = new RadioStation(callsign, invokePlayer.getUsername(), invokePlayer.getUUID());

        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        // enforce the server's per-user station limit (0 = unlimited)
        final var maxStationsPerUser = RadiosSimpleVoiceRadioConfig.get().getMaxStationsPerUser();
        if (maxStationsPerUser > 0
                && StationUtil.countOwnedStations(invokePlayer) >= maxStationsPerUser) {
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.station.add_limit_reached",
                            maxStationsPerUser),
                    1);
        }

        if (pState.addStation(newStation)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.station.add_success", callsign),
                    0);
        }

        return new ActionResult(Component.translatable("radios_simple_voice_radio.station.add_exists", callsign), 1);
    }

    /**
     * Deletes a station from the persistent state
     * 
     * @param invokePlayer Player who invoked this action
     * @param callsign     Callsign of station to delete
     * @return ActionState about success
     */
    public static ActionResult stationDel(RSVRPlayer invokePlayer, String callsign) {
        // get radio station
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        var station = pState.getStation(callsign);
        if (station == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.station_missing", callsign),
                    1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, invokePlayer, false)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_permission"), 1);
        }

        if (station.isUp()) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.station.del_station_is_up"), 1);
        }

        if (pState.removeStation(station)) {
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.station.delete_success", callsign),
                    0);
        }

        return new ActionResult(Component.translatable("radios_simple_voice_radio.station.delete_failed", callsign), 1);
    }

    /**
     * Bring up a radio station (static audio channel - global broadcast)
     * 
     * @param invokePlayer Player who invoked this action
     * @param callsign     Callsign of station to bring up
     * @return ActionState about success
     */
    public static ActionResult stationUp(RSVRPlayer invokePlayer, String callsign, boolean broadcast) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        final var station = pState.getStation(callsign);
        if (station == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.station_missing", callsign),
                    1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, invokePlayer, false)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_permission"), 1);
        }

        // check if hosting anything else
        if (StationUtil.isHostingStation(invokePlayer, true)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.hosting_or_calledin"), 1);
        }

        // check if a call is pending anywhere (it would go stale once they host)
        if (StationUtil.isCallPendingAnywhere(invokePlayer)) {
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.call.in_elsewhere"), 1);
        }

        if (station.isUp()) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.station.up_already"), 1);
        }

        // the host is not a static listener, so tune them out of anything
        // they are currently tuned into
        final var tunedInStation = StationUtil.getTunedInStation(invokePlayer);
        if (tunedInStation != null) {
            tunedInStation.delStaticListener(invokePlayer);
        }

        // bring up station
        if (!station.bringUp(invokePlayer)) {
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.station.up_generic_fail", callsign), 1);
        }

        if (broadcast) {
            // broadcast message
            final var stationUpMsg = Component
                    .translatable("radios_simple_voice_radio.station.up_broadcast", station.getCallsign())
                    .withStyle(ChatFormatting.GREEN);
            final var stationTuneCmd = "/radio tune start " + ChatUtil.escapeCommandArg(station.getCallsign());
            final var stationTuneinMsg = ChatUtil.clickableLink(
                    Component.translatable("radios_simple_voice_radio.link.tune_in"), stationTuneCmd);
            final var broadcastCmp = stationUpMsg.append(Component.literal(" ")).append(stationTuneinMsg);
            RadiosSimpleVoiceRadio.SERVER.getPlayerList().broadcastSystemMessage(broadcastCmp, false);
        }

        return new ActionResult(Component.translatable("radios_simple_voice_radio.station.up_success", callsign), 0);
    }

    /**
     * Bring down a radio station (static audio channel - global broadcast)
     * 
     * @param invokePlayer Player who invoked this action
     * @param callsign     Callsign of station to bring down
     * @return ActionState about success
     */
    public static ActionResult stationDown(RSVRPlayer invokePlayer, String callsign) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        final var station = pState.getStation(callsign);
        if (station == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.station_missing", callsign),
                    1);
        }

        // validate permissions
        if (!Permissions.canOperateOnStation(station, invokePlayer, true)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_permission"), 1);
        }

        if (!station.isUp()) {
            // station is already down
            return new ActionResult(Component.translatable("radios_simple_voice_radio.station.down_already"), 1);
        }

        station.bringDown();

        return new ActionResult(Component.translatable("radios_simple_voice_radio.station.down_success", callsign), 0);
    }
}
