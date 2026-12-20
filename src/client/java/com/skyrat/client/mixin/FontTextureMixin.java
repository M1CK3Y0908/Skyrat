package com.skyrat.client.mixin;

import com.mojang.renderpearl.api.textures.FilterMode;

import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.resources.Identifier;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * SkyRat's ModernUI-style text path uses linear filtering for the SkyRat
 * Jello font atlases and for the global {@code minecraft:default} font.
 * Other Minecraft font sets keep the vanilla nearest-neighbour sampler. The
 * Helvetica providers are rasterized with Java2D/AWT at an oversampled size so
 * linear minification has real coverage gradients to interpolate.
 */
@Mixin(FontTexture.class)
public abstract class FontTextureMixin {
	@Shadow
	@Final
	private Identifier textureId;

	@ModifyArg(
			method = "<init>",
			at = @At(
					value = "INVOKE",
					target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"
			),
			index = 0)
	private FilterMode skyrat$useLinearFilteringForJelloFonts(FilterMode original) {
		Identifier id = this.textureId;
		if (id == null) {
			return original;
		}
		boolean modernUiFont = id.getNamespace().equals("skyrat")
				|| (id.getNamespace().equals("minecraft") && id.getPath().startsWith("default/"));
		return modernUiFont ? FilterMode.LINEAR : original;
	}
}
