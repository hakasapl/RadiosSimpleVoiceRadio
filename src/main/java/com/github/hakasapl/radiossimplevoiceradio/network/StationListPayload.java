package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record StationListPayload(List<StationInfo> stations) implements CustomPacketPayload {
    public record StationInfo(String callsign, boolean isUp, boolean canOperate) {
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, StationListPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.stations().size());
                for (final var station : payload.stations()) {
                    buf.writeUtf(station.callsign());
                    buf.writeBoolean(station.isUp());
                    buf.writeBoolean(station.canOperate());
                }
            },
            buf -> {
                final int size = buf.readVarInt();
                final List<StationInfo> stations = new ArrayList<>();
                for (int i = 0; i < size; i++) {
                    stations.add(new StationInfo(buf.readUtf(16), buf.readBoolean(), buf.readBoolean()));
                }
                return new StationListPayload(stations);
            });

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.STATION_LIST;
    }
}
