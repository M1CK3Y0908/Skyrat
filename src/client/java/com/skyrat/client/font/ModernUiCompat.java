package com.skyrat.client.font;

import java.lang.reflect.Field;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Makes SkyRat's per-size Jello font definitions work alongside ModernUI.
 *
 * <p>ModernUI replaces Minecraft's font engine and deliberately ignores the
 * {@code size} field of TTF providers. It always renders TTF text at its own
 * {@code baseFontSize} (8 GUI pixels by default), which makes the Jello UI
 * text far too small because SkyRat relies on 12-50 px font definitions for
 * layout. When ModernUI is present we therefore restore the intended glyph
 * size with a per-spec pose scale, and {@link com.skyrat.client.ui.UiFont}
 * scales the measured text width by the same factor. Without ModernUI this
 * class is inert and the normal AWT/SkyRat glyph path is unchanged.</p>
 */
public final class ModernUiCompat {
	private static final Logger LOGGER = LoggerFactory.getLogger("skyrat");
	private static final Field BASE_FONT_SIZE_FIELD;
	private static volatile boolean logged;

	static {
		Field field = null;
		if (FabricLoader.getInstance().isModLoaded("modernui")) {
			try {
				Class<?> processor = Class.forName(
						"icyllis.modernui.mc.text.TextLayoutProcessor", false,
						ModernUiCompat.class.getClassLoader());
				field = processor.getField("sBaseFontSize");
			} catch (Throwable e) {
				LOGGER.warn("ModernUI is installed but its text engine could not be resolved; "
						+ "SkyRat font sizes will not be compensated", e);
			}
		}
		BASE_FONT_SIZE_FIELD = field;
	}

	private ModernUiCompat() {
	}

	public static boolean isActive() {
		return BASE_FONT_SIZE_FIELD != null;
	}

	/**
	 * @param requestedSize the design-pixel size encoded in the SkyRat font
	 *                      definition ({@code jello_light_20} -> 20)
	 * @return the additional pose scale needed to obtain that size from
	 *         ModernUI's base font size, or {@code 1} when ModernUI is absent
	 */
	public static float scaleFor(int requestedSize) {
		if (BASE_FONT_SIZE_FIELD == null) {
			return 1.0F;
		}
		float base = 8.0F;
		try {
			float value = BASE_FONT_SIZE_FIELD.getFloat(null);
			if (value > 0.0F && Float.isFinite(value)) {
				base = value;
			}
		} catch (Throwable ignored) {
			// Fall back to ModernUI's default value.
		}
		if (!logged) {
			logged = true;
			LOGGER.info("ModernUI text sizing detected; restoring SkyRat font sizes against baseFontSize={}", base);
		}
		float scale = requestedSize / base;
		return Math.abs(scale - 1.0F) < 0.0001F ? 1.0F : scale;
	}
}
