package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RadioActionPayload(int action, String callsign) implements CustomPacketPayload {

    // Action identifiers
    public static final int TUNE_IN = 0;
    public static final int TUNE_OUT = 1;
    public static final int CALL_IN = 2;
    public static final int CALL_OUT = 3;

    public static final StreamCodec<RegistryFriendlyByteBuf, RadioActionPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.action());
                buf.writeUtf(payload.callsign());
            },
            buf -> new RadioActionPayload(buf.readVarInt(), buf.readUtf(16)));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.ACTION;
    }
}
