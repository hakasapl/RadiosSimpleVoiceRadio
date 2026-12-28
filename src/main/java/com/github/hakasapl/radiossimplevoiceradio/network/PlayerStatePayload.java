package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: what the player is currently doing. The callsigns are empty
 * when they do not apply.
 *
 * @param tuned   the station the player is tuned into
 * @param live    the station the player is on the air with, as host or caller
 * @param isHost  whether they are the host of the live station
 * @param pending the station the player is calling, until the host accepts
 */
public record PlayerStatePayload(String tuned, String live, boolean isHost, String pending)
        implements CustomPacketPayload {

    public static final PlayerStatePayload EMPTY = new PlayerStatePayload("", "", false, "");

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(16), PlayerStatePayload::tuned,
            ByteBufCodecs.stringUtf8(16), PlayerStatePayload::live,
            ByteBufCodecs.BOOL, PlayerStatePayload::isHost,
            ByteBufCodecs.stringUtf8(16), PlayerStatePayload::pending,
            PlayerStatePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.PLAYER_STATE;
    }
}
