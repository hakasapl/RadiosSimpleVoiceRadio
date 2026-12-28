package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.Collection;
import java.util.List;

import javax.annotation.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.Permissions;
import com.github.hakasapl.radiossimplevoiceradio.util.StationUtil;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
    public static final CustomPacketPayload.Type<HostGuiPrefPayload> HOST_GUI_PREF = type("host_gui_pref");
    public static final CustomPacketPayload.Type<StationListRequestPayload> STATION_LIST_REQUEST = type(
            "station_list_request");

    private RadioNetworking() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String path) {
        return new CustomPacketPayload.Type<>(RadiosSimpleVoiceRadio.id(path));
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(PLAYER_STATE, PlayerStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(STATION_LIST, StationListPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HOST_CALL_LOG, HostCallLogPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HOST_TEXT_ENTRY, HostTextEntryPayload.STREAM_CODEC);

        PayloadTypeRegistry.serverboundPlay().register(ACTION, RadioActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(HOST_GUI_PREF, HostGuiPrefPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(STATION_LIST_REQUEST, StationListRequestPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ACTION, RadioActionHandler::handle);
        ServerPlayNetworking.registerGlobalReceiver(HOST_GUI_PREF, (payload, context) -> {
            final var player = PlayerList.get(context.player());
            if (player != null) {
                player.setHostPanelVisible(payload.visible());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(STATION_LIST_REQUEST,
                (payload, context) -> sendStationList(context.player()));
    }

    /**
     * Tells a player's client what they are tuned into, on the air with and
     * calling
     */
    public static void syncPlayerState(RSVRPlayer player) {
        send(player.getPlayer(), new PlayerStatePayload(
                callsignOf(StationUtil.getTunedInStation(player)),
                callsignOf(RadioStation.getLive(player)),
                RadioStation.getHosted(player) != null,
                callsignOf(StationUtil.getPendingStation(player))));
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

    public static void broadcastStationList() {
        final var server = RadiosSimpleVoiceRadio.SERVER;
        if (server != null) {
            server.getPlayerList().getPlayers().forEach(RadioNetworking::sendStationList);
        }
    }

    private static void sendStationList(ServerPlayer mcPlayer) {
        if (!ServerPlayNetworking.canSend(mcPlayer, STATION_LIST)) {
            return;
        }

        final var player = PlayerList.get(mcPlayer);
        send(mcPlayer, new StationListPayload(PersistentState.getStations().stream()
                .map(station -> new StationListPayload.StationInfo(station.getCallsign(), station.isUp(),
                        player != null && Permissions.canOperateOnStation(station, player, false)))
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
