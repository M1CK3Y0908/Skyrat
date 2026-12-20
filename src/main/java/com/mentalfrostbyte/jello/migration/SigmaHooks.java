package com.mentalfrostbyte.jello.migration;

import com.mentalfrostbyte.Client;
import com.mentalfrostbyte.jello.event.impl.game.render.EventRender2DOffset;
import com.mentalfrostbyte.jello.event.impl.game.world.EventTick;
import com.mentalfrostbyte.jello.event.impl.player.EventUpdate;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import team.sdhq.eventBus.EventBus;

/**
 * Entry points injected into the official 26.4.1 client by tools/patcher.
 *
 * <p>This is the bootstrap for the visual-only Sigma client. The title hook
 * hands the vanilla title screen over to the retained Sigma main menu, the tick
 * hook drives the visual-only module registry and Right Shift ClickGui bind, and
 * the HUD hook dispatches the migrated HUD modules.</p>
 */
public final class SigmaHooks {
	private static final Logger LOGGER = LoggerFactory.getLogger("SigmaMigration");
	private static boolean titleScreenPending;
	private static boolean titleSeen;
	private static boolean tickSeen;
	private static boolean rightShiftWasDown;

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
		if (minecraft.player != null) {
			EventBus.call(new EventUpdate());
		}
		EventBus.call(new EventTick());
	}

	/**
	 * The old Sigma client bound Right Shift to the ClickGui through KeyManager.
	 * As in the old KeyboardListener, the bind is only active while no screen is
	 * open; the visual-only client polls the same key here and opens the retained
	 * ClickGui over the running game.
	 */
	private static void handleClickGuiKey(Minecraft minecraft) {
		boolean rightShiftDown = InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
		if (rightShiftDown && !rightShiftWasDown) {
			Screen current = minecraft.gui.screen();
			if (minecraft.player != null && current == null && minecraft.gui.overlay() == null) {
				minecraft.gui.setScreen(new SigmaClickGuiHostScreen(null));
			}
		}
		rightShiftWasDown = rightShiftDown;
	}

	public static void renderHud(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.player == null || graphics == null) {
			return;
		}
		Client.getInstance().moduleManager.initializeModules();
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
