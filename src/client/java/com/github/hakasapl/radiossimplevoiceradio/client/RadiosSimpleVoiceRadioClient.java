package com.github.hakasapl.radiossimplevoiceradio.client;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadioKeybinds;
import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadiosSimpleVoiceRadioClientConfig;
import com.github.hakasapl.radiossimplevoiceradio.client.gui.RadioHostLogScreen;
import com.github.hakasapl.radiossimplevoiceradio.client.gui.RadioHudIndicator;
import com.github.hakasapl.radiossimplevoiceradio.client.gui.RadioStationScreen;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.network.HostGuiPrefPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.PlayerStatePayload;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class RadiosSimpleVoiceRadioClient implements ClientModInitializer {
    // the host closed the log themselves, so it does not come back on its own
    private static boolean hostLogDismissed = false;
    // whether the server was last told that the host log is shown
    private static boolean hostLogReported = false;
    private static String lastHostedCallsign = "";

    @Override
    public void onInitializeClient() {
        RadiosSimpleVoiceRadioClientConfig.init();

        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.PLAYER_STATE,
                (payload, context) -> RadioClientState.setPlayer(payload));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.STATION_LIST,
                (payload, context) -> RadioClientState.setStations(payload));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.HOST_CALL_LOG,
                (payload, context) -> RadioClientState.setCallLog(payload));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.HOST_TEXT_ENTRY,
                (payload, context) -> RadioClientState.addTextEntry(payload));

        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> reset());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> reset());

        RadioKeybinds.register();
        ClientTickEvents.END_CLIENT_TICK.register(RadiosSimpleVoiceRadioClient::tick);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.HOTBAR,
                RadiosSimpleVoiceRadio.id("tuned_indicator"),
                RadioHudIndicator::render);
    }

    /**
     * Sends a packet, unless the server does not have this mod
     */
    public static void send(CustomPacketPayload payload) {
        if (ClientPlayNetworking.canSend(payload.type())) {
            ClientPlayNetworking.send(payload);
        }
    }

    /**
     * Keeps the host log closed until the hotkey is pressed or the player hosts
     * another station
     */
    public static void dismissHostLog() {
        hostLogDismissed = true;
    }

    private static void reset() {
        RadioClientState.reset();
        hostLogReported = false;
    }

    private static void tick(Minecraft client) {
        if (client.player == null) {
            return;
        }

        final PlayerStatePayload player = RadioClientState.getPlayer();
        final var hostedCallsign = player.isHost() ? player.live() : "";
        if (!hostedCallsign.equals(lastHostedCallsign)) {
            lastHostedCallsign = hostedCallsign;
            hostLogDismissed = false;
        }

        // the hotkey opens the host log while hosting and the station list
        // otherwise; the screens close themselves on it
        while (client.gui.screen() == null && RadioKeybinds.OPEN_STATION_SCREEN.consumeClick()) {
            if (player.isHost()) {
                hostLogDismissed = false;
                break;
            }
            client.setScreenAndShow(new RadioStationScreen());
        }

        // the host log shows up on its own and takes over from the station list,
        // but never covers another screen
        final var screen = client.gui.screen();
        if (player.isHost() && !hostLogDismissed && (screen == null || screen instanceof RadioStationScreen)) {
            client.setScreenAndShow(new RadioHostLogScreen());
        } else if (!player.isHost() && screen instanceof RadioHostLogScreen) {
            client.setScreenAndShow(null);
        }

        // the server only sends the host's messages to chat while the log is
        // not shown, whatever the reason
        final boolean hostLogShown = client.gui.screen() instanceof RadioHostLogScreen;
        if (hostLogShown != hostLogReported) {
            hostLogReported = hostLogShown;
            send(new HostGuiPrefPayload(hostLogShown));
        }
    }
}
