package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: the usernames of the pending and live callers of the
 * station the player is hosting
 */
public record HostCallLogPayload(List<String> pending, List<String> live) implements CustomPacketPayload {

    public static final HostCallLogPayload EMPTY = new HostCallLogPayload(List.of(), List.of());

    public static final StreamCodec<RegistryFriendlyByteBuf, HostCallLogPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(16).apply(ByteBufCodecs.list()), HostCallLogPayload::pending,
            ByteBufCodecs.stringUtf8(16).apply(ByteBufCodecs.list()), HostCallLogPayload::live,
            HostCallLogPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_CALL_LOG;
    }
}
