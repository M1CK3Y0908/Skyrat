package com.skyrat.client.mixin;

import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import com.skyrat.client.font.SkyRatRoundedGlyph;

import net.minecraft.client.gui.font.glyphs.EmptyGlyph;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies device-pixel advance alignment to every glyph produced by the
 * vanilla TrueType provider, including whitespace-only glyphs.
 */
@Mixin(TrueTypeGlyphProvider.class)
public abstract class TrueTypeGlyphProviderMixin {
	@Shadow
	@Final
	private float oversample;

	@Inject(method = "loadGlyph", at = @At("RETURN"), cancellable = true)
	private void skyrat$alignGlyphAdvances(CallbackInfoReturnable<UnbakedGlyph> callback) {
		UnbakedGlyph glyph = callback.getReturnValue();
		if (glyph instanceof SkyRatRoundedGlyph rounded) {
			rounded.skyrat$roundAdvance(this.oversample);
		} else if (glyph instanceof EmptyGlyph) {
			float advance = glyph.info().getAdvance();
			callback.setReturnValue(new EmptyGlyph(Math.round(advance * this.oversample) / this.oversample));
		}
	}
}
