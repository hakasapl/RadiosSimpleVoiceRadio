package com.github.hakasapl.radiossimplevoiceradio.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: a button of the radio GUI was pressed
 *
 * @param target the callsign or username the action is for, empty if it needs
 *               none
 */
public record RadioActionPayload(Action action, String target) implements CustomPacketPayload {

    // sent by position, so only add new ones at the end
    public enum Action {
        TUNE_IN,
        TUNE_OUT,
        CALL_IN,
        CALL_OUT,
        CALL_ACCEPT,
        CALL_DENY,
        CALL_END,
        STATION_DOWN,
        STATION_UP
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RadioActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(id -> Action.values()[id], Action::ordinal), RadioActionPayload::action,
            ByteBufCodecs.stringUtf8(16), RadioActionPayload::target,
            RadioActionPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.ACTION;
    }
}
