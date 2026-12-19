package com.skyrat.client.mixin;

/**
 * Implemented at runtime by {@code TrueTypeGlyphProvider.Glyph} through
 * {@link TrueTypeGlyphMixin}. It allows the provider to replace a glyph's
 * fractional advance with a whole-atlas-pixel advance.
 */
public interface SkyRatRoundedGlyph {
	void skyrat$roundAdvance(float oversample);
}
