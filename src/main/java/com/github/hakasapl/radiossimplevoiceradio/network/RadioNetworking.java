package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.network.OpenScreenPayload.RadioScreenType;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class RadioNetworking {
    // server -> client
    public static final CustomPacketPayload.Type<PlayerStatePayload> PLAYER_STATE = type("player_state");
    public static final CustomPacketPayload.Type<StationListPayload> STATION_LIST = type("station_list");
    public static final CustomPacketPayload.Type<HostCallLogPayload> HOST_CALL_LOG = type("host_call_log");
    public static final CustomPacketPayload.Type<HostTextEntryPayload> HOST_TEXT_ENTRY = type("host_text_entry");
    // client -> server
    public static final CustomPacketPayload.Type<RadioActionPayload> ACTION = type("action");
    public static final CustomPacketPayload.Type<OpenScreenPayload> OPEN_SCREEN = type("open_screen");

    // the buttons of the radio GUI: 10 quick clicks, then 2 per second
    private static final RateLimiter ACTION_LIMIT = new RateLimiter(10, 500);
    private static final RateLimiter STATION_LIST_LIMIT = new RateLimiter(10, 500);

    // the players who have the station list open
    private static final Set<UUID> STATION_LIST_VIEWERS = new HashSet<>();

    private RadioNetworking() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String path) {
        return new CustomPacketPayload.Type<>(RadiosSimpleVoiceRadio.id(path));
    }

    /**
     * Sends an enum constant by its position
     */
    static <E extends Enum<E>> StreamCodec<ByteBuf, E> enumCodec(E[] values) {
        return ByteBufCodecs.VAR_INT.map(id -> {
            if (id < 0 || id >= values.length) {
                throw new DecoderException("Unknown " + values[0].getDeclaringClass().getSimpleName() + ": " + id);
            }
            return values[id];
        }, Enum::ordinal);
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(PLAYER_STATE, PlayerStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(STATION_LIST, StationListPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HOST_CALL_LOG, HostCallLogPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HOST_TEXT_ENTRY, HostTextEntryPayload.STREAM_CODEC);

        PayloadTypeRegistry.serverboundPlay().register(ACTION, RadioActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(OPEN_SCREEN, OpenScreenPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ACTION, RadioNetworking::onAction);
        ServerPlayNetworking.registerGlobalReceiver(OPEN_SCREEN,
                (payload, context) -> onOpenScreen(context.player(), payload.screen()));
    }

    /**
     * Drops what is remembered about a player who left the server
     */
    public static void forgetPlayer(UUID uuid) {
        STATION_LIST_VIEWERS.remove(uuid);
        ACTION_LIMIT.forget(uuid);
        STATION_LIST_LIMIT.forget(uuid);
    }

    private static void onAction(RadioActionPayload payload, ServerPlayNetworking.Context context) {
        final boolean allowed = ACTION_LIMIT.tryAcquire(context.player().getUUID());
        RadioActionHandler.handle(payload, context.player(), allowed);
    }

    private static void onOpenScreen(ServerPlayer mcPlayer, RadioScreenType screen) {
        final var player = PlayerList.get(mcPlayer);
        if (player != null) {
            player.setHostPanelVisible(screen == RadioScreenType.HOST_LOG);
        }

        final var uuid = mcPlayer.getUUID();
        if (screen != RadioScreenType.STATION_LIST) {
            STATION_LIST_VIEWERS.remove(uuid);
        } else if (STATION_LIST_VIEWERS.add(uuid) && STATION_LIST_LIMIT.tryAcquire(uuid)) {
            sendStationList(mcPlayer);
        }
    }

    /**
     * Tells a player's client what they are tuned into, on the air with and
     * calling
     */
    public static void syncPlayerState(RSVRPlayer player) {
        send(player.getPlayer(), new PlayerStatePayload(
                callsignOf(player.getTunedStation()),
                callsignOf(player.getLiveStation()),
                player.getHostedStation() != null,
                callsignOf(player.getPendingStation())));
    }

    /**
     * Sends the callers of a station to its host
     */
    public static void syncCallLog(RadioStation station) {
        final var host = station.getHost();
        if (host != null) {
            send(host.getPlayer(), new HostCallLogPayload(
                    usernamesOf(station.getPendingCallers()), usernamesOf(station.getCallers())));
        }
    }

    public static void sendTextEntry(RSVRPlayer host, String from, String message) {
        send(host.getPlayer(), new HostTextEntryPayload(from, message));
    }

    /**
     * Sends the changed station list to everyone who has it open
     */
    public static void syncStationList() {
        final var server = RadiosSimpleVoiceRadio.getServer();
        if (server != null) {
            STATION_LIST_VIEWERS.forEach(uuid -> sendStationList(server.getPlayerList().getPlayer(uuid)));
        }
    }

    private static void sendStationList(@Nullable ServerPlayer mcPlayer) {
        if (mcPlayer == null) {
            return;
        }

        send(mcPlayer, new StationListPayload(PersistentState.getStations().stream()
                .map(station -> new StationListPayload.StationInfo(station.getCallsign(), station.isUp(),
                        station.isOwner(mcPlayer.getUUID())))
                .toList()));
    }

    /**
     * Sends a packet, unless the player left or does not have this mod
     */
    private static void send(@Nullable ServerPlayer player, CustomPacketPayload payload) {
        if (player != null && ServerPlayNetworking.canSend(player, payload.type())) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static String callsignOf(@Nullable RadioStation station) {
        return station == null ? "" : station.getCallsign();
    }

    private static List<String> usernamesOf(Collection<RSVRPlayer> players) {
        return players.stream().map(RSVRPlayer::getUsername).toList();
    }
}
