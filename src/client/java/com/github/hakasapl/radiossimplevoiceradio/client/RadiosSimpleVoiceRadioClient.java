package com.github.hakasapl.radiossimplevoiceradio.client;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public class RadiosSimpleVoiceRadioClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Receive the tuned-state sync from the server
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.TUNED_STATE,
                (payload, context) -> RadioClientState.setTunedCallsign(payload.callsign()));

        // Register the tuned-in indicator after the hotbar element, so it
        // inherits the hotbar's render condition (hidden while F1 is held)
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.HOTBAR,
                RadiosSimpleVoiceRadio.id("tuned_indicator"),
                RadioHudIndicator::render);
    }
}