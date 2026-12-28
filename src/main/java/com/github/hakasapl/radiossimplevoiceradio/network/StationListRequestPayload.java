package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: asks for the current station list, when the player opens
 * the station screen
 */
public record StationListRequestPayload() implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, StationListRequestPayload> STREAM_CODEC = StreamCodec
            .unit(new StationListRequestPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.STATION_LIST_REQUEST;
    }
}
