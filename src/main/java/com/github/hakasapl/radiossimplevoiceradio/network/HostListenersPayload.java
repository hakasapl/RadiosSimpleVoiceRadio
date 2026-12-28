package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: the usernames of everyone tuned into the station the player
 * is hosting
 */
public record HostListenersPayload(List<String> usernames) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, HostListenersPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(16).apply(ByteBufCodecs.list()), HostListenersPayload::usernames,
            HostListenersPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_LISTENERS;
    }
}
