package com.github.hakasapl.radiossimplevoiceradio.client;

import java.util.ArrayList;
import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadioKeybinds;
import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadiosSimpleVoiceRadioClientConfig;
import com.github.hakasapl.radiossimplevoiceradio.client.gui.RadioHudIndicator;
import com.github.hakasapl.radiossimplevoiceradio.client.gui.RadioStationScreen;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public class RadiosSimpleVoiceRadioClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Load the client configuration
        RadiosSimpleVoiceRadioClientConfig.init();

        // Receive the tuned-state and host state from server
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.TUNED_STATE,
                (payload, context) -> RadioClientState.setTunedCallsign(payload.callsign()));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.HOST_STATE,
                (payload, context) -> RadioClientState.setHostCallsign(payload.callsign()));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.PENDING_CALL,
                (payload, context) -> RadioClientState.setPendingCallsign(payload.callsign()));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.STATION_LIST,
                (payload, context) -> RadioClientState.setStations(toClientStations(payload.stations())));

        // Reset client state on (re)connect and on disconnect
        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> RadioClientState.reset());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> RadioClientState.reset());

        // Register the radio station list screen hotkey
        RadioKeybinds.register();

        // Open the radio station list screen when the hotkey is pressed.
        // Closing it when it is open is handled by the screen itself, because
        // keybind clicks are only registered while no screen is open
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.gui.screen() != null) {
                // only in game and only when no other screen is open
                return;
            }

            while (RadioKeybinds.OPEN_STATION_SCREEN.consumeClick()) {
                client.setScreenAndShow(new RadioStationScreen());
            }
        });

        // register renderer
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.HOTBAR,
                RadiosSimpleVoiceRadio.id("tuned_indicator"),
                RadioHudIndicator::render);
    }

    /**
     * Converts the networked station list into client state entries
     */
    private static List<RadioClientState.StationInfo> toClientStations(
            List<StationListPayload.StationInfo> stations) {
        final var clientStations = new ArrayList<RadioClientState.StationInfo>();
        for (final var station : stations) {
            clientStations.add(new RadioClientState.StationInfo(station.callsign(), station.isUp()));
        }
        return clientStations;
    }
}
