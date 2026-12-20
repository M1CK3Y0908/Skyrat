package com.mentalfrostbyte.jello.migration;

import java.awt.Font;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Minecraft 26.4 TrueType font definitions corresponding to the fonts that the
 * legacy Sigma client loaded through Slick/AWT. The line heights are the AWT
 * FontMetrics heights of those legacy fonts, so Sigma's vertical alignments
 * stay in the same places.
 */
public final class SigmaFonts {
	public enum H {
		LEFT, CENTER, RIGHT
	}

	public enum V {
		TOP, CENTER, BOTTOM
	}

	public record Spec(String name, Identifier id, int lineHeight, int fontSize, Style style) {
		public FormattedCharSequence sequence(String text) {
			return FormattedCharSequence.forward(text, this.style);
		}

		public boolean isVanilla() {
			return this.id == null;
		}
	}

	private SigmaFonts() {
	}

	private static Spec spec(String name, int lineHeight, int fontSize) {
		Identifier id = Identifier.fromNamespaceAndPath("minecraft", "sigma/" + name);
		Style style = Style.EMPTY.withFont(new FontDescription.Resource(id));
		return new Spec(name, id, lineHeight, fontSize, style);
	}

	public static final Spec JELLO_LIGHT_12 = spec("jello_light_12", 15, 12);
	public static final Spec JELLO_LIGHT_14 = spec("jello_light_14", 18, 14);
	public static final Spec JELLO_LIGHT_18 = spec("jello_light_18", 23, 18);
	public static final Spec JELLO_LIGHT_20 = spec("jello_light_20", 25, 20);
	public static final Spec JELLO_LIGHT_24 = spec("jello_light_24", 30, 24);
	public static final Spec JELLO_LIGHT_25 = spec("jello_light_25", 32, 25);
	public static final Spec JELLO_LIGHT_28 = spec("jello_light_28", 35, 28);
	public static final Spec JELLO_LIGHT_36 = spec("jello_light_36", 44, 36);
	public static final Spec JELLO_LIGHT_40 = spec("jello_light_40", 49, 40);
	public static final Spec JELLO_LIGHT_50 = spec("jello_light_50", 62, 50);

	public static final Spec JELLO_MEDIUM_14 = spec("jello_medium_14", 18, 14);
	public static final Spec JELLO_MEDIUM_20 = spec("jello_medium_20", 24, 20);
	public static final Spec JELLO_MEDIUM_25 = spec("jello_medium_25", 30, 25);
	public static final Spec JELLO_MEDIUM_28 = spec("jello_medium_28", 34, 28);
	public static final Spec JELLO_MEDIUM_40 = spec("jello_medium_40", 48, 40);
	public static final Spec JELLO_MEDIUM_50 = spec("jello_medium_50", 59, 50);

	public static final Spec SF_REGULAR_12 = spec("sf_regular_12", 15, 12);
	public static final Spec SF_REGULAR_15 = spec("sf_regular_15", 19, 15);
	public static final Spec SF_REGULAR_17 = spec("sf_regular_17", 22, 17);
	public static final Spec SF_REGULAR_20 = spec("sf_regular_20", 24, 20);
	public static final Spec SF_REGULAR_25 = spec("sf_regular_25", 30, 25);
	public static final Spec SF_REGULAR_28 = spec("sf_regular_28", 34, 28);
	public static final Spec SF_REGULAR_40 = spec("sf_regular_40", 49, 40);

	public static final Spec SF_BOLD_14 = spec("sf_bold_14", 18, 14);
	public static final Spec SF_BOLD_16 = spec("sf_bold_16", 20, 16);
	public static final Spec SF_BOLD_18 = spec("sf_bold_18", 23, 18);
	public static final Spec SF_BOLD_22 = spec("sf_bold_22", 27, 22);

	public static final Spec SF_MEDIUM_17 = spec("sf_medium_17", 22, 17);

	public static final Spec REGULAR_20 = spec("regular_20", 24, 20);
	public static final Spec REGULAR_40 = spec("regular_40", 46, 40);

	public static final Spec HARMONY_MEDIUM_18 = spec("harmony_medium_18", 22, 18);

	public static final Spec VANILLA = new Spec("vanilla", null, 9, 9, Style.EMPTY);

	private static final List<Spec> LIGHT_SPECS = List.of(JELLO_LIGHT_12, JELLO_LIGHT_14, JELLO_LIGHT_18,
			JELLO_LIGHT_20, JELLO_LIGHT_24, JELLO_LIGHT_25, JELLO_LIGHT_28, JELLO_LIGHT_36, JELLO_LIGHT_40,
			JELLO_LIGHT_50);
	private static final List<Spec> MEDIUM_SPECS = List.of(JELLO_MEDIUM_14, JELLO_MEDIUM_20, JELLO_MEDIUM_25,
			JELLO_MEDIUM_28, JELLO_MEDIUM_40, JELLO_MEDIUM_50);
	private static final List<Spec> SF_REGULAR_SPECS = List.of(SF_REGULAR_12, SF_REGULAR_15, SF_REGULAR_17,
			SF_REGULAR_20, SF_REGULAR_25, SF_REGULAR_28, SF_REGULAR_40);
	private static final List<Spec> SF_BOLD_SPECS = List.of(SF_BOLD_14, SF_BOLD_16, SF_BOLD_18, SF_BOLD_22);

	public static int lineHeight(Spec spec) {
		return spec == null ? VANILLA.lineHeight() : spec.lineHeight();
	}

	public static int width(Spec spec, String text) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null) {
			return 0;
		}
		return width(minecraft, spec, text);
	}

	public static int width(Minecraft minecraft, Spec spec, String text) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		Spec resolved = spec == null ? VANILLA : spec;
		if (resolved.isVanilla()) {
			return minecraft.font.width(text);
		}
		return minecraft.font.width(resolved.sequence(text));
	}

	public static void draw(GuiGraphicsExtractor graphics, Minecraft minecraft, Spec spec, String text, float x,
			float y, int color, boolean shadow) {
		if (graphics == null || text == null || text.isEmpty() || (color >>> 24) == 0) {
			return;
		}
		Spec resolved = spec == null ? VANILLA : spec;
		int drawX = Math.round(x);
		int drawY = Math.round(y);
		if (resolved.isVanilla()) {
			graphics.text(minecraft.font, text, drawX, drawY, color, shadow);
		} else {
			graphics.text(minecraft.font, resolved.sequence(text), drawX, drawY, color, shadow);
		}
	}

	public static void draw(GuiGraphicsExtractor graphics, Spec spec, String text, float x, float y, int color,
			boolean shadow) {
		draw(graphics, Minecraft.getInstance(), spec, text, x, y, color, shadow);
	}

	public static void drawAligned(GuiGraphicsExtractor graphics, Minecraft minecraft, Spec spec, String text,
			float x, float y, int color, H horizontal, V vertical, boolean shadow) {
		if (text == null || text.isEmpty() || (color >>> 24) == 0) {
			return;
		}
		float width = width(minecraft, spec, text);
		float height = lineHeight(spec);
		float drawX = switch (horizontal) {
			case LEFT -> x;
			case CENTER -> x - width / 2.0F;
			case RIGHT -> x - width;
		};
		float drawY = switch (vertical) {
			case TOP -> y;
			case CENTER -> y - height / 2.0F;
			case BOTTOM -> y - height;
		};
		draw(graphics, minecraft, spec, text, drawX, drawY, color, shadow);
	}

	public static void drawAligned(GuiGraphicsExtractor graphics, Spec spec, String text, float x, float y, int color,
			H horizontal, V vertical, boolean shadow) {
		drawAligned(graphics, Minecraft.getInstance(), spec, text, x, y, color, horizontal, vertical, shadow);
	}

	/**
	 * Compatibility mapping for code that still builds a Slick-style
	 * {@code TrueTypeFont} from a Java AWT font. Names and sizes that correspond
	 * to a known Sigma font map to the matching migrated definition; other faces
	 * fall back to the nearest Jello light size.
	 */
	public static Spec fromAwtFont(Font font) {
		if (font == null) {
			return JELLO_LIGHT_20;
		}
		String names = (font.getFontName() + " " + font.getFamily() + " " + font.getPSName())
				.toLowerCase(Locale.ROOT);
		int size = Math.max(1, font.getSize());
		if (names.contains("helvetica")) {
			if (names.contains("medium") || names.contains("bold")) {
				return nearest(MEDIUM_SPECS, size);
			}
			return nearest(LIGHT_SPECS, size);
		}
		if (names.contains("sf ui") || names.contains("sf-ui") || names.contains("sf display")
				|| names.contains("sf pro")) {
			if (names.contains("bold")) {
				return nearest(SF_BOLD_SPECS, size);
			}
			if (names.contains("medium")) {
				return SF_MEDIUM_17;
			}
			return nearest(SF_REGULAR_SPECS, size);
		}
		if (names.contains("harmony")) {
			return HARMONY_MEDIUM_18;
		}
		return nearest(LIGHT_SPECS, size);
	}

	private static Spec nearest(List<Spec> specs, int size) {
		Spec best = specs.get(0);
		int bestDistance = Math.abs(best.fontSize() - size);
		for (Spec spec : specs) {
			int distance = Math.abs(spec.fontSize() - size);
			if (distance < bestDistance) {
				best = spec;
				bestDistance = distance;
			}
		}
		return best;
	}
}
