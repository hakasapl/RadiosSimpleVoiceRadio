package com.github.hakasapl.radiossimplevoiceradio.client;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public class RadiosSimpleVoiceRadioClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Load the client configuration
        RadioClientConfig.init();

        // Receive the tuned-state and host state from server
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.TUNED_STATE,
                (payload, context) -> RadioClientState.setTunedCallsign(payload.callsign()));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.HOST_STATE,
                (payload, context) -> RadioClientState.setHostCallsign(payload.callsign()));

        // Reset client state on (re)connect and on disconnect
        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> RadioClientState.reset());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> RadioClientState.reset());

        // register renderer
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.HOTBAR,
                RadiosSimpleVoiceRadio.id("tuned_indicator"),
                RadioHudIndicator::render);
    }
}