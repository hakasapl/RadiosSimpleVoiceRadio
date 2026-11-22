package com.github.hakasapl.radiossimplevoiceradio;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.brigadier.Command;

public class RadiosSimpleVoiceRadio implements ModInitializer {

	public static final String MOD_ID = "radios-simple-voice-radio";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Register Commands
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("rsvr").executes(context -> {
				context.getSource().sendSuccess(() -> Component.literal("Called /rsvr"), false);
				return Command.SINGLE_SUCCESS;
			}));
		});

		LOGGER.info("Radio's Simple Voice Radio mod initialized!");
	}
}
