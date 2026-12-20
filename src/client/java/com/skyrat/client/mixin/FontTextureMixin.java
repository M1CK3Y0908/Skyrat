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
 * SigmaClient's Jello UI uses Slick {@code TrueTypeFont}s whose textures are
 * sampled with {@code GL_LINEAR}. SkyRat's Jello font atlases therefore use
 * linear filtering too, while all other Minecraft font atlases (including the
 * global {@code minecraft:default} font) keep the vanilla nearest-neighbour
 * sampler. The Jello providers are baked with 2x supersampling so the linear
 * minification has real coverage gradients to interpolate instead of jagged
 * 1:1 edges.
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
		if (id != null && id.getNamespace().equals("skyrat")) {
			return FilterMode.LINEAR;
		}
		return original;
	}
}
