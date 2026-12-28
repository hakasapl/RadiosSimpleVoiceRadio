package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client sync of the full call log for a station the player is
 * hosting: the usernames of pending callers (waiting for the host to accept)
 * and callers on a live call.
 */
public record HostCallLogPayload(List<String> pending, List<String> live) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, HostCallLogPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.pending().size());
                for (final var name : payload.pending()) {
                    buf.writeUtf(name, 16);
                }
                buf.writeVarInt(payload.live().size());
                for (final var name : payload.live()) {
                    buf.writeUtf(name, 16);
                }
            },
            buf -> {
                final var pending = new ArrayList<String>();
                final int pendingCount = buf.readVarInt();
                for (int i = 0; i < pendingCount; i++) {
                    pending.add(buf.readUtf(16));
                }

                final var live = new ArrayList<String>();
                final int liveCount = buf.readVarInt();
                for (int i = 0; i < liveCount; i++) {
                    live.add(buf.readUtf(16));
                }

                return new HostCallLogPayload(pending, live);
            });

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return RadioNetworking.HOST_CALL_LOG;
    }
}
