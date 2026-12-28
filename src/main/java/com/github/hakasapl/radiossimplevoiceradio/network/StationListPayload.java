package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: all stations. canOperate is whether the receiving player
 * may bring the station up.
 */
public record StationListPayload(List<StationInfo> stations) implements CustomPacketPayload {

    public record StationInfo(String callsign, boolean isUp, boolean canOperate) {
        private static final StreamCodec<RegistryFriendlyByteBuf, StationInfo> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(16), StationInfo::callsign,
                ByteBufCodecs.BOOL, StationInfo::isUp,
                ByteBufCodecs.BOOL, StationInfo::canOperate,
                StationInfo::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, StationListPayload> STREAM_CODEC = StreamCodec.composite(
            StationInfo.STREAM_CODEC.apply(ByteBufCodecs.list()), StationListPayload::stations,
            StationListPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.STATION_LIST;
    }
}
