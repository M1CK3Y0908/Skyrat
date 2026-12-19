package com.skyrat.client.mixin;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;
import com.skyrat.client.font.SkyRatFontResolution;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.gui.font.providers.GlyphProviderDefinition;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Re-bakes the SkyRat providers of the global {@code minecraft:default} font at
 * the current GUI scale. The Minecraft font atlas is sampled with
 * nearest-neighbour filtering, so a glyph rendered above or below the actual
 * GUI pixel density is either minified with dropped strokes or magnified with
 * blocky edges. Jello's UI fonts are pose-scaled to one physical pixel per
 * design pixel and keep a fixed oversample instead.
 */
@Mixin(FontManager.class)
public abstract class FontManagerMixin {
	private static final Logger LOGGER = LoggerFactory.getLogger("skyrat");

	@SuppressWarnings("unchecked")
	@Inject(method = "loadResourceStack", at = @At("RETURN"), cancellable = true)
	private static void skyrat$bakeDefaultFontAtGuiScale(
			List<Resource> resourceStack,
			Identifier fontName,
			CallbackInfoReturnable<List<Pair<?, GlyphProviderDefinition.Conditional>>> callback) {
		if (!fontName.equals(Minecraft.DEFAULT_FONT)) {
			return;
		}

		int guiScale = SkyRatFontResolution.currentGuiScale();
		List<Pair<?, GlyphProviderDefinition.Conditional>> original =
				(List<Pair<?, GlyphProviderDefinition.Conditional>>) (List<?>) callback.getReturnValue();
		List<Pair<?, GlyphProviderDefinition.Conditional>> adjusted = null;

		for (int i = 0; i < original.size(); i++) {
			Pair<?, GlyphProviderDefinition.Conditional> entry = original.get(i);
			GlyphProviderDefinition definition = entry.getSecond().definition();
			if (definition instanceof TrueTypeGlyphProviderDefinition ttf
					&& ttf.location().getNamespace().equals("skyrat")) {
				if (adjusted == null) {
					adjusted = new ArrayList<>(original);
				}
				TrueTypeGlyphProviderDefinition rebaked = new TrueTypeGlyphProviderDefinition(
						ttf.location(), ttf.size(), (float) guiScale, ttf.shift(), ttf.skip());
				adjusted.set(i, Pair.of(entry.getFirst(),
						new GlyphProviderDefinition.Conditional(rebaked, entry.getSecond().filter())));
			}
		}

		if (adjusted != null) {
			callback.setReturnValue(adjusted);
			SkyRatFontResolution.markDefaultFontLoaded(guiScale);
			LOGGER.info("Baking the global SkyRat font at GUI scale {} (oversample {})", guiScale, guiScale);
		}
	}
}
