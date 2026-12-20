package com.mentalfrostbyte.jello.migration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entry points injected into the official 26.4.1 client by tools/patcher.
 *
 * <p>This is the bootstrap for the visual-only Sigma client. The legacy Sigma
 * screens are still being migrated, so this scaffold currently records that
 * the hooks are alive and leaves the vanilla title screen in place. Each hook
 * will be replaced by the migrated Sigma visual entry as the port proceeds.</p>
 */
public final class SigmaHooks {
	private static final Logger LOGGER = LoggerFactory.getLogger("SigmaMigration");
	private static boolean titleSeen;
	private static boolean tickSeen;

	private SigmaHooks() {
	}

	public static void markTitleScreen() {
		if (!titleSeen) {
			titleSeen = true;
			LOGGER.info("[Sigma] TitleScreen hook reached; legacy visual screen port is pending");
		}
	}

	public static void onClientTick(Minecraft minecraft) {
		if (!tickSeen) {
			tickSeen = true;
			LOGGER.info("[Sigma] Minecraft tick hook active (26.4.1 direct client scaffold)");
		}
	}

	public static void renderHud(GuiGraphicsExtractor graphics) {
		// HUD visuals will be ported here.
	}
}
