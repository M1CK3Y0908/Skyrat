package org.newdawn.slick;

import com.mentalfrostbyte.jello.migration.SigmaFonts;
import com.mentalfrostbyte.jello.migration.SigmaRenderContext;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Compatibility replacement for Slick's TrueTypeFont. The migrated Sigma code
 * still refers to this type; drawing goes through the AWT-rasterised glyph
 * atlases in {@code SigmaFonts} (or the Minecraft TTF definition when an atlas
 * is unavailable) and the current {@code GuiGraphicsExtractor}.
 */
public class TrueTypeFont {
	private final SigmaFonts.Spec spec;
	private final java.awt.Font awtFont;

	public TrueTypeFont(SigmaFonts.Spec spec) {
		this.spec = spec == null ? SigmaFonts.JELLO_LIGHT_20 : spec;
		this.awtFont = null;
	}

	public TrueTypeFont(java.awt.Font font, boolean antiAlias) {
		this.awtFont = font;
		this.spec = SigmaFonts.fromAwtFont(font);
	}

	public TrueTypeFont(java.awt.Font font, int size) {
		this.awtFont = font == null ? null : font.deriveFont((float) size);
		this.spec = SigmaFonts.fromAwtFont(this.awtFont);
	}

	public TrueTypeFont(java.awt.Font font, boolean antiAlias, char[] additionalChars) {
		this.awtFont = font;
		this.spec = SigmaFonts.fromAwtFont(font);
	}

	public SigmaFonts.Spec spec() {
		return this.spec;
	}

	public java.awt.Font awtFont() {
		return this.awtFont;
	}

	public int getWidth(String text) {
		return SigmaFonts.width(this.spec, text);
	}

	public int getHeight() {
		return SigmaFonts.lineHeight(this.spec);
	}

	public int getHeight(String text) {
		return SigmaFonts.lineHeight(this.spec);
	}

	public int getLineHeight() {
		return SigmaFonts.lineHeight(this.spec);
	}

	public void drawString(float x, float y, String text) {
		this.drawString(x, y, text, Color.white);
	}

	public void drawString(float x, float y, String text, Color color) {
		this.drawString(x, y, text, color, 0, text == null ? -1 : text.length() - 1);
	}

	public void drawString(float x, float y, String text, Color color, int startIndex, int endIndex) {
		if (text == null || color == null) {
			return;
		}
		String value = text;
		if (startIndex > 0 || endIndex < text.length() - 1) {
			int from = Math.max(0, Math.min(startIndex, text.length()));
			int to = Math.max(from, Math.min(endIndex + 1, text.length()));
			value = text.substring(from, to);
		}
		GuiGraphicsExtractor graphics = SigmaRenderContext.graphicsOrNull();
		if (graphics == null) {
			return;
		}
		SigmaFonts.draw(graphics, this.spec, value, x, y, color.toARGB(), false);
	}
}
