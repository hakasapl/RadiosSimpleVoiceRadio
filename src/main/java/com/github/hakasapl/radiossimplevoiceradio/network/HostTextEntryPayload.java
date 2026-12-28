package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: a text message sent into the station the player is hosting
 */
public record HostTextEntryPayload(String from, String message) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, HostTextEntryPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(16), HostTextEntryPayload::from,
            ByteBufCodecs.stringUtf8(256), HostTextEntryPayload::message,
            HostTextEntryPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_TEXT_ENTRY;
    }
}
