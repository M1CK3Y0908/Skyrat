package com.skyrat.client.font;

import net.minecraft.client.Minecraft;

/**
 * Tracks the glyph oversampling used for the global Minecraft font.
 *
 * <p>Minecraft samples its glyph atlas with nearest-neighbour filtering. A TTF
 * provider is therefore only crisp when its baked glyph resolution matches the
 * real GUI pixel density: downscaling drops whole texel rows and upscaling
 * produces blocky glyphs. The global font is baked at the current GUI scale
 * (like ModernUI's auto resolution), while the resolution is re-applied whenever
 * the GUI scale changes.</p>
 */
public final class SkyRatFontResolution {
	/** Used until the window and its GUI scale are available. */
	public static final int FALLBACK_GUI_SCALE = 2;
	private static final int MAX_GUI_SCALE = 8;

	/** -1 until FontManager has loaded the SkyRat default font at least once. */
	private static volatile int loadedGuiScale = -1;

	private SkyRatFontResolution() {
	}

	public static int currentGuiScale() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.getWindow() == null) {
			return FALLBACK_GUI_SCALE;
		}
		int guiScale = minecraft.getWindow().getGuiScale();
		return guiScale > 0 ? clamp(guiScale) : FALLBACK_GUI_SCALE;
	}

	public static int clamp(int guiScale) {
		return Math.max(1, Math.min(MAX_GUI_SCALE, guiScale));
	}

	public static void markDefaultFontLoaded(int guiScale) {
		loadedGuiScale = clamp(guiScale);
	}

	public static int loadedGuiScale() {
		return loadedGuiScale;
	}
}
