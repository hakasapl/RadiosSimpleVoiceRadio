package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record TunedStatePayload(String callsign) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, TunedStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.callsign()),
            buf -> new TunedStatePayload(buf.readUtf(256)));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.TUNED_STATE;
    }
}