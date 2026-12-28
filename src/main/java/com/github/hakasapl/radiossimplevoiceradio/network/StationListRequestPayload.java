package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The client asks for the current station list, when it opens the radio
 * station screen; the server answers with a StationListPayload
 */
public record StationListRequestPayload() implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, StationListRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
            },
            buf -> new StationListRequestPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.STATION_LIST_REQUEST;
    }
}
