package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: which radio screen is shown, sent whenever that changes.
 * The server keeps the station list up to date while it is open, and does not
 * also send the host the chat messages that the host log displays.
 */
public record OpenScreenPayload(RadioScreenType screen) implements CustomPacketPayload {

    // sent by position, so only add new ones at the end
    public enum RadioScreenType {
        NONE,
        STATION_LIST,
        HOST_LOG
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenScreenPayload> STREAM_CODEC = StreamCodec.composite(
            RadioNetworking.enumCodec(RadioScreenType.values()), OpenScreenPayload::screen,
            OpenScreenPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.OPEN_SCREEN;
    }
}
