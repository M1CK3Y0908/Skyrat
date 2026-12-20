package com.skyrat.client.mixin;

import java.io.IOException;

import com.mojang.blaze3d.font.GlyphProvider;
import com.skyrat.client.font.AwtGlyphProvider;

import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces Minecraft's FreeType glyph rasterizer with the Java2D/AWT provider
 * for the Helvetica fonts used by the ModernUI-style SkyRat text path. The
 * HarmonyOS CJK fallback keeps using Minecraft's TrueType provider.
 */
@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class TrueTypeGlyphProviderDefinitionMixin {
	private static final Logger LOGGER = LoggerFactory.getLogger("skyrat");

	@Inject(method = "load", at = @At("HEAD"), cancellable = true)
	private void skyrat$useAwtGlyphs(ResourceManager resourceManager, CallbackInfoReturnable<GlyphProvider> callback) {
		TrueTypeGlyphProviderDefinition self = (TrueTypeGlyphProviderDefinition) (Object) this;
		if (!self.location().getNamespace().equals("skyrat")
				|| !self.location().getPath().contains("helvetica")) {
			return;
		}
		try {
			callback.setReturnValue(
					AwtGlyphProvider.load(resourceManager, self.location(), self.size(), self.oversample(), self.skip()));
			LOGGER.info("Using ModernUI-style AWT glyphs for {}", self.location());
		} catch (IOException e) {
			LOGGER.warn("Falling back to Minecraft TrueType provider for {}", self.location(), e);
		}
	}
}
