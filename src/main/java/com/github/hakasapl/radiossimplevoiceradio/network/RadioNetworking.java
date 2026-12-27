package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.ArrayList;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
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
    public static final CustomPacketPayload.Type<RadioActionPayload> ACTION = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("action"));

    public static void register() {
        // server -> client
        PayloadTypeRegistry.clientboundPlay().register(HOST_STATE, HostStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TUNED_STATE, TunedStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(STATION_LIST, StationListPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PENDING_CALL, PendingCallPayload.STREAM_CODEC);
        // client -> server
        PayloadTypeRegistry.serverboundPlay().register(ACTION, RadioActionPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ACTION, RadioActionHandler::handle);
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

    public static void syncHostState(RSVRPlayer player, String callsign) {
        if (player == null || player.getPlayer() == null) {
            return;
        }

        final String cs = callsign == null ? "" : callsign;
        ServerPlayNetworking.send(player.getPlayer(), new HostStatePayload(cs));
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
                syncHostState(host, station.getCallsign());
                return;
            }
        }

        // not hosting anything
        ServerPlayNetworking.send(player, new HostStatePayload(""));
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
    // STATION LIST
    //

    public static StationListPayload buildStationList() {
        final var stations = new ArrayList<StationListPayload.StationInfo>();
        final var state = PersistentState.getSingleton();
        if (state != null) {
            for (final var station : state.getStations()) {
                stations.add(new StationListPayload.StationInfo(station.getCallsign(), station.isUp()));
            }
        }
        return new StationListPayload(stations);
    }

    public static void broadcastStationList() {
        final var server = RadiosSimpleVoiceRadio.SERVER;
        if (server == null) {
            return;
        }

        final var payload = buildStationList();
        for (final var player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void resyncStationList(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerPlayNetworking.send(player, buildStationList());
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