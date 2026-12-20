package com.skyrat.client.ui;

import com.skyrat.client.font.ModernUiCompat;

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

	public record Spec(Identifier id, int lineHeight, Style style, int fontSize) {
		public FormattedCharSequence sequence(String text) {
			return FormattedCharSequence.forward(text, this.style);
		}
	}

	public static final Spec LIGHT_12 = spec("jello_light_12", 15, 12);
	public static final Spec LIGHT_14 = spec("jello_light_14", 18, 14);
	public static final Spec LIGHT_18 = spec("jello_light_18", 23, 18);
	public static final Spec LIGHT_20 = spec("jello_light_20", 25, 20);
	public static final Spec LIGHT_24 = spec("jello_light_24", 30, 24);
	public static final Spec LIGHT_25 = spec("jello_light_25", 32, 25);
	public static final Spec LIGHT_28 = spec("jello_light_28", 35, 28);
	public static final Spec LIGHT_36 = spec("jello_light_36", 44, 36);
	public static final Spec LIGHT_40 = spec("jello_light_40", 49, 40);
	public static final Spec LIGHT_50 = spec("jello_light_50", 62, 50);

	public static final Spec MEDIUM_14 = spec("jello_medium_14", 18, 14);
	public static final Spec MEDIUM_20 = spec("jello_medium_20", 24, 20);
	public static final Spec MEDIUM_25 = spec("jello_medium_25", 30, 25);
	public static final Spec MEDIUM_28 = spec("jello_medium_28", 34, 28);
	public static final Spec MEDIUM_40 = spec("jello_medium_40", 48, 40);
	public static final Spec MEDIUM_50 = spec("jello_medium_50", 59, 50);

	private static Spec spec(String path, int lineHeight, int fontSize) {
		Identifier id = Identifier.fromNamespaceAndPath("skyrat", path);
		Style style = Style.EMPTY.withFont(new FontDescription.Resource(id));
		return new Spec(id, lineHeight, style, fontSize);
	}

	public static int width(Minecraft minecraft, Spec font, String text) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		int rawWidth = minecraft.font.width(font.sequence(text));
		float scale = ModernUiCompat.scaleFor(font.fontSize());
		return scale == 1.0F ? rawWidth : Math.round(rawWidth * scale);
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
		int rawWidth = minecraft.font.width(sequence);
		float scale = ModernUiCompat.scaleFor(font.fontSize());
		float width = rawWidth * scale;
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
		int pixelX = Math.round(drawX);
		int pixelY = Math.round(drawY);
		if (scale == 1.0F) {
			graphics.text(minecraft.font, sequence, pixelX, pixelY, color, shadow);
			return;
		}

		// ModernUI ignores the per-provider TTF size, so a font definition that
		// SkyRat uses at 20 px is otherwise rendered at ModernUI's 8 px base
		// size. Scale the glyphs back to the requested size while keeping the
		// vanilla 7 px baseline fixed, matching the AWT path's vertical metrics
		// and the layout sizes used by the rest of the SkyRat UI.
		graphics.pose().pushMatrix();
		graphics.pose().translate(pixelX, pixelY + 7.0F);
		graphics.pose().scale(scale, scale);
		graphics.pose().translate(0.0F, -7.0F);
		graphics.text(minecraft.font, sequence, 0, 0, color, shadow);
		graphics.pose().popMatrix();
	}

	public static void text(GuiGraphicsExtractor graphics, Minecraft minecraft, Spec font, String text,
			float x, float y, int color) {
		text(graphics, minecraft, font, text, x, y, color, H.LEFT, V.TOP, false);
	}
}
