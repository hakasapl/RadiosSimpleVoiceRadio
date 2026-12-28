package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client host state. The callsign is set while the player is in the
 * host state: either actually hosting a station, or being a caller on a live
 * call of one. isStationHost is true only in the first case, which is what the
 * host log panel (call log + text log) is shown for.
 */
public record HostStatePayload(String callsign, boolean isStationHost) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, HostStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.callsign());
                buf.writeBoolean(payload.isStationHost());
            },
            buf -> new HostStatePayload(buf.readUtf(256), buf.readBoolean()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_STATE;
    }
}
