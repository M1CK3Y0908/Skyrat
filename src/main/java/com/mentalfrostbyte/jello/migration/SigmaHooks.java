package com.mentalfrostbyte.jello.migration;

import com.mentalfrostbyte.Client;
import com.mentalfrostbyte.jello.event.impl.game.render.EventRender2DOffset;
import com.mentalfrostbyte.jello.event.impl.game.world.EventTick;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import team.sdhq.eventBus.EventBus;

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
	private static boolean rightShiftWasDown;
	private static boolean debugClickGuiOpened;
	private static boolean debugWorldRequested;
	private static boolean debugWorldSeen;
	private static int debugHudTicks;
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
		// Bring up the visual-only module registry once the game is ticking.
		Client.getInstance().moduleManager.initializeModules();
		if (titleScreenPending) {
			Screen screen = minecraft.gui.screen();
			if (screen instanceof TitleScreen) {
				titleScreenPending = false;
				minecraft.gui.setScreen(new SigmaMenuHostScreen());
			}
		}
		handleClickGuiKey(minecraft);
		handleDebugWorldLoad(minecraft);
		if (minecraft.player != null) {
			if (!debugWorldSeen) {
				debugWorldSeen = true;
				LOGGER.info("[SigmaDebug] in-world HUD hooks active");
			}
			if (Boolean.getBoolean("sigma.migration.screenshot") && ++debugHudTicks == 120) {
				Screenshot.grab(minecraft, false);
			}
		}
		if (Boolean.getBoolean("sigma.migration.debug") && ++debugTicks % 20 == 0) {
			Screen screen = minecraft.gui.screen();
			LOGGER.info("[SigmaDebug] screen={} clientTicks={}", screen == null ? "null" : screen.getClass().getName(),
					debugTicks);
		}
		EventBus.call(new EventTick());
	}

	/** Development-only helper used to bring up the local test world. */
	private static boolean debugWorldLoadEnabled() {
		String value = System.getProperty("sigma.migration.loadWorld");
		return value != null && !"false".equalsIgnoreCase(value);
	}

	private static void handleDebugWorldLoad(Minecraft minecraft) {
		if (debugWorldRequested || !debugWorldLoadEnabled()) {
			return;
		}
		Screen current = minecraft.gui.screen();
		if (current instanceof SigmaMenuHostScreen) {
			debugWorldRequested = true;
			String levelId = System.getProperty("sigma.migration.loadWorld", "New World");
			if (levelId == null || levelId.isBlank() || "true".equalsIgnoreCase(levelId)) {
				levelId = "New World";
			}
			LOGGER.info("[SigmaDebug] opening test world {}", levelId);
			String worldToOpen = levelId;
			try {
				minecraft.createWorldOpenFlows().openWorld(worldToOpen,
						() -> LOGGER.warn("[SigmaDebug] failed to open test world {}", worldToOpen));
			} catch (RuntimeException exception) {
				LOGGER.error("[SigmaDebug] could not open test world {}", worldToOpen, exception);
			}
		}
	}

	/**
	 * The old Sigma client bound Right Shift to the ClickGui through KeyManager.
	 * As in the old KeyboardListener, the bind is only active while no screen is
	 * open; the visual-only client polls the same key here and opens the retained
	 * ClickGui over the running game.
	 */
	private static void handleClickGuiKey(Minecraft minecraft) {
		boolean rightShiftDown = InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
		boolean edge = rightShiftDown && !rightShiftWasDown;
		Screen current = minecraft.gui.screen();
		boolean requestOpen = false;

		if (Boolean.getBoolean("sigma.migration.clickgui") && !debugClickGuiOpened) {
			// Migration-only forced open. With loadWorld set we wait for the
			// in-game state; otherwise the title host is used for visual checks.
			if (debugWorldLoadEnabled()) {
				if (minecraft.player != null && current == null) {
					requestOpen = true;
					debugClickGuiOpened = true;
				}
			} else if (current == null || current instanceof SigmaMenuHostScreen) {
				requestOpen = true;
				debugClickGuiOpened = true;
			}
		} else if (edge && minecraft.player != null && current == null && minecraft.gui.overlay() == null) {
			requestOpen = true;
		}

		if (requestOpen && (current == null || current instanceof SigmaMenuHostScreen)) {
			minecraft.gui.setScreen(new SigmaClickGuiHostScreen(current));
		}
		rightShiftWasDown = rightShiftDown;
	}

	public static void renderHud(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.player == null || graphics == null) {
			return;
		}
		Client.getInstance();
		if (minecraft.getWindow().getScreenWidth() <= 0 || minecraft.getWindow().getScreenHeight() <= 0) {
			return;
		}
		float scale = SigmaUi.screenScale(minecraft);
		SigmaRenderContext.enter(graphics);
		try {
			SigmaUi.pushScaled(graphics, scale);
			EventBus.call(new EventRender2DOffset());
			SigmaUi.popScaled(graphics);
		} finally {
			SigmaRenderContext.leave();
		}
	}
}
