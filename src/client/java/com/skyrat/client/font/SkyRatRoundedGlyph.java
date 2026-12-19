package com.skyrat.client.font;

/**
 * Implemented at runtime by {@code TrueTypeGlyphProvider.Glyph} through
 * {@code com.skyrat.client.mixin.TrueTypeGlyphMixin}. It allows the provider to
 * replace a glyph's fractional advance with a whole-atlas-pixel advance.
 */
public interface SkyRatRoundedGlyph {
	void skyrat$roundAdvance(float oversample);
}
