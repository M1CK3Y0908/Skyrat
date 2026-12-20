package com.skyrat.client.ui;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/**
 * Low-level drawing helpers shared by the ported Jello screens. Coordinates are
 * expressed in "Sigma pixels" (logical window pixels). Callers push a pose
 * scaled by {@link #screenScale(Minecraft)} so the UI keeps the same physical
 * size regardless of the Minecraft GUI scale, like the original client does.
 */
public final class Ui {
	private Ui() {
	}

	public static final String MOD_ID = "skyrat";

	public static final int DEEP_TEAL = 0xFF010101;
	public static final int LIGHT_GREYISH_BLUE = 0xFFFEFEFE;
	public static final int MID_GREY = 0xFF999999;
	public static final int WHITE = 0xFFFFFFFF;
	public static final int TRANSPARENT = 0x00000000;

	public static final int MODULE_OFF = 0x70F5F5F5;
	public static final int MODULE_OFF_SECONDARY = 0x00CACACA;
	public static final int MODULE_ON = 0xFF29A6FF;
	public static final int MODULE_ON_SECONDARY = 0xFF29B8FF;
	public static final int CHECKBOX_OFF = 0xFFC0C0C0;
	public static final int SLIDER = 0xFF3B99FD;
	public static final int DROPDOWN_BG = 0xFF131313;
	public static final int DROPDOWN_BG_SECONDARY = 0xFF161616;
	public static final int DROPDOWN_ITEM = 0xFFEAEAEA;
	public static final int INPUT_LINE = 0xCACACACA;
	public static final int INPUT_SELECTION = 0xFFABD2FE;
	public static final int FULLSCREEN_DIM = 0x73010101;

	public static final Identifier BACKGROUND = tex("mainmenu/background.png");
	public static final Identifier MIDDLE = tex("mainmenu/middle.png");
	public static final Identifier FOREGROUND = tex("mainmenu/foreground.png");
	public static final Identifier PANORAMA = tex("mainmenu/panorama.png");
	public static final Identifier LOGO = tex("mainmenu/logo.png");
	public static final Identifier LOGO_2X = tex("mainmenu/logo_2x.png");
	public static final Identifier ICON_SINGLEPLAYER = tex("mainmenu/icon_singleplayer.png");
	public static final Identifier ICON_MULTIPLAYER = tex("mainmenu/icon_multiplayer.png");
	public static final Identifier ICON_REALMS = tex("mainmenu/icon_realms.png");
	public static final Identifier ICON_OPTIONS = tex("mainmenu/icon_options.png");
	public static final Identifier ICON_ALT = tex("mainmenu/icon_alt.png");
	public static final Identifier ICON_SHADOW = tex("mainmenu/icon_shadow.png");
	public static final Identifier CHECK = tex("widget/check.png");
	public static final Identifier ACTIVE = tex("widget/active.png");
	public static final Identifier XMARK = tex("widget/xmark.png");
	public static final Identifier SCROLLBAR_TOP = tex("widget/scrollbar_top.png");
	public static final Identifier SCROLLBAR_BOTTOM = tex("widget/scrollbar_bottom.png");
	public static final Identifier OPTIONS = tex("widget/options.png");
	public static final Identifier MUSIC_BG = tex("music/bg.png");
	public static final Identifier MUSIC_ARTWORK = tex("music/artwork.png");
	public static final Identifier MUSIC_PLAY = tex("music/play.png");
	public static final Identifier MUSIC_PAUSE = tex("music/pause.png");
	public static final Identifier MUSIC_FORWARDS = tex("music/forwards.png");
	public static final Identifier MUSIC_BACKWARDS = tex("music/backwards.png");
	public static final Identifier MUSIC_REPEAT = tex("music/repeat.png");
	public static final Identifier CIRCLE_MASK = tex("widget/circle_mask.png");
	public static final Identifier ROUNDED_MASK = tex("widget/rounded_mask.png");
	public static final Identifier SHADOW_CORNER_1 = tex("shadow/corner1.png");
	public static final Identifier SHADOW_CORNER_2 = tex("shadow/corner2.png");
	public static final Identifier SHADOW_CORNER_3 = tex("shadow/corner3.png");
	public static final Identifier SHADOW_CORNER_4 = tex("shadow/corner4.png");
	public static final Identifier SHADOW_LEFT = tex("shadow/left.png");
	public static final Identifier SHADOW_RIGHT = tex("shadow/right.png");
	public static final Identifier SHADOW_TOP = tex("shadow/top.png");
	public static final Identifier SHADOW_BOTTOM = tex("shadow/bottom.png");

	private static Identifier tex(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "textures/ui/" + path);
	}

	public static float screenScale(Minecraft minecraft) {
		Window window = minecraft.getWindow();
		if (window.getScreenWidth() <= 0) {
			return 1.0F;
		}
		float scale = (float) window.getGuiScaledWidth() / (float) window.getScreenWidth();
		return scale <= 0.0F ? 1.0F : scale;
	}

	public static int designWidth(Minecraft minecraft) {
		return minecraft.getWindow().getScreenWidth();
	}

	public static int designHeight(Minecraft minecraft) {
		return minecraft.getWindow().getScreenHeight();
	}

	/** Convert a GUI-scaled mouse coordinate to the Sigma design space. */
	public static float toDesignX(Minecraft minecraft, double guiX) {
		return (float) (guiX / screenScale(minecraft));
	}

	public static float toDesignY(Minecraft minecraft, double guiY) {
		return (float) (guiY / screenScale(minecraft));
	}

	public static int rgb(int color) {
		return color & 0xFFFFFF;
	}

	public static float alpha(int color) {
		return ((color >>> 24) & 0xFF) / 255.0F;
	}

	public static int applyAlpha(int color, float alpha) {
		float clamped = Math.max(0.0F, Math.min(1.0F, alpha));
		return ((int) (clamped * 255.0F) << 24) | (color & 0xFFFFFF);
	}

	public static int shiftTowardsOther(int color, int color2, float shift) {
		int a1 = color >>> 24 & 0xFF;
		int r1 = color >>> 16 & 0xFF;
		int g1 = color >>> 8 & 0xFF;
		int b1 = color & 0xFF;
		int a2 = color2 >>> 24 & 0xFF;
		int r2 = color2 >>> 16 & 0xFF;
		int g2 = color2 >>> 8 & 0xFF;
		int b2 = color2 & 0xFF;
		float factor = 1.0F - shift;
		float a = a1 * shift + a2 * factor;
		float r = r1 * shift + r2 * factor;
		float g = g1 * shift + g2 * factor;
		float b = b1 * shift + b2 * factor;
		return (clampByte(a) << 24) | (clampByte(r) << 16) | (clampByte(g) << 8) | clampByte(b);
	}

	private static int clampByte(float value) {
		return Math.max(0, Math.min(255, (int) value));
	}

	public static int adjustTowardsWhite(int color, float amount) {
		int a = color >>> 24 & 0xFF;
		int r = color >>> 16 & 0xFF;
		int g = color >>> 8 & 0xFF;
		int b = color & 0xFF;
		r = (int) (r + (255 - r) * amount);
		g = (int) (g + (255 - g) * amount);
		b = (int) (b + (255 - b) * amount);
		return (a << 24) | (clampByte(r) << 16) | (clampByte(g) << 8) | clampByte(b);
	}

	public static int multiplyRgb(int color, float factor) {
		int a = color >>> 24 & 0xFF;
		int r = clampByte((color >>> 16 & 0xFF) * factor);
		int g = clampByte((color >>> 8 & 0xFF) * factor);
		int b = clampByte((color & 0xFF) * factor);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	public static float lerp(float from, float to, float amount) {
		return from + (to - from) * amount;
	}

	/** Draw a full texture stretched into the target rectangle. */
	public static void blit(GuiGraphicsExtractor graphics, Identifier texture, float x, float y, float width, float height, int color) {
		if (width <= 0.0F || height <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		int x1 = Math.round(x + width);
		int y1 = Math.round(y + height);
		graphics.blit(GuiPipeline.TEXTURED, texture, x0, y0, 0.0F, 0.0F, x1 - x0, y1 - y0, 1, 1, 1, 1, color);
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

	/** Endpoint based rectangle; kept for call sites ported from Sigma's two-point overload. */
	public static void rectBetween(GuiGraphicsExtractor graphics, float x0, float y0, float x1, float y1, int color) {
		rect(graphics, x0, y0, x1 - x0, y1 - y0, color);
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

	/**
	 * Filled rounded rectangle built from the same interior bands and quarter
	 * circles Sigma's six-argument drawRoundedRect uses.
	 */
	public static void roundRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height,
			float radius, int color) {
		if (width <= 0.0F || height <= 0.0F) {
			return;
		}
		float r = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
		if (r < 0.5F) {
			rect(graphics, x, y, width, height, color);
			return;
		}
		// Interior and top/bottom bands.
		rect(graphics, x, y + r, width, height - 2.0F * r, color);
		rect(graphics, x + r, y, width - 2.0F * r, r, color);
		rect(graphics, x + r, y + height - r, width - 2.0F * r, r, color);
		// Four quarter circles.
		cornerCircle(graphics, x, y, r, color);
		cornerCircle(graphics, x + width - 2.0F * r, y, r, color);
		cornerCircle(graphics, x, y + height - 2.0F * r, r, color);
		cornerCircle(graphics, x + width - 2.0F * r, y + height - 2.0F * r, r, color);
	}

	private static void cornerCircle(GuiGraphicsExtractor graphics, float x, float y, float radius, int color) {
		scissor(graphics, x, y, x + radius * 2.0F, y + radius * 2.0F);
		circle(graphics, x + radius, y + radius, radius, color);
		graphics.disableScissor();
	}

	public static void roundRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int color) {
		rect(graphics, x, y, width, height, color);
	}

	/** Filled circle; the radius is a radius, not a diameter. */
	public static void circle(GuiGraphicsExtractor graphics, float centerX, float centerY, float radius, int color) {
		if (radius <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		blit(graphics, CIRCLE_MASK, centerX - radius, centerY - radius, radius * 2.0F, radius * 2.0F, color);
	}

	/** Sigma's six-float drawRoundedRect: a soft outer glow around a rectangle. */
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

	public static void shadowRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height,
			float radius, float opacity) {
		shadowRect(graphics, x, y, width, height, radius, applyAlpha(LIGHT_GREYISH_BLUE, opacity));
	}

	/**
	 * Sigma's method11464: a soft highlight drawn just inside a rectangle by
	 * placing the four shadow edge textures over the region.
	 */
	public static void innerShadow(GuiGraphicsExtractor graphics, float x, float y, float width, float height,
			float radius, int color) {
		if (radius <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		blit(graphics, SHADOW_RIGHT, x, y, radius, height, color);
		blit(graphics, SHADOW_LEFT, x + width - radius, y, radius, height, color);
		blit(graphics, SHADOW_BOTTOM, x, y, width, radius, color);
		blit(graphics, SHADOW_TOP, x, y + height - radius, width, radius, color);
	}

	public static boolean inside(double x, double y, float rx, float ry, float rw, float rh) {
		return x >= rx && y >= ry && x < rx + rw && y < ry + rh;
	}

	public static void pushScaled(GuiGraphicsExtractor graphics, float scale) {
		graphics.pose().pushMatrix();
		graphics.pose().scale(scale, scale);
	}

	public static void popScaled(GuiGraphicsExtractor graphics) {
		graphics.pose().popMatrix();
	}

	/** Draw text rotated around a pivot by an angle in degrees. */
	public static void rotatedText(GuiGraphicsExtractor graphics, Minecraft minecraft, UiFont.Spec font, String text,
			float centerX, float centerY, int color, float degrees) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(centerX, centerY);
		graphics.pose().rotate((float) Math.toRadians(degrees));
		graphics.pose().translate(-centerX, -centerY);
		UiFont.text(graphics, minecraft, font, text, centerX, centerY, color, UiFont.H.CENTER, UiFont.V.CENTER, false);
		graphics.pose().popMatrix();
	}

	/**
	 * Sigma's VerticalScrollBar for a ScrollableContentPanel. {@code height} is the
	 * height of the scroll bar itself (the viewport height minus its 10 px inset).
	 */
	public static void scrollbar(GuiGraphicsExtractor graphics, float x, float y, float width, float height,
			float fade, int viewHeight, int contentHeight, int offset, boolean mouseOver) {
		if (fade <= 0.01F || contentHeight <= 0 || viewHeight <= 0) {
			return;
		}
		float ratio = viewHeight / (float) contentHeight;
		if (ratio >= 1.0F || height <= 0.0F) {
			return;
		}
		int track = applyAlpha(LIGHT_GREYISH_BLUE, 0.45F * fade);
		blit(graphics, SCROLLBAR_TOP, x, y, width, 5.0F, track);
		blit(graphics, SCROLLBAR_BOTTOM, x, y + height - 5.0F, width, 5.0F, track);
		rect(graphics, x, y + 5.0F, width, height - 10.0F, applyAlpha(DEEP_TEAL, 0.2F * fade));

		float thumbHeight = Math.max(20.0F, height * ratio);
		if (thumbHeight >= height) {
			thumbHeight = height;
		}
		int maxScroll = Math.max(1, contentHeight - viewHeight);
		float progress = Math.max(0.0F, Math.min(1.0F, offset / (float) maxScroll));
		float thumbY = y + (height - thumbHeight) * progress;
		float base = mouseOver ? 0.7F : 0.3F;
		float thumbAlpha = base * fade;
		blit(graphics, SCROLLBAR_TOP, x, thumbY, width, 5.0F, applyAlpha(LIGHT_GREYISH_BLUE, thumbAlpha));
		blit(graphics, SCROLLBAR_BOTTOM, x, thumbY + thumbHeight - 5.0F, width, 5.0F,
				applyAlpha(LIGHT_GREYISH_BLUE, thumbAlpha));
		rect(graphics, x, thumbY + 5.0F, width, thumbHeight - 10.0F,
				applyAlpha(DEEP_TEAL, 0.45F * thumbAlpha));
	}
}
