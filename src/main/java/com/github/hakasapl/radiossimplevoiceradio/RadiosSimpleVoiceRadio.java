package com.github.hakasapl.radiossimplevoiceradio;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.DiscChannelManager;
import com.github.hakasapl.radiossimplevoiceradio.state.HostLogPanelState;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;

public class RadiosSimpleVoiceRadio implements ModInitializer {

	public static final String MOD_ID = "radios-simple-voice-radio";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static MinecraftServer SERVER = null;

	@Override
	public void onInitialize() {
		// Load the server configuration
		RadiosSimpleVoiceRadioConfig.init();

		// Game Start
		ServerTickEvents.END_SERVER_TICK.register((server) -> {
			if (server == SERVER) {
				// nothing to update
				return;
			}

			SERVER = server;
		});

		// Clear all per-session state on server stop
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DiscChannelManager.clearAll();
			PlayerList.clear();
			HostLogPanelState.clear();
			if (SERVER == server) {
				SERVER = null;
			}
		});

		// Register Commands
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			com.github.hakasapl.radiossimplevoiceradio.cli.CLICall.registerCommands(dispatcher);
			com.github.hakasapl.radiossimplevoiceradio.cli.CLIDisc.registerCommands(dispatcher);
			com.github.hakasapl.radiossimplevoiceradio.cli.CLIQuick.registerCommands(dispatcher);
			com.github.hakasapl.radiossimplevoiceradio.cli.CLIStation.registerCommands(dispatcher);
			com.github.hakasapl.radiossimplevoiceradio.cli.CLIText.registerCommands(dispatcher);
			com.github.hakasapl.radiossimplevoiceradio.cli.CLITune.registerCommands(dispatcher);
		});

		// Register Networking
		RadioNetworking.register();

		// Resync the tuned state when a player's play connection is established
		ServerPlayConnectionEvents.JOIN
				.register((handler, sender, server) -> RadioNetworking.resyncTunedState(handler.player));
		ServerPlayConnectionEvents.JOIN
				.register((handler, sender, server) -> RadioNetworking.resyncHostState(handler.player));
		ServerPlayConnectionEvents.JOIN
				.register((handler, sender, server) -> RadioNetworking.resyncPendingCall(handler.player));
		ServerPlayConnectionEvents.JOIN
				.register((handler, sender, server) -> RadioNetworking.resyncCallLog(handler.player));
		ServerPlayConnectionEvents.DISCONNECT
				.register((listener, server) -> RadiosSimpleVoiceRadioVoicechatPlugin
						.removePlayerFromStations(listener.player.getUUID()));
		ServerPlayConnectionEvents.DISCONNECT
				.register((listener, server) -> HostLogPanelState.remove(listener.player.getUUID()));

		LOGGER.info("Radio's Simple Voice Radio mod initialized!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
