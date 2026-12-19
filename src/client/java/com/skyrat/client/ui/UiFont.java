package com.skyrat.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Custom TrueType fonts matching SigmaClient's Jello fonts. Line heights are the
 * AWT FontMetrics heights of the original Slick TrueTypeFont instances, so the
 * same centre/underline offsets can be reproduced.
 */
public final class UiFont {
	private UiFont() {
	}

	public enum H {
		LEFT, CENTER, RIGHT
	}

	public enum V {
		TOP, CENTER, BOTTOM
	}

	public record Spec(Identifier id, int lineHeight, Style style) {
		public FormattedCharSequence sequence(String text) {
			return FormattedCharSequence.forward(text, this.style);
		}
	}

	public static final Spec LIGHT_12 = spec("jello_light_12", 15);
	public static final Spec LIGHT_14 = spec("jello_light_14", 18);
	public static final Spec LIGHT_18 = spec("jello_light_18", 23);
	public static final Spec LIGHT_20 = spec("jello_light_20", 25);
	public static final Spec LIGHT_24 = spec("jello_light_24", 30);
	public static final Spec LIGHT_25 = spec("jello_light_25", 32);
	public static final Spec LIGHT_28 = spec("jello_light_28", 35);
	public static final Spec LIGHT_36 = spec("jello_light_36", 44);
	public static final Spec LIGHT_40 = spec("jello_light_40", 49);
	public static final Spec LIGHT_50 = spec("jello_light_50", 62);

	public static final Spec MEDIUM_14 = spec("jello_medium_14", 18);
	public static final Spec MEDIUM_20 = spec("jello_medium_20", 24);
	public static final Spec MEDIUM_25 = spec("jello_medium_25", 30);
	public static final Spec MEDIUM_28 = spec("jello_medium_28", 34);
	public static final Spec MEDIUM_40 = spec("jello_medium_40", 48);
	public static final Spec MEDIUM_50 = spec("jello_medium_50", 59);

	private static Spec spec(String path, int lineHeight) {
		Identifier id = Identifier.fromNamespaceAndPath("skyrat", path);
		Style style = Style.EMPTY.withFont(new FontDescription.Resource(id));
		return new Spec(id, lineHeight, style);
	}

	public static int width(Minecraft minecraft, Spec font, String text) {
		return text == null || text.isEmpty() ? 0 : minecraft.font.width(font.sequence(text));
	}

	/**
	 * Draws text with the supplied alignment. {@code x} and {@code y} are the
	 * anchor point in the same coordinate space as the current pose.
	 */
	public static void text(GuiGraphicsExtractor graphics, Minecraft minecraft, Spec font, String text,
			float x, float y, int color, H horizontal, V vertical, boolean shadow) {
		if (text == null || text.isEmpty()) {
			return;
		}
		int alpha = color >>> 24;
		if (alpha == 0) {
			return;
		}
		FormattedCharSequence sequence = font.sequence(text);
		int width = minecraft.font.width(sequence);
		float drawX = switch (horizontal) {
			case LEFT -> x;
			case CENTER -> x - width / 2.0F;
			case RIGHT -> x - width;
		};
		float drawY = switch (vertical) {
			case TOP -> y;
			case CENTER -> y - font.lineHeight() / 2.0F;
			case BOTTOM -> y - font.lineHeight();
		};
		graphics.text(minecraft.font, sequence, Math.round(drawX), Math.round(drawY), color, shadow);
	}

	public static void text(GuiGraphicsExtractor graphics, Minecraft minecraft, Spec font, String text,
			float x, float y, int color) {
		text(graphics, minecraft, font, text, x, y, color, H.LEFT, V.TOP, false);
	}
}
