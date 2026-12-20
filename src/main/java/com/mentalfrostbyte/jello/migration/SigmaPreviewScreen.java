package com.mentalfrostbyte.jello.migration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Developer-only rendering probe for the migration branch. It draws the legacy
 * Jello main-menu assets through the new 26.4 helpers so fonts, texture paths,
 * normalised UV blits and pose scaling can be validated before the retained
 * Sigma GUI classes are ported. Enabled only with
 * {@code -Dsigma.migration.preview=true}.
 */
public final class SigmaPreviewScreen extends Screen {
	private static final int LIGHT = 0xFFFEFEFE;
	private static final int DEEP_TEAL = 0xFF010101;

	private static final SigmaTexture BACKGROUND = legacy("background/background.png");
	private static final SigmaTexture MIDDLE = legacy("background/middle.png");
	private static final SigmaTexture FOREGROUND = legacy("background/foreground.png");
	private static final SigmaTexture LOGO = legacy("jello/logo_large.png");
	private static final SigmaTexture SINGLEPLAYER = legacy("jello/icons/singleplayer.png");
	private static final SigmaTexture MULTIPLAYER = legacy("jello/icons/multiplayer.png");
	private static final SigmaTexture REALMS = legacy("jello/icons/shop.png");
	private static final SigmaTexture OPTIONS = legacy("jello/icons/options.png");
	private static final SigmaTexture ALT = legacy("jello/icons/alt.png");
	private static final SigmaTexture[] ICONS = { SINGLEPLAYER, MULTIPLAYER, REALMS, OPTIONS, ALT };

	private int previewTicks;

	public SigmaPreviewScreen() {
		super(Component.literal("Sigma 26.4.1 migration preview"));
	}

	@Override
	public void tick() {
		super.tick();
		if (++this.previewTicks == 40 && Boolean.getBoolean("sigma.migration.screenshot")) {
			Screenshot.grab(this.minecraft, false);
		}
	}

	private static SigmaTexture legacy(String relativePath) {
		return new SigmaTexture("com/mentalfrostbyte/gui/resources/" + relativePath);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		// The legacy main menu paints its own full-screen background layers.
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = this.minecraft;
		int width = minecraft.getWindow().getScreenWidth();
		int height = minecraft.getWindow().getScreenHeight();
		if (width <= 0 || height <= 0) {
			return;
		}
		float scale = SigmaUi.screenScale(minecraft);
		SigmaRenderContext.enter(graphics);
		try {
			SigmaUi.pushScaled(graphics, scale);

			// At rest MainMenuScreen applies its background parallax using the mouse
			// position. The probe uses the window centre as the neutral position.
			float field20967 = -width / 2.0F;
			float field20966 = (height / 2.0F) / (float) width * -114.0F;
			float parallaxFactor = 0.5F - field20967 / (float) width * -1.0F;
			float screenScale = (float) width / 1920.0F;
			int backgroundWidth = (int) (600.0F * screenScale);
			int middleWidth = (int) (450.0F * screenScale);

			SigmaUi.blit(graphics, BACKGROUND.identifier(), field20967 - backgroundWidth * parallaxFactor,
					field20966, width * 2 + backgroundWidth, height + 114, 0xFFFFFFFF);
			SigmaUi.blit(graphics, MIDDLE.identifier(), field20967 - middleWidth * parallaxFactor, field20966,
					width * 2 + middleWidth, height + 114, 0xFFFFFFFF);
			SigmaUi.blit(graphics, FOREGROUND.identifier(), field20967, field20966, width * 2, height + 114,
					0xFFFFFFFF);

			int logoWidth = LOGO.getImageWidth();
			int logoHeight = LOGO.getImageHeight();
			SigmaUi.blit(graphics, LOGO.identifier(), width / 2.0F - logoWidth / 2.0F,
					height / 2.0F - logoHeight, logoWidth, logoHeight, 0xFFFFFFFF);

			for (int index = 0; index < ICONS.length; index++) {
				int x = width / 2 - 305 + index * 122;
				int y = height / 2 + 14;
				SigmaUi.blit(graphics, ICONS[index].identifier(), x, y, 128, 128, LIGHT);
			}

			// JelloMainMenu's text buttons.
			SigmaFonts.drawAligned(graphics, minecraft, SigmaFonts.JELLO_LIGHT_20, "Switch", 220 + 25.0F, 24 + 25.0F,
				0xB3FEFEFE, SigmaFonts.H.CENTER, SigmaFonts.V.CENTER, false);
			SigmaFonts.drawAligned(graphics, minecraft, SigmaFonts.JELLO_LIGHT_20, "Changelog", 90 + 55.0F, 24 + 25.0F,
				0xB3FEFEFE, SigmaFonts.H.CENTER, SigmaFonts.V.CENTER, false);
			SigmaFonts.drawAligned(graphics, minecraft, SigmaFonts.JELLO_LIGHT_20, "Exit", 30 + 25.0F, 24 + 25.0F,
				0x66FEFEFE, SigmaFonts.H.CENTER, SigmaFonts.V.CENTER, false);

			String version = "Jello for Sigma 5.1.0  -  26.4.1";
			String copyright = "Sigma Prod";
			int versionX = width - SigmaFonts.width(minecraft, SigmaFonts.JELLO_LIGHT_20, version) - 9;
			SigmaFonts.draw(graphics, minecraft, SigmaFonts.JELLO_LIGHT_20, version, versionX, height - 31, LIGHT, true);
			SigmaFonts.draw(graphics, minecraft, SigmaFonts.JELLO_LIGHT_20, copyright, 10, height - 31, LIGHT, true);

			SigmaUi.popScaled(graphics);
		} finally {
			SigmaRenderContext.leave();
		}
	}
}
