package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: a text message for the host of a station
 */
public record SendTextPayload(String callsign, String message) implements CustomPacketPayload {
    public static final int MAX_MESSAGE_LENGTH = 256;

    public static final StreamCodec<RegistryFriendlyByteBuf, SendTextPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(16), SendTextPayload::callsign,
            ByteBufCodecs.stringUtf8(MAX_MESSAGE_LENGTH), SendTextPayload::message,
            SendTextPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.SEND_TEXT;
    }
}
