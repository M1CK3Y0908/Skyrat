package com.mentalfrostbyte.jello.util.game.render;

import com.mentalfrostbyte.jello.gui.combined.CustomGuiScreen;
import com.mentalfrostbyte.jello.migration.SigmaFonts;
import com.mentalfrostbyte.jello.migration.SigmaRenderContext;
import com.mentalfrostbyte.jello.migration.SigmaTexture;
import com.mentalfrostbyte.jello.migration.SigmaUi;
import com.mentalfrostbyte.jello.util.client.render.FontSizeAdjust;
import com.mentalfrostbyte.jello.util.client.render.theme.ClientColors;
import org.newdawn.slick.TrueTypeFont;
import org.newdawn.slick.opengl.Texture;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Visual-only migration of Sigma's legacy RenderUtil. The old immediate-mode
 * OpenGL drawing and world/item effects are replaced by 26.4
 * GuiGraphicsExtractor calls; the public helpers used by the retained GUI keep
 * their original names and argument semantics.
 */
public final class RenderUtil {
	private static final ThreadLocal<Integer> SCISSOR_DEPTH = ThreadLocal.withInitial(() -> 0);

	private RenderUtil() {
	}

	private static GuiGraphicsExtractor graphics() {
		return SigmaRenderContext.graphicsOrNull();
	}

	private static SigmaTexture sigma(Texture texture) {
		return texture instanceof SigmaTexture migrated ? migrated : null;
	}

	// ---------------------------------------------------------------------
	// Text
	// ---------------------------------------------------------------------

	public static void drawString(TrueTypeFont font, float x, float y, String text, int color) {
		drawString(font, x, y, text, color, FontSizeAdjust.field14488, FontSizeAdjust.field14489, false);
	}

	public static void drawString(TrueTypeFont font, float x, float y, String text, int color,
			FontSizeAdjust widthAdjust, FontSizeAdjust heightAdjust) {
		drawString(font, x, y, text, color, widthAdjust, heightAdjust, false);
	}

	public static void drawString(TrueTypeFont font, float x, float y, String text, int color,
			FontSizeAdjust widthAdjust, FontSizeAdjust heightAdjust, boolean shadow) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null || text == null || text.isEmpty() || font == null) {
			return;
		}
		int adjustedWidth = 0;
		int adjustedHeight = 0;
		switch (widthAdjust) {
			case NEGATE_AND_DIVIDE_BY_2 -> adjustedWidth = -font.getWidth(text) / 2;
			case WIDTH_NEGATE -> adjustedWidth = -font.getWidth(text);
			default -> {
			}
		}
		switch (heightAdjust) {
			case NEGATE_AND_DIVIDE_BY_2 -> adjustedHeight = -font.getHeight(text) / 2;
			case HEIGHT_NEGATE -> adjustedHeight = -font.getHeight(text);
			default -> {
			}
		}
		float drawX = Math.round(x + adjustedWidth);
		float drawY = Math.round(y + adjustedHeight);
		if (shadow) {
			SigmaFonts.draw(graphics, font.spec(), text, drawX, drawY + 2.0F, 0x59000000, false);
		}
		SigmaFonts.draw(graphics, font.spec(), text, drawX, drawY, color, false);
	}

	// ---------------------------------------------------------------------
	// Images
	// ---------------------------------------------------------------------

	public static void drawImage(float x, float y, float width, float height, Texture texture) {
		drawImage(x, y, width, height, texture, 0xFFFFFFFF);
	}

	public static void drawImage(float x, float y, float width, float height, Texture texture, float alphaValue) {
		drawImage(x, y, width, height, texture,
				RenderUtil2.applyAlpha(ClientColors.LIGHT_GREYISH_BLUE.getColor(), alphaValue));
	}

	public static void drawImage(float x, float y, float width, float height, Texture texture, int color) {
		drawImage(x, y, width, height, texture, color, 0.0F, 0.0F,
				texture == null ? 0.0F : (float) texture.getImageWidth(),
				texture == null ? 0.0F : (float) texture.getImageHeight(), true);
	}

	public static void drawImage(float x, float y, float width, float height, Texture texture, int color,
			boolean linearFiltering) {
		drawImage(x, y, width, height, texture, color, 0.0F, 0.0F,
				texture == null ? 0.0F : (float) texture.getImageWidth(),
				texture == null ? 0.0F : (float) texture.getImageHeight(), linearFiltering);
	}

	public static void drawImage(float x, float y, float width, float height, Texture texture, int color,
			float tlX, float tlY, float siW, float siH) {
		drawImage(x, y, width, height, texture, color, tlX, tlY, siW, siH, true);
	}

	public static void drawImage(float x, float y, float width, float height, Texture texture, int color,
			float tlX, float tlY, float siW, float siH, boolean linearFiltering) {
		GuiGraphicsExtractor graphics = graphics();
		SigmaTexture migrated = sigma(texture);
		if (graphics == null || migrated == null) {
			return;
		}
		if (Math.abs(tlX) < 0.0001F && Math.abs(tlY) < 0.0001F && siW == texture.getImageWidth()
				&& siH == texture.getImageHeight()) {
			SigmaUi.blit(graphics, migrated, x, y, width, height, color);
		} else {
			SigmaUi.blitRegion(graphics, migrated, x, y, width, height, tlX, tlY, siW, siH, color);
		}
	}

	public static void drawImage2(float x, float y, float width, float height, Texture texture, int color,
			boolean linearFiltering) {
		drawImage(x, y, width, height, texture, color, 0.0F, 0.0F,
				texture == null ? 0.0F : (float) texture.getImageWidth(),
				texture == null ? 0.0F : (float) texture.getImageHeight(), linearFiltering);
	}

	public static void drawTexture(float x, float y, float width, float height, Texture texture, int color) {
		drawImage(x, y, width, height, texture, color);
	}

	// ---------------------------------------------------------------------
	// Rectangles and rounded rectangles
	// ---------------------------------------------------------------------

	public static void drawRect(double x1, double y1, double x2, double y2, int color) {
		drawRect((float) x1, (float) y1, (float) x2, (float) y2, color);
	}

	public static void drawRect(float x1, float y1, float x2, float y2, int color) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		SigmaUi.rectBetween(graphics, Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2),
				color);
	}

	public static void drawRect2(float x, float y, float width, float height, int color) {
		drawRect(x, y, x + width, y + height, color);
	}

	/** Legacy endpoint overload: despite the name this draws a plain rectangle. */
	public static void drawRoundedRect(float x, float y, float sizedX, float sizedY, int color) {
		drawRect(x, y, sizedX, sizedY, color);
	}

	/** Legacy wrapper that turns width/height into endpoint coordinates. */
	public static void drawRoundedRect2(float x, float y, float width, float height, int color) {
		drawRoundedRect(x, y, x + width, y + height, color);
	}

	/** Legacy rounded fill; {@code size} is the corner radius. */
	public static void drawRoundedRect(float x, float y, float width, float height, float size, int color) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		SigmaUi.roundRect(graphics, x, y, width, height, size, color);
	}

	/** Legacy exterior-shadow overload (last argument is opacity). */
	public static void drawRoundedRect(float x, float y, float width, float height, float size, float opacity) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		int color = RenderUtil2.applyAlpha(ClientColors.LIGHT_GREYISH_BLUE.getColor(), opacity);
		SigmaUi.shadowRect(graphics, x, y, width, height, size, color);
	}

	public static void drawRoundedButton(float x, float y, float width, float height, float radius, int color) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		SigmaUi.roundRect(graphics, x, y, width, height, radius, color);
	}

	public static void drawCircle(float centerX, float centerY, float size, int color) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		SigmaUi.ellipse(graphics, centerX, centerY, size / 2.0F, size / 2.0F, color);
	}

	public static void drawFilledArc(float x, float y, float size, int color) {
		drawFilledArc(x, y, 0.0F, 360.0F, Math.max(0.0F, size - 1.0F), Math.max(0.0F, size - 1.0F), color);
	}

	public static void drawFilledArc(float x, float y, float startAngle, float endAngle, float radius,
			int color) {
		drawFilledArc(x, y, startAngle, endAngle, radius, radius, color);
	}

	/**
	 * The legacy renderer filled a circular fan. Full circles are reproduced
	 * with the migrated circle mask; partial arcs currently use the same fill and
	 * will be refined where progress rings are migrated.
	 */
	public static void drawFilledArc(float x, float y, float startAngle, float endAngle, float hRadius,
			float vRadius, int color) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		SigmaUi.ellipse(graphics, x, y, hRadius, vRadius, color);
	}

	/**
	 * Legacy four-corner colour quad. 26.4 only exposes two-colour gradients, so
	 * the bilinear fill is emitted as one-pixel-wide vertical gradient columns.
	 */
	public static void drawQuad(int x1, int y1, int x2, int y2, int topLeft, int topRight, int bottomRight,
			int bottomLeft) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		int left = Math.min(x1, x2);
		int right = Math.max(x1, x2);
		int top = Math.min(y1, y2);
		int bottom = Math.max(y1, y2);
		if (right <= left || bottom <= top) {
			return;
		}
		if (x1 > x2) {
			int swap = topLeft;
			topLeft = topRight;
			topRight = swap;
			swap = bottomLeft;
			bottomLeft = bottomRight;
			bottomRight = swap;
		}
		if (y1 > y2) {
			int swap = topLeft;
			topLeft = bottomLeft;
			bottomLeft = swap;
			swap = topRight;
			topRight = bottomRight;
			bottomRight = swap;
		}
		int width = right - left;
		for (int i = 0; i < width; i++) {
			float t = (i + 0.5F) / (float) width;
			int topColor = lerpColor(topLeft, topRight, t);
			int bottomColor = lerpColor(bottomLeft, bottomRight, t);
			graphics.fillGradient(left + i, top, left + i + 1, bottom, topColor, bottomColor);
		}
	}

	private static int lerpColor(int from, int to, float t) {
		int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t + 0.5F);
		int r = (int) (((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t + 0.5F);
		int g = (int) (((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t + 0.5F);
		int b = (int) (((from) & 0xFF) + (((to) & 0xFF) - ((from) & 0xFF)) * t + 0.5F);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/** Legacy one-pixel outline helper. */
	public static void method11428(float x1, float y1, float x2, float y2, int color) {
		method11429(x1, y1, x2, y2, 1, color);
	}

	public static void method11429(float x1, float y1, float x2, float y2, int thickness, int color) {
		drawRoundedRect(x1, y2 - thickness, x2 - thickness, y2, color);
		drawRoundedRect(x1, y1, x2 - thickness, y1 + thickness, color);
		drawRoundedRect(x1, y1 + thickness, x1 + thickness, y2 - thickness, color);
		drawRoundedRect(x2 - thickness, y1, x2, y2, color);
	}

	// ---------------------------------------------------------------------
	// Scissoring
	// ---------------------------------------------------------------------

	public static void startScissor(int x, int y, int width, int height, boolean scale) {
		startScissorInternal(x, y, width, height);
	}

	public static void startScissor(float x, float y, float width, float height) {
		startScissorInternal((int) x, (int) y, (int) (x + width), (int) (y + height));
	}

	private static void startScissorInternal(int x1, int y1, int x2, int y2) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		int left = Math.min(x1, x2);
		int top = Math.min(y1, y2);
		int right = Math.max(x1, x2);
		int bottom = Math.max(y1, y2);
		if (right <= left || bottom <= top) {
			return;
		}
		graphics.enableScissor(left, top, right, bottom);
		SCISSOR_DEPTH.set(SCISSOR_DEPTH.get() + 1);
	}

	public static void restoreScissor() {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		int depth = SCISSOR_DEPTH.get();
		if (depth > 0) {
			graphics.disableScissor();
			SCISSOR_DEPTH.set(depth - 1);
		}
	}

	public static void drawBlurredBackground(int x, int y, int width, int height) {
		startScissor(x, y, width, height, false);
	}

	public static void drawBlurredBackground(float x, float y, float width, float height) {
		startScissor(x, y, width, height);
	}

	public static void method11415(CustomGuiScreen screen) {
		if (screen != null) {
			startScissor(screen.getXA(), screen.getYA(), screen.getXA() + screen.getWidthA(),
					screen.getYA() + screen.getHeightA(), true);
		}
	}

	/** Legacy inset highlight used by some Jello controls. */
	public static void method11464(float x, float y, float width, float height, float radius, float opacity) {
		GuiGraphicsExtractor graphics = graphics();
		if (graphics == null) {
			return;
		}
		int color = RenderUtil2.applyAlpha(ClientColors.LIGHT_GREYISH_BLUE.getColor(), opacity);
		drawImage(x, y, radius, height, com.mentalfrostbyte.jello.util.client.render.Resources.shadowRightPNG,
				color, false);
		drawImage(x + width - radius, y, radius, height,
				com.mentalfrostbyte.jello.util.client.render.Resources.shadowLeftPNG, color, false);
		drawImage(x, y, width, radius,
				com.mentalfrostbyte.jello.util.client.render.Resources.shadowBottomPNG, color, false);
		drawImage(x, y + height - radius, width, radius,
				com.mentalfrostbyte.jello.util.client.render.Resources.shadowTopPNG, color, false);
	}
}
