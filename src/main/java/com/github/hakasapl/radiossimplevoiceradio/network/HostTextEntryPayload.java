package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: one text message a caller sent into a station the player
 * is hosting (a rolling entry for the host's text log).
 */
public record HostTextEntryPayload(String from, String message) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, HostTextEntryPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.from(), 16);
                buf.writeUtf(payload.message(), 256);
            },
            buf -> new HostTextEntryPayload(buf.readUtf(16), buf.readUtf(256)));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_TEXT_ENTRY;
    }
}
