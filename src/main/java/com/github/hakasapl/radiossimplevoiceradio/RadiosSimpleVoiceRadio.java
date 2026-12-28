package com.github.hakasapl.radiossimplevoiceradio;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;
import com.github.hakasapl.radiossimplevoiceradio.cli.RadioCommands;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

public class RadiosSimpleVoiceRadio implements ModInitializer {

	public static final String MOD_ID = "radios-simple-voice-radio";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	// the running server, also read by the voice chat threads
	public static volatile MinecraftServer SERVER = null;

	@Override
	public void onInitialize() {
		RadiosSimpleVoiceRadioConfig.init();

		// after the worlds are loaded, but before the first tick
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			SERVER = server;
			PersistentState.load(server);
		});

		// Clear all per-session state on server stop
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SERVER = null;
			PersistentState.unload();
			RadioStation.clearLive();
			PlayerList.clear();
		});

		CommandRegistrationCallback.EVENT
				.register((dispatcher, registryAccess, environment) -> RadioCommands.register(dispatcher));

		RadioNetworking.register();

		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> removePlayer(listener.player.getUUID()));

		LOGGER.info("Radio's Simple Voice Radio mod initialized!");
	}

	/**
	 * Takes a player who left the server or the voice chat out of every station
	 */
	public static void removePlayer(UUID uuid) {
		final var player = PlayerList.remove(uuid);
		if (player != null) {
			PersistentState.getStations().forEach(station -> station.removePlayer(player));
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
