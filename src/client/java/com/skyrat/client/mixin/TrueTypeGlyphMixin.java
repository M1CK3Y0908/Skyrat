package com.skyrat.client.mixin;

import com.mojang.blaze3d.font.GlyphInfo;
import com.skyrat.client.font.SkyRatRoundedGlyph;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Rounds a TrueType glyph advance to a whole atlas pixel. The vanilla font
 * atlas uses nearest-neighbour sampling, so sub-pixel advances make glyphs
 * land between device pixels and alternately drop or double stroke columns.
 * The same alignment is used by ModernUI and SigmaClient's custom font.
 */
@Mixin(targets = "com.mojang.blaze3d.font.TrueTypeGlyphProvider$Glyph")
public abstract class TrueTypeGlyphMixin implements SkyRatRoundedGlyph {
	@Shadow
	@Final
	@Mutable
	private GlyphInfo info;

	@Override
	public void skyrat$roundAdvance(float oversample) {
		if (oversample <= 0.0F) {
			return;
		}
		float advance = this.info.getAdvance();
		this.info = GlyphInfo.simple(Math.round(advance * oversample) / oversample);
	}
}
