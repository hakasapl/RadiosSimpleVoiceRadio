package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The client tells the server whether the host log panel is currently shown,
 * so the server knows whether to suppress the host chat messages the panel
 * already displays
 */
public record HostGuiPrefPayload(boolean visible) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, HostGuiPrefPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBoolean(payload.visible()),
            buf -> new HostGuiPrefPayload(buf.readBoolean()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_GUI_PREF;
    }
}
