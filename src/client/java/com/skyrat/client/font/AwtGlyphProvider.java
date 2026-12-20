package com.skyrat.client.font;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.font.FontRenderContext;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;

import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Java2D/AWT glyph provider for SkyRat's Helvetica fonts.
 *
 * <p>This replaces Minecraft's FreeType TTF provider for the Latin UI fonts.
 * Glyphs are rendered with AWT anti-aliasing and fractional metrics, baked at
 * the requested oversampling, and then drawn with linear filtering by
 * {@link com.skyrat.client.mixin.FontTextureMixin}. The approach mirrors the
 * outline-font path used by ModernUI while avoiding a native Skia/Arc3D
 * dependency.</p>
 *
 * <p>Only the actual glyphs used by the UI are rasterized; metrics are computed
 * lazily and cached per provider. CJK and other missing glyphs fall through to
 * the existing HarmonyOS TrueType fallback.</p>
 */
public final class AwtGlyphProvider implements GlyphProvider {
	private static final FontRenderContext METRICS = new FontRenderContext(null, true, true);
	private static final Map<Identifier, java.awt.Font> BASE_FONTS = new ConcurrentHashMap<>();
	private static final Map<Identifier, IntSet> SUPPORTED = new ConcurrentHashMap<>();

	private final java.awt.Font font;
	private final float oversample;
	private final IntSet supported;
	private final Map<Integer, UnbakedGlyph> glyphs = new HashMap<>();

	private AwtGlyphProvider(Identifier location, java.awt.Font font, float oversample, String skip) {
		this.font = font;
		this.oversample = oversample;

		IntSet all = SUPPORTED.computeIfAbsent(location, key -> {
			IntOpenHashSet set = new IntOpenHashSet();
			for (int cp = 0x20; cp <= 0xFFFF; cp++) {
				if (font.canDisplay(cp)) {
					set.add(cp);
				}
			}
			return set;
		});

		if (skip != null && !skip.isEmpty()) {
			IntOpenHashSet filtered = new IntOpenHashSet(all);
			skip.codePoints().forEach(filtered::remove);
			this.supported = filtered;
		} else {
			this.supported = all;
		}
	}

	public static GlyphProvider load(ResourceManager manager, Identifier location, float size, float oversample, String skip)
			throws IOException {
		java.awt.Font base = BASE_FONTS.get(location);
		if (base == null) {
			try (InputStream in = manager.open(location.withPrefix("font/"))) {
				base = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, in);
			} catch (java.awt.FontFormatException e) {
				throw new IOException("Invalid TrueType font " + location, e);
			}
			BASE_FONTS.putIfAbsent(location, base);
			base = BASE_FONTS.get(location);
		}
		return new AwtGlyphProvider(location, base.deriveFont(size * oversample), oversample, skip);
	}

	@Override
	public UnbakedGlyph getGlyph(int codepoint) {
		if (!this.supported.contains(codepoint)) {
			return null;
		}
		synchronized (this.glyphs) {
			return this.glyphs.computeIfAbsent(codepoint, this::createGlyph);
		}
	}

	private UnbakedGlyph createGlyph(int codepoint) {
		String text = new String(Character.toChars(codepoint));
		java.awt.font.GlyphVector vector = this.font.createGlyphVector(METRICS, text);
		float advance = (float) vector.getGlyphPosition(vector.getNumGlyphs()).getX();
		return new AwtGlyph(codepoint, advance / this.oversample);
	}

	@Override
	public IntSet getSupportedGlyphs() {
		return this.supported;
	}

	private final class AwtGlyph implements UnbakedGlyph {
		private final int codepoint;
		private final GlyphInfo info;

		private AwtGlyph(int codepoint, float advance) {
			this.codepoint = codepoint;
			this.info = GlyphInfo.simple(advance);
		}

		@Override
		public GlyphInfo info() {
			return this.info;
		}

		@Override
		public BakedGlyph bake(UnbakedGlyph.Stitcher stitcher) {
			String text = new String(Character.toChars(this.codepoint));
			java.awt.font.GlyphVector vector = AwtGlyphProvider.this.font.createGlyphVector(METRICS, text);
			Rectangle2D bounds = null;
			for (int i = 0; i < vector.getNumGlyphs(); i++) {
				Shape outline = vector.getGlyphOutline(i);
				Rectangle2D part = outline.getBounds2D();
				if (part.isEmpty()) {
					continue;
				}
				if (bounds == null) {
					bounds = part;
				} else {
					bounds.add(part);
				}
			}
			if (bounds == null) {
				return new EmptyGlyph(this.info.getAdvance()).bake(stitcher);
			}

			int left = (int) Math.floor(bounds.getMinX()) - 1;
			int top = (int) Math.floor(bounds.getMinY()) - 1;
			int width = Math.max(1, (int) Math.ceil(bounds.getMaxX()) - left + 1);
			int height = Math.max(1, (int) Math.ceil(bounds.getMaxY()) - top + 1);
			float oversample = AwtGlyphProvider.this.oversample;
			float bearingLeft = left / oversample;
			float bearingTop = -top / oversample;

			GlyphBitmap bitmap = new GlyphBitmap() {
				@Override
				public int getPixelWidth() {
					return width;
				}

				@Override
				public int getPixelHeight() {
					return height;
				}

				@Override
				public float getOversample() {
					return oversample;
				}

				@Override
				public float getBearingLeft() {
					return bearingLeft;
				}

				@Override
				public float getBearingTop() {
					return bearingTop;
				}

				@Override
				public void upload(int x, int y, GpuTexture texture) {
					BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
					Graphics2D graphics = image.createGraphics();
					try {
						graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
						graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
						graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
						graphics.setFont(AwtGlyphProvider.this.font);
						graphics.setColor(java.awt.Color.WHITE);
						graphics.drawGlyphVector(vector, -left, -top);
					} finally {
						graphics.dispose();
					}

					try (NativeImage nativeImage = new NativeImage(NativeImage.Format.LUMINANCE, width, height, true)) {
						ByteBuffer pixels = nativeImage.getPixelBytes();
						int[] argb = image.getRGB(0, 0, width, height, null, 0, width);
						for (int i = 0; i < argb.length; i++) {
							pixels.put(i, (byte) (argb[i] >>> 24));
						}
						nativeImage.writeToGpuTexture(
								RenderSystem.getDevice().createCommandEncoder(), texture, 0, 0, x, y);
					}
				}

				@Override
				public boolean isColored() {
					return false;
				}
			};
			return stitcher.stitch(this.info, bitmap);
		}
	}
}
