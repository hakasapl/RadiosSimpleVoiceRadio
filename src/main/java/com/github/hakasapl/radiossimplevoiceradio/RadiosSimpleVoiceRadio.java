package com.github.hakasapl.radiossimplevoiceradio;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RadiosSimpleVoiceRadio implements ModInitializer {

	public static final String MOD_ID = "example_mod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Example mod initialized!");
	}
}
