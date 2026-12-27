package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client sync of the player's pending call state: the callsign of the
 * station the player is calling into (awaiting the host's accept), or "" when
 * no call is pending.
 */
public record PendingCallPayload(String callsign) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, PendingCallPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.callsign()),
            buf -> new PendingCallPayload(buf.readUtf(256)));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.PENDING_CALL;
    }
}
