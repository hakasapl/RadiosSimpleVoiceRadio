package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.ArrayList;
import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.state.HostLogPanelState;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class RadioNetworking {

    public static final CustomPacketPayload.Type<HostStatePayload> HOST_STATE = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("host_state"));
    public static final CustomPacketPayload.Type<TunedStatePayload> TUNED_STATE = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("tuned_state"));
    public static final CustomPacketPayload.Type<StationListPayload> STATION_LIST = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("station_list"));
    public static final CustomPacketPayload.Type<PendingCallPayload> PENDING_CALL = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("pending_call"));
    public static final CustomPacketPayload.Type<HostCallLogPayload> HOST_CALL_LOG = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("host_call_log"));
    public static final CustomPacketPayload.Type<HostTextEntryPayload> HOST_TEXT_ENTRY = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("host_text_entry"));
    public static final CustomPacketPayload.Type<RadioActionPayload> ACTION = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("action"));
    public static final CustomPacketPayload.Type<HostGuiPrefPayload> HOST_GUI_PREF = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("host_gui_pref"));
    public static final CustomPacketPayload.Type<StationListRequestPayload> STATION_LIST_REQUEST = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("station_list_request"));

    public static void register() {
        // server -> client
        PayloadTypeRegistry.clientboundPlay().register(HOST_STATE, HostStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TUNED_STATE, TunedStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(STATION_LIST, StationListPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PENDING_CALL, PendingCallPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HOST_CALL_LOG, HostCallLogPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HOST_TEXT_ENTRY, HostTextEntryPayload.STREAM_CODEC);
        // client -> server
        PayloadTypeRegistry.serverboundPlay().register(ACTION, RadioActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(HOST_GUI_PREF, HostGuiPrefPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(STATION_LIST_REQUEST, StationListRequestPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ACTION, RadioActionHandler::handle);
        ServerPlayNetworking.registerGlobalReceiver(HOST_GUI_PREF, (payload, context) -> {
            final var player = context.player();
            if (player != null) {
                HostLogPanelState.setVisible(player.getUUID(), payload.visible());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(STATION_LIST_REQUEST, (payload, context) -> {
            final var player = context.player();
            if (player != null) {
                resyncStationList(player);
            }
        });
    }

    public static void syncTunedState(RSVRPlayer player, String callsign) {
        if (player == null || player.getPlayer() == null) {
            return;
        }

        final String cs = callsign == null ? "" : callsign;
        ServerPlayNetworking.send(player.getPlayer(), new TunedStatePayload(cs));
    }

    public static void resyncTunedState(ServerPlayer player) {
        final var state = PersistentState.getSingleton();
        if (state == null) {
            return;
        }

        for (final var station : state.getStations()) {
            for (final var listener : station.getStaticListeners()) {
                if (listener.getUUID().equals(player.getUUID())) {
                    syncTunedState(listener, station.getCallsign());
                    return;
                }
            }
        }

        // not tuned into anything
        ServerPlayNetworking.send(player, new TunedStatePayload(""));
    }

    public static void syncHostState(RSVRPlayer player, String callsign, boolean isStationHost) {
        if (player == null || player.getPlayer() == null) {
            return;
        }

        final String cs = callsign == null ? "" : callsign;
        if (cs.isEmpty()) {
            // the host state is gone, so the panel cannot be shown any more:
            // a stale "visible" from a previous hosting session must not
            // suppress chat for the next one before the panel opens again
            HostLogPanelState.remove(player.getUUID());
        }
        ServerPlayNetworking.send(player.getPlayer(), new HostStatePayload(cs, isStationHost));
    }

    public static void resyncHostState(ServerPlayer player) {
        final var state = PersistentState.getSingleton();
        if (state == null) {
            return;
        }

        for (final var station : state.getStations()) {
            // compare by UUID
            final var host = station.getHost();
            if (station.isUp() && host != null && host.getUUID() != null
                    && host.getUUID().equals(player.getUUID())) {
                syncHostState(host, station.getCallsign(), true);
                return;
            }
        }

        // not hosting anything
        ServerPlayNetworking.send(player, new HostStatePayload("", false));
    }

    public static void syncPendingCall(RSVRPlayer player, String callsign) {
        if (player == null || player.getPlayer() == null) {
            return;
        }

        final String cs = callsign == null ? "" : callsign;
        ServerPlayNetworking.send(player.getPlayer(), new PendingCallPayload(cs));
    }

    public static void resyncPendingCall(ServerPlayer player) {
        if (player == null) {
            return;
        }

        final var state = PersistentState.getSingleton();
        if (state != null) {
            for (final var station : state.getStations()) {
                for (final var pending : station.getPendingCallers()) {
                    if (pending.getUUID() != null && pending.getUUID().equals(player.getUUID())) {
                        syncPendingCall(pending, station.getCallsign());
                        return;
                    }
                }
            }
        }

        // no pending call
        ServerPlayNetworking.send(player, new PendingCallPayload(""));
    }

    //
    // HOST LOGS (call log + text log panel)
    //

    /**
     * Whether the host's client currently shows the host log panel, in which
     * case the host chat messages the panel already shows are suppressed
     */
    public static boolean hostSuppressesChat(RSVRPlayer host) {
        return host != null && host.getUUID() != null && HostLogPanelState.isVisible(host.getUUID());
    }

    /**
     * Sends the full call log (pending + live callers) of the station the
     * player is hosting to their client
     */
    public static void syncCallLog(RSVRPlayer host) {
        if (host == null || host.getPlayer() == null) {
            return;
        }

        ServerPlayNetworking.send(host.getPlayer(), buildCallLog(host));
    }

    private static HostCallLogPayload buildCallLog(RSVRPlayer host) {
        final var station = StationUtil.getLiveStationByHosts(host, false);
        if (station == null || !station.isUp() || !host.equals(station.getHost())) {
            // not hosting anything: an empty log
            return new HostCallLogPayload(List.of(), List.of());
        }

        final var pending = new ArrayList<String>();
        for (final var caller : station.getPendingCallers()) {
            pending.add(caller.getUsername());
        }

        final var live = new ArrayList<String>();
        for (final var caller : station.getCallers()) {
            live.add(caller.getUsername());
        }

        return new HostCallLogPayload(pending, live);
    }

    /**
     * Sends the host's call log to the player (empty when not hosting)
     */
    public static void resyncCallLog(ServerPlayer player) {
        if (player == null) {
            return;
        }

        final var rsvrPlayer = PlayerList.getPlayerByServerPlayer(player);
        final HostCallLogPayload payload = rsvrPlayer == null
                ? new HostCallLogPayload(List.of(), List.of())
                : buildCallLog(rsvrPlayer);
        ServerPlayNetworking.send(player, payload);
    }

    /**
     * Sends one text-log entry (a caller's text message) to the station host
     */
    public static void sendTextEntry(RSVRPlayer host, String from, String message) {
        if (host == null || host.getPlayer() == null) {
            return;
        }

        ServerPlayNetworking.send(host.getPlayer(),
                new HostTextEntryPayload(from == null ? "" : from, message == null ? "" : message));
    }

    //
    // STATION LIST
    //

    public static StationListPayload buildStationList(RSVRPlayer forPlayer) {
        final var stations = new ArrayList<StationListPayload.StationInfo>();
        final var state = PersistentState.getSingleton();
        if (state != null) {
            for (final var station : state.getStations()) {
                // whether this player may bring the station up (owner or op),
                // the same check stationUp applies
                final boolean canOperate = forPlayer != null
                        && Permissions.canOperateOnStation(station, forPlayer, false);
                stations.add(new StationListPayload.StationInfo(station.getCallsign(), station.isUp(),
                        canOperate));
            }
        }
        return new StationListPayload(stations);
    }

    public static void broadcastStationList() {
        final var server = RadiosSimpleVoiceRadio.SERVER;
        if (server == null) {
            return;
        }

        for (final var player : server.getPlayerList().getPlayers()) {
            // the operate flag is per player, so build one list per receiver
            final var rsvrPlayer = PlayerList.getPlayerByServerPlayer(player);
            ServerPlayNetworking.send(player, buildStationList(rsvrPlayer));
        }
    }

    public static void resyncStationList(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerPlayNetworking.send(player,
                buildStationList(PlayerList.getPlayerByServerPlayer(player)));
    }

    //
    // ACTION RESULTS
    //

    public static void sendActionResult(ServerPlayer player, ActionResult result) {
        if (player == null || result == null) {
            return;
        }

        final var message = result.getMessage();
        if (message == null || message.getString().isEmpty()) {
            return;
        }

        // child component styles (like the dark gray "called out" text) take precedence
        final var color = result.getResult() == 0 ? ChatFormatting.GREEN : ChatFormatting.RED;
        player.sendSystemMessage(message.copy().withStyle(color), true);
    }
}