package com.skyrat.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.skyrat.client.ui.KeystrokesHud;
import com.skyrat.client.ui.SkyRatClickGuiScreen;
import com.skyrat.client.ui.SkyRatMainMenuScreen;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;

public final class SkyRatClient implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("skyrat");
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("skyrat", "gui"));
	private static KeyMapping clickGuiKey;

	public static KeyMapping clickGuiKey() {
		return clickGuiKey;
	}

	@Override
	public void onInitializeClient() {
		clickGuiKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.skyrat.clickgui", InputConstants.KEY_RSHIFT, CATEGORY),
				KeyMappingContext.IN_GAME);

		// Jello KeyStrokes HUD.
		KeystrokesHud keystrokes = new KeystrokesHud();
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("skyrat", "keystrokes"), keystrokes);

		// Replace the vanilla title screen with the ported Jello modern main menu.
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof TitleScreen) {
				LOGGER.info("Replacing vanilla TitleScreen with the SkyRat Jello main menu");
				client.gui.setScreen(new SkyRatMainMenuScreen());
			}
		});

		// Right Shift opens the ClickGUI while in game (Sigma's default ClickGui bind).
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (clickGuiKey.consumeClick()) {
				if (client.gui.screen() == null) {
					client.gui.setScreen(new SkyRatClickGuiScreen());
				}
			}
		});
	}
}
