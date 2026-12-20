package com.mentalfrostbyte.jello.migration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entry points injected into the official 26.4.1 client by tools/patcher.
 *
 * <p>This is the bootstrap for the visual-only Sigma client. The legacy Sigma
 * screens are still being migrated; the title-screen handoff is currently
 * available behind a developer flag while the retained GUI classes are ported.</p>
 */
public final class SigmaHooks {
	private static final Logger LOGGER = LoggerFactory.getLogger("SigmaMigration");
	private static boolean titleScreenPending;
	private static boolean titleSeen;
	private static boolean tickSeen;

	private SigmaHooks() {
	}

	public static void markTitleScreen() {
		titleScreenPending = true;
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
		if (titleScreenPending) {
			Screen screen = minecraft.gui.screen();
			if (screen instanceof TitleScreen) {
				titleScreenPending = false;
				if (Boolean.getBoolean("sigma.migration.preview")) {
					minecraft.gui.setScreen(new SigmaPreviewScreen());
				}
			}
		}
	}

	public static void renderHud(GuiGraphicsExtractor graphics) {
		// HUD visuals will be ported here.
	}
}
