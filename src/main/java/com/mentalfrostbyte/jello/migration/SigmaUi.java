package com.mentalfrostbyte.jello.migration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/**
 * Low-level 26.4 drawing helpers for the migrated Sigma GUI. Coordinates are
 * "Sigma pixels" (logical window pixels); hosts push a pose scale so the GUI
 * keeps its original physical size independent of Minecraft's GUI scale.
 */
public final class SigmaUi {
	public static final Identifier CIRCLE_MASK = Identifier.fromNamespaceAndPath("minecraft",
			"sigma/textures/ui/circle_mask.png");

	public static final Identifier SHADOW_CORNER_1 = legacy("jello/shadow_corner.png");
	public static final Identifier SHADOW_CORNER_2 = legacy("jello/shadow_corner_2.png");
	public static final Identifier SHADOW_CORNER_3 = legacy("jello/shadow_corner_3.png");
	public static final Identifier SHADOW_CORNER_4 = legacy("jello/shadow_corner_4.png");
	public static final Identifier SHADOW_LEFT = legacy("jello/shadow_left.png");
	public static final Identifier SHADOW_RIGHT = legacy("jello/shadow_right.png");
	public static final Identifier SHADOW_TOP = legacy("jello/shadow_top.png");
	public static final Identifier SHADOW_BOTTOM = legacy("jello/shadow_bottom.png");

	private SigmaUi() {
	}

	private static Identifier legacy(String relativePath) {
		return Identifier.fromNamespaceAndPath("minecraft",
				"com/mentalfrostbyte/gui/resources/" + relativePath);
	}

	public static float screenScale(Minecraft minecraft) {
		if (minecraft == null || minecraft.getWindow() == null) {
			return 1.0F;
		}
		int screenWidth = minecraft.getWindow().getScreenWidth();
		if (screenWidth <= 0) {
			return 1.0F;
		}
		float scale = (float) minecraft.getWindow().getGuiScaledWidth() / (float) screenWidth;
		return scale <= 0.0F ? 1.0F : scale;
	}

	public static int designWidth(Minecraft minecraft) {
		return minecraft.getWindow().getScreenWidth();
	}

	public static int designHeight(Minecraft minecraft) {
		return minecraft.getWindow().getScreenHeight();
	}

	public static float toDesignX(Minecraft minecraft, double guiX) {
		return (float) (guiX / screenScale(minecraft));
	}

	public static float toDesignY(Minecraft minecraft, double guiY) {
		return (float) (guiY / screenScale(minecraft));
	}

	public static void pushScaled(GuiGraphicsExtractor graphics, float scale) {
		graphics.pose().pushMatrix();
		graphics.pose().scale(scale, scale);
	}

	public static void popScaled(GuiGraphicsExtractor graphics) {
		graphics.pose().popMatrix();
	}

	public static int applyAlpha(int color, float alpha) {
		float clamped = Math.max(0.0F, Math.min(1.0F, alpha));
		return ((int) (clamped * 255.0F) << 24) | (color & 0xFFFFFF);
	}

	public static void rect(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int color) {
		if (width <= 0.0F || height <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		int x1 = Math.round(x + width);
		int y1 = Math.round(y + height);
		if (x1 > x0 && y1 > y0) {
			graphics.fill(x0, y0, x1, y1, color);
		}
	}

	public static void rectBetween(GuiGraphicsExtractor graphics, float x0, float y0, float x1, float y1,
			int color) {
		rect(graphics, x0, y0, x1 - x0, y1 - y0, color);
	}

	/**
	 * Draws a complete image stretched to the target rectangle. Passing the
	 * normalized UV range 0..1 avoids needing the actual texture dimensions.
	 */
	public static void blit(GuiGraphicsExtractor graphics, Identifier texture, float x, float y, float width,
			float height, int color) {
		if (texture == null || width <= 0.0F || height <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		int x1 = Math.round(x + width);
		int y1 = Math.round(y + height);
		if (x1 <= x0 || y1 <= y0) {
			return;
		}
		graphics.blit(GuiPipeline.TEXTURED, texture, x0, y0, 0.0F, 0.0F, x1 - x0, y1 - y0, 1, 1, 1, 1, color);
	}

	public static void blit(GuiGraphicsExtractor graphics, SigmaTexture texture, float x, float y, float width,
			float height, int color) {
		if (texture != null) {
			blit(graphics, texture.identifier(), x, y, width, height, color);
		}
	}

	/**
	 * Draws a pixel rectangle from a texture. The UV arithmetic matches the
	 * legacy Slick drawImage implementation, which addressed source pixels.
	 */
	public static void blitRegion(GuiGraphicsExtractor graphics, SigmaTexture texture, float x, float y, float width,
			float height, float sourceX, float sourceY, float sourceWidth, float sourceHeight, int color) {
		if (texture == null || width <= 0.0F || height <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		int x1 = Math.round(x + width);
		int y1 = Math.round(y + height);
		int textureWidth = Math.max(1, texture.getImageWidth());
		int textureHeight = Math.max(1, texture.getImageHeight());
		if (x1 <= x0 || y1 <= y0) {
			return;
		}
		graphics.blit(GuiPipeline.TEXTURED, texture.identifier(), x0, y0, sourceX, sourceY, x1 - x0, y1 - y0,
				Math.max(1, Math.round(sourceWidth)), Math.max(1, Math.round(sourceHeight)), textureWidth,
				textureHeight, color);
	}

	public static void scissor(GuiGraphicsExtractor graphics, float x0, float y0, float x1, float y1) {
		int ix0 = Math.round(x0);
		int iy0 = Math.round(y0);
		int ix1 = Math.round(x1);
		int iy1 = Math.round(y1);
		if (ix1 > ix0 && iy1 > iy0) {
			graphics.enableScissor(ix0, iy0, ix1, iy1);
		}
	}

	public static void roundRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height,
			float radius, int color) {
		if (width <= 0.0F || height <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		float r = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
		if (r < 0.5F) {
			rect(graphics, x, y, width, height, color);
			return;
		}
		// Interior bands, matching the reticle-filled rounded rectangle used by
		// the legacy RenderUtil.
		rect(graphics, x, y + r, width, height - 2.0F * r, color);
		rect(graphics, x + r, y, width - 2.0F * r, r, color);
		rect(graphics, x + r, y + height - r, width - 2.0F * r, r, color);
		cornerCircle(graphics, x, y, r, color);
		cornerCircle(graphics, x + width - 2.0F * r, y, r, color);
		cornerCircle(graphics, x, y + height - 2.0F * r, r, color);
		cornerCircle(graphics, x + width - 2.0F * r, y + height - 2.0F * r, r, color);
	}

	public static void roundRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height,
			int color) {
		rect(graphics, x, y, width, height, color);
	}

	private static void cornerCircle(GuiGraphicsExtractor graphics, float x, float y, float radius, int color) {
		scissor(graphics, x, y, x + radius * 2.0F, y + radius * 2.0F);
		circle(graphics, x + radius, y + radius, radius, color);
		graphics.disableScissor();
	}

	/** Filled circle; {@code radius} is a radius, not a diameter. */
	public static void circle(GuiGraphicsExtractor graphics, float centerX, float centerY, float radius, int color) {
		ellipse(graphics, centerX, centerY, radius, radius, color);
	}

	/** Filled ellipse with independent horizontal and vertical radii. */
	public static void ellipse(GuiGraphicsExtractor graphics, float centerX, float centerY, float radiusX,
			float radiusY, int color) {
		if (graphics == null || radiusX <= 0.0F || radiusY <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		blit(graphics, CIRCLE_MASK, centerX - radiusX, centerY - radiusY, radiusX * 2.0F, radiusY * 2.0F, color);
	}

	/**
	 * Soft exterior shadow corresponding to Sigma's six-float drawRoundedRect
	 * overload. The legacy GL code used the jello shadow slice textures.
	 */
	public static void shadowRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height,
			float radius, int color) {
		if (radius <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		blit(graphics, SHADOW_CORNER_1, x - radius, y - radius, radius, radius, color);
		blit(graphics, SHADOW_CORNER_2, x + width, y - radius, radius, radius, color);
		blit(graphics, SHADOW_CORNER_3, x - radius, y + height, radius, radius, color);
		blit(graphics, SHADOW_CORNER_4, x + width, y + height, radius, radius, color);
		blit(graphics, SHADOW_LEFT, x - radius, y, radius, height, color);
		blit(graphics, SHADOW_RIGHT, x + width, y, radius, height, color);
		blit(graphics, SHADOW_TOP, x, y - radius, width, radius, color);
		blit(graphics, SHADOW_BOTTOM, x, y + height, width, radius, color);
	}

	public static boolean inside(double x, double y, float rx, float ry, float rw, float rh) {
		return x >= rx && y >= ry && x < rx + rw && y < ry + rh;
	}
}
