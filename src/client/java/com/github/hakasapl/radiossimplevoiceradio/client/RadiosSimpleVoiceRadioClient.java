package com.github.hakasapl.radiossimplevoiceradio.client;

import java.util.ArrayList;
import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadioKeybinds;
import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadiosSimpleVoiceRadioClientConfig;
import com.github.hakasapl.radiossimplevoiceradio.client.gui.RadioHudIndicator;
import com.github.hakasapl.radiossimplevoiceradio.client.gui.RadioHostLogScreen;
import com.github.hakasapl.radiossimplevoiceradio.client.gui.RadioStationScreen;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.network.HostGuiPrefPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;

public class RadiosSimpleVoiceRadioClient implements ClientModInitializer {

    // state of the auto-shown host log panel (call log + text log)
    private static RadioHostLogScreen activeHostLogScreen;
    private static boolean hostLogDismissed = false;
    private static String lastHostCallsign = "";
    private static boolean lastStationHost = false;

    public static void markHostLogDismissed() {
        hostLogDismissed = true;
        // the panel is hidden now: let the host chat messages show in chat
        // again so nothing is lost
        sendHostPanelVisible(false);
    }

    /**
     * Tells the server whether the host log panel is shown, so the host chat
     * messages the panel already shows are only suppressed while it is up
     */
    private static void sendHostPanelVisible(boolean visible) {
        final var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.level() != null) {
            ClientPlayNetworking.send(new HostGuiPrefPayload(visible));
        }
    }

    @Override
    public void onInitializeClient() {
        // Load the client configuration
        RadiosSimpleVoiceRadioClientConfig.init();

        // Receive the tuned-state and host state from server
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.TUNED_STATE,
                (payload, context) -> RadioClientState.setTunedCallsign(payload.callsign()));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.HOST_STATE,
                (payload, context) -> RadioClientState.setHostState(payload.callsign(), payload.isStationHost()));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.PENDING_CALL,
                (payload, context) -> RadioClientState.setPendingCallsign(payload.callsign()));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.STATION_LIST,
                (payload, context) -> RadioClientState.setStations(toClientStations(payload.stations())));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.HOST_CALL_LOG,
                (payload, context) -> RadioClientState.setCallLog(payload.pending(), payload.live()));
        ClientPlayNetworking.registerGlobalReceiver(RadioNetworking.HOST_TEXT_ENTRY,
                (payload, context) -> RadioClientState.addTextEntry(payload.from(), payload.message()));

        // Reset client state on (re)connect and on disconnect
        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> RadioClientState.reset());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> RadioClientState.reset());

        // Register the radio station list screen hotkey
        RadioKeybinds.register();

        // Open the radio GUI when the hotkey is pressed: the host log panel
        // while hosting a station, the station list otherwise. Closing the
        // open panel is handled by the screen itself, because keybind clicks
        // are only registered while no screen is open
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.gui.screen() != null) {
                // only in game and only when no other screen is open
                return;
            }

            while (RadioKeybinds.OPEN_STATION_SCREEN.consumeClick()) {
                if (RadioClientState.isStationHost()) {
                    // hosting: the hotkey toggles the host log panel. It is
                    // closed from within the screen itself, so here it is
                    // always brought back
                    hostLogDismissed = false;
                } else {
                    // not hosting: the station list, as always
                    client.setScreenAndShow(new RadioStationScreen());
                }
            }
        });

        // Manage the host log panel (call log + text log): it shows up on its
        // own while the player is hosting a station, and the keybind toggles
        // it while it is dismissed
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                return;
            }

            final var hostCallsign = RadioClientState.getHostCallsign();
            final var isStationHost = RadioClientState.isStationHost();
            if (!hostCallsign.equals(lastHostCallsign) || isStationHost != lastStationHost) {
                // hosting a different station (or none, or no longer the actual
                // host): the panel may show up again
                lastHostCallsign = hostCallsign;
                lastStationHost = isStationHost;
                hostLogDismissed = false;
            }

            final var screen = client.gui.screen();
            final var shouldShow = isStationHost && !hostLogDismissed;
            if (shouldShow && screen == null) {
                activeHostLogScreen = new RadioHostLogScreen();
                client.setScreenAndShow(activeHostLogScreen);
                // the panel is up now: the host chat messages it shows can be
                // suppressed on the server
                sendHostPanelVisible(true);
            } else if (activeHostLogScreen != null) {
                if (screen == activeHostLogScreen && !shouldShow) {
                    // no longer hosting: close the panel
                    client.setScreenAndShow(null);
                }
                if (screen != activeHostLogScreen) {
                    // replaced by another screen (e.g. the station list): just
                    // forget it, it reopens when that screen closes
                    activeHostLogScreen = null;
                }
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
            clientStations.add(new RadioClientState.StationInfo(station.callsign(), station.isUp(),
                    station.canOperate()));
        }
        return clientStations;
    }
}
