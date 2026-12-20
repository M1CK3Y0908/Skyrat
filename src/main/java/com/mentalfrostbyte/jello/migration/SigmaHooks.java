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
 * <p>This is the bootstrap for the visual-only Sigma client. The injected title
 * hook hands the vanilla title screen over to the retained Sigma main menu via
 * {@link SigmaMenuHostScreen}; the remaining visual screens are still being
 * migrated.</p>
 */
public final class SigmaHooks {
	private static final Logger LOGGER = LoggerFactory.getLogger("SigmaMigration");
	private static boolean titleScreenPending;
	private static boolean titleSeen;
	private static boolean tickSeen;
	private static int debugTicks;

	private SigmaHooks() {
	}

	public static void markTitleScreen() {
		titleScreenPending = true;
		if (!titleSeen) {
			titleSeen = true;
			LOGGER.info("[Sigma] TitleScreen hook reached; opening migrated main menu");
		}
	}

	public static void onClientTick(Minecraft minecraft) {
		if (!tickSeen) {
			tickSeen = true;
			LOGGER.info("[Sigma] 26.4 direct client hooks active");
		}
		if (titleScreenPending) {
			Screen screen = minecraft.gui.screen();
			if (screen instanceof TitleScreen) {
				titleScreenPending = false;
				minecraft.gui.setScreen(new SigmaMenuHostScreen());
			}
		}
		if (Boolean.getBoolean("sigma.migration.debug") && ++debugTicks % 20 == 0) {
			Screen screen = minecraft.gui.screen();
			LOGGER.info("[SigmaDebug] screen={} clientTicks={}", screen == null ? "null" : screen.getClass().getName(),
					debugTicks);
		}
	}

	public static void renderHud(GuiGraphicsExtractor graphics) {
		// HUD visuals will be ported here.
	}
}
