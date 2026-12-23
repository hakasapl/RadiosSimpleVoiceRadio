package com.github.hakasapl.radiossimplevoiceradio.network;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class RadioNetworking {

    public static final CustomPacketPayload.Type<HostStatePayload> HOST_STATE = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("host_state"));
    public static final CustomPacketPayload.Type<TunedStatePayload> TUNED_STATE = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("tuned_state"));

    public static void register() {
        // server -> client
        PayloadTypeRegistry.clientboundPlay().register(HOST_STATE, HostStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TUNED_STATE, TunedStatePayload.STREAM_CODEC);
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
}