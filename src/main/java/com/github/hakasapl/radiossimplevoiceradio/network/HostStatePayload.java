package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HostStatePayload(String callsign) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, HostStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.callsign()),
            buf -> new HostStatePayload(buf.readUtf(256)));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_STATE;
    }
}