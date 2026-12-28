package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: whether the host log panel is shown. While it is, the
 * server does not also send the host the chat messages it displays.
 */
public record HostGuiPrefPayload(boolean visible) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, HostGuiPrefPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, HostGuiPrefPayload::visible,
            HostGuiPrefPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_GUI_PREF;
    }
}
