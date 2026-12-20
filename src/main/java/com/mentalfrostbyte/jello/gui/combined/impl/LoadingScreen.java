package com.mentalfrostbyte.jello.gui.combined.impl;

import com.mentalfrostbyte.jello.migration.SigmaRenderContext;
import com.mentalfrostbyte.jello.migration.SigmaTexture;
import com.mentalfrostbyte.jello.migration.SigmaUi;
import com.mentalfrostbyte.jello.util.client.render.Resources;
import com.mentalfrostbyte.jello.util.client.render.theme.ClientColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.newdawn.slick.opengl.Texture;

/**
 * Retained visual part of the 1.16.4 Sigma loading screen. The old class also
 * owned the Slick/IAsyncReloader finish state machine; in 26.4 that lifecycle
 * belongs to {@code LoadingOverlay}, which calls {@link #xd(float, float)} on
 * every frame. The background, logo scale, text-shadow colours and progress-bar
 * geometry below are the original {@code LoadingScreen.xd} drawing code.
 *
 * <p>The background is the old processed/blurred {@code loading/back.png}, now
 * baked to {@code loading/back_loading.png}; the old runtime AWT blur is
 * reproduced by {@code tools/loading-art/LoadingArtGenerator.java}. The logo is
 * the original 910x156 wordmark with SKYRAT in place of SIGMA.</p>
 */
public final class LoadingScreen {
	public static Texture sigmaLogo;
	public static Texture back;
	public static Texture background;

	private LoadingScreen() {
	}

	private static void ensureTextures() {
		if (sigmaLogo == null) {
			sigmaLogo = Resources.loadTexture("com/mentalfrostbyte/gui/resources/sigma/logo.png");
		}
		if (back == null) {
			back = Resources.loadTexture("com/mentalfrostbyte/gui/resources/loading/back.png");
		}
		if (background == null) {
			background = Resources.loadTexture("com/mentalfrostbyte/gui/resources/loading/back_loading.png");
		}
	}

	public static void xd(float bgOpacity, float progress) {
		GuiGraphicsExtractor graphics = SigmaRenderContext.graphicsOrNull();
		if (graphics == null) {
			return;
		}
		draw(graphics, bgOpacity, progress);
	}

	public static void draw(GuiGraphicsExtractor graphics, float bgOpacity, float progress) {
		Minecraft minecraft = Minecraft.getInstance();
		if (graphics == null || minecraft == null) {
			return;
		}
		int width = SigmaUi.designWidth(minecraft);
		int height = SigmaUi.designHeight(minecraft);
		if (width <= 0 || height <= 0) {
			return;
		}
		ensureTextures();

		// Exact order of the legacy xd method: blurred background, dark overlay,
		// scaled logo, progress bar.
		drawTexture(graphics, background, 0.0F, 0.0F, width, height,
				SigmaUi.applyAlpha(0xFFFFFFFF, bgOpacity));
		graphics.fill(0, 0, width, height, SigmaUi.applyAlpha(0x000000, 0.75F));

		int logoWidth = 455;
		int logoHeight = 78;
		int logoX = (width - logoWidth) / 2;
		int logoY = Math.round((height - logoHeight) / 2 - 14.0F * bgOpacity);
		float op = Math.max(0.0F, bgOpacity);
		float logoScale = 0.75F + op * op * op * op * 0.25F;

		graphics.pose().pushMatrix();
		graphics.pose().translate((float) (width / 2), (float) (height / 2));
		graphics.pose().scale(logoScale, logoScale);
		graphics.pose().translate((float) (-width / 2), (float) (-height / 2));

		drawTexture(graphics, sigmaLogo, (float) logoX, (float) logoY, (float) logoWidth, (float) logoHeight,
				SigmaUi.applyAlpha(ClientColors.LIGHT_GREYISH_BLUE.getColor(), bgOpacity));

		float fillPercent = Math.min(1.0F, progress * 1.02F);
		int barGap = 80;
		if (bgOpacity == 1.0F) {
			SigmaUi.roundRect(graphics, logoX, logoY + logoHeight + barGap, logoWidth, 20.0F, 10.0F,
					SigmaUi.applyAlpha(ClientColors.LIGHT_GREYISH_BLUE.getColor(), 0.3F * bgOpacity));
			SigmaUi.roundRect(graphics, logoX + 1.0F, logoY + logoHeight + barGap + 1.0F, logoWidth - 2.0F, 18.0F,
					9.0F, SigmaUi.applyAlpha(ClientColors.DEEP_TEAL.getColor(), bgOpacity));
		}

		SigmaUi.roundRect(graphics, logoX + 2.0F, logoY + logoHeight + barGap + 2.0F,
				(float) (int) ((float) (logoWidth - 4) * fillPercent), 16.0F, 8.0F,
				SigmaUi.applyAlpha(ClientColors.LIGHT_GREYISH_BLUE.getColor(), 0.9F * bgOpacity));
		graphics.pose().popMatrix();
	}

	private static void drawTexture(GuiGraphicsExtractor graphics, Texture texture, float x, float y, float width,
			float height, int color) {
		if (texture instanceof SigmaTexture migrated) {
			SigmaUi.blit(graphics, migrated, x, y, width, height, color);
		}
	}
}
