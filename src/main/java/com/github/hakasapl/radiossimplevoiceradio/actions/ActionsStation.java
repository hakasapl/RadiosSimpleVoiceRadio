package com.github.hakasapl.radiossimplevoiceradio.actions;

import static com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil.tr;

import java.util.ArrayList;
import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;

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

        if (hasReachedLimit(player.getUUID())) {
            return ActionResult.fail("station.add_limit_reached",
                    RadiosSimpleVoiceRadioConfig.get().getMaxStationsPerUser());
        }

        return PersistentState.addStation(new RadioStation(callsign, player.getUsername(), player.getUUID()))
                ? ActionResult.ok("station.add_success", callsign)
                : ActionResult.fail("station.add_exists", callsign);
    }

    public static ActionResult stationDel(RSVRPlayer player, String callsign) {
        final var station = PersistentState.findStation(callsign);
        if (station == null) {
            return ActionResult.fail("error.station_missing", callsign);
        }

        if (!station.isOwner(player.getUUID())) {
            return ActionResult.fail("error.no_permission");
        }

        if (station.isUp()) {
            return ActionResult.fail("station.del_station_is_up", station.getCallsign());
        }

        PersistentState.removeStation(station);
        return ActionResult.ok("station.delete_success", station.getCallsign());
    }

    /**
     * Bring up a station with its owner as the host
     */
    public static ActionResult stationUp(RSVRPlayer player, String callsign) {
        final var station = PersistentState.findStation(callsign);
        if (station == null) {
            return ActionResult.fail("error.station_missing", callsign);
        }

        if (!station.isOwner(player.getUUID())) {
            return ActionResult.fail("error.no_permission");
        }

        if (player.getLiveStation() != null) {
            return ActionResult.fail("error.on_air");
        }

        if (player.isVoiceChatDisabled()) {
            return ActionResult.fail("error.voicechat_disabled");
        }

        if (player.isInVoiceGroup()) {
            return ActionResult.fail("error.in_group");
        }

        // it would go stale once they host
        if (player.getPendingStation() != null) {
            return ActionResult.fail("station.up_call_pending");
        }

        if (!station.bringUp(player)) {
            return ActionResult.fail("station.up_generic_fail", station.getCallsign());
        }

        return ActionResult.ok("station.on_air", station.getCallsign());
    }

    public static ActionResult stationDown(RSVRPlayer player, String callsign) {
        final var station = PersistentState.findStation(callsign);
        if (station == null) {
            return ActionResult.fail("error.station_missing", callsign);
        }

        if (!station.isOwner(player.getUUID())) {
            return ActionResult.fail("error.no_permission");
        }

        if (!station.isUp()) {
            return ActionResult.fail("station.off_air", station.getCallsign());
        }

        station.bringDown();
        return ActionResult.ok("station.off_air", station.getCallsign());
    }

    /**
     * Whether a player owns as many stations as the server allows
     */
    public static boolean hasReachedLimit(UUID player) {
        final var limit = RadiosSimpleVoiceRadioConfig.get().getMaxStationsPerUser();
        return limit > RadiosSimpleVoiceRadioConfig.UNLIMITED_STATIONS
                && PersistentState.getStations().stream().filter(station -> station.isOwner(player)).count() >= limit;
    }
}
