package com.github.hakasapl.radiossimplevoiceradio.network;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class RadioNetworking {

    public static final CustomPacketPayload.Type<TunedStatePayload> TUNED_STATE = new CustomPacketPayload.Type<>(
            RadiosSimpleVoiceRadio.id("tuned_state"));

    public static void register() {
        // server -> client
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
}