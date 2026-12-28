package com.github.hakasapl.radiossimplevoiceradio.actions;

import static com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil.tr;

import java.util.ArrayList;

import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class ActionsStation {
    private ActionsStation() {
    }

    /**
     * List all stations, or only the ones that are up
     */
    public static ActionResult stationList(boolean onlyUp) {
        final var lines = new ArrayList<Component>();
        for (final var station : PersistentState.getStations()) {
            if (onlyUp && !station.isUp()) {
                continue;
            }

            // only a station that is up can be tuned into
            final var callsign = Component.literal(station.getCallsign());
            lines.add(Component.empty()
                    .append(station.isUp()
                            ? ChatUtil.commandLink(callsign, "/radio tune start", station.getCallsign())
                            : callsign)
                    .append(" ")
                    .append(Component.literal("( " + station.getOwner() + " )").withStyle(ChatFormatting.WHITE)));
        }

        return ChatUtil.list(
                tr(onlyUp ? "station.list_header_up" : "station.list_header").withStyle(ChatFormatting.GREEN),
                lines,
                onlyUp ? "station.list_empty_up" : "station.list_empty");
    }

    /**
     * Add a new station owned by the player
     */
    public static ActionResult stationAdd(RSVRPlayer player, String callsign) {
        if (!callsign.matches("[A-Za-z]{4}")) {
            return ActionResult.fail("station.add_invalid_callsign");
        }

        final var state = PersistentState.getSingleton();
        if (state == null) {
            return ActionResult.fail("error.no_persistent_state");
        }

        final var limit = RadiosSimpleVoiceRadioConfig.get().getMaxStationsPerUser();
        if (limit > RadiosSimpleVoiceRadioConfig.UNLIMITED_STATIONS
                && StationUtil.countOwnedStations(player) >= limit) {
            return ActionResult.fail("station.add_limit_reached", limit);
        }

        return state.addStation(new RadioStation(callsign, player.getUsername(), player.getUUID()))
                ? ActionResult.ok("station.add_success", callsign)
                : ActionResult.fail("station.add_exists", callsign);
    }

    public static ActionResult stationDel(RSVRPlayer player, String callsign) {
        final var state = PersistentState.getSingleton();
        final var station = PersistentState.findStation(callsign);
        if (state == null || station == null) {
            return ActionResult.fail("error.station_missing", callsign);
        }

        if (!Permissions.canOperateOnStation(station, player, false)) {
            return ActionResult.fail("error.no_permission");
        }

        if (station.isUp()) {
            return ActionResult.fail("station.del_station_is_up");
        }

        state.removeStation(station);
        return ActionResult.ok("station.delete_success", callsign);
    }

    /**
     * Bring up a station with the player as its host
     */
    public static ActionResult stationUp(RSVRPlayer player, String callsign) {
        final var station = PersistentState.findStation(callsign);
        if (station == null) {
            return ActionResult.fail("error.station_missing", callsign);
        }

        if (!Permissions.canOperateOnStation(station, player, false)) {
            return ActionResult.fail("error.no_permission");
        }

        if (RadioStation.getLive(player) != null) {
            return ActionResult.fail("error.hosting_or_calledin");
        }

        if (player.isInVoiceGroup()) {
            return ActionResult.fail("error.in_group");
        }

        // it would go stale once they host
        if (StationUtil.getPendingStation(player) != null) {
            return ActionResult.fail("station.up_call_pending");
        }

        if (station.isUp()) {
            return ActionResult.fail("station.up_already");
        }

        if (!station.bringUp(player)) {
            return ActionResult.fail("station.up_generic_fail", callsign);
        }

        // a host does not listen to another station
        final var tunedInStation = StationUtil.getTunedInStation(player);
        if (tunedInStation != null) {
            tunedInStation.removeListener(player);
        }

        return ActionResult.ok("station.up_success", callsign);
    }

    public static ActionResult stationDown(RSVRPlayer player, String callsign) {
        final var station = PersistentState.findStation(callsign);
        if (station == null) {
            return ActionResult.fail("error.station_missing", callsign);
        }

        if (!Permissions.canOperateOnStation(station, player, true)) {
            return ActionResult.fail("error.no_permission");
        }

        if (!station.isUp()) {
            return ActionResult.fail("station.down_already");
        }

        station.bringDown();
        return ActionResult.ok("station.down_success", callsign);
    }
}
