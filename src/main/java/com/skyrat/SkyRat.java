package com.skyrat;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkyRat implements ModInitializer {
	public static final String MOD_ID = "skyrat";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// SkyRat intentionally has no gameplay features yet.
		LOGGER.info("SkyRat loaded.");
	}
}
