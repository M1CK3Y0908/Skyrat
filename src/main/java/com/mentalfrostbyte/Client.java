package com.mentalfrostbyte;

import com.mentalfrostbyte.jello.managers.ModuleManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Visual-only compatibility client used by the migrated Sigma GUI. The old
 * Client bundled gameplay modules, network/IRC services, audio and config
 * persistence; those subsystems are intentionally absent from this client.
 */
public final class Client {
	public static final String FULL_VERSION = "5.1.0";
	public static final Logger logger = LoggerFactory.getLogger("Sigma");
	private static final Client INSTANCE = new Client();

	/** Visual-only module registry; no gameplay/network/audio modules are registered. */
	public final ModuleManager moduleManager = new ModuleManager();

	private Client() {
	}

	public static Client getInstance() {
		return INSTANCE;
	}
}
