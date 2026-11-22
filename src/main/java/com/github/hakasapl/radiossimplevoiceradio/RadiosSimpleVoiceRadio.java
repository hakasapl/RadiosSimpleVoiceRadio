package com.github.hakasapl.radiossimplevoiceradio;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.hakasapl.radiossimplevoiceradio.state.SavedRadioData;

public class RadiosSimpleVoiceRadio implements ModInitializer {

	public static final String MOD_ID = "radios-simple-voice-radio";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static MinecraftServer SERVER = null;

	@Override
	public void onInitialize() {
		// Game Start
		ServerTickEvents.END_SERVER_TICK.register((server) -> {
			if (server == SERVER) {
				// nothing to update
				return;
			}

			SERVER = server;
			SavedRadioData.updateServer();
		});

		// Register Commands
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			com.github.hakasapl.radiossimplevoiceradio.commands.Station.registerCommands(dispatcher);
		});

		LOGGER.info("Radio's Simple Voice Radio mod initialized!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
