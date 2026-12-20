package com.mentalfrostbyte.jello.util.client.render;

import com.mentalfrostbyte.jello.migration.SigmaFonts;
import org.newdawn.slick.TrueTypeFont;

import java.util.List;
import java.util.Locale;

/**
 * Migrated font registry for the legacy Sigma GUI. The original loaded TTFs
 * through Slick/AWT with a list of fixed sizes. The migrated registry keeps the
 * old field names and sizes, backed by the Slick/AWT glyph atlases in
 * {@code assets/minecraft/sigma/font/atlas} (see
 * {@code tools/font-atlas/FontAtlasGenerator.java}).
 */
public class ResourceRegistry {
	// These lists must be initialised before the public font fields below,
	// because the field initialisers call specFor()/nearest().
	private static final List<SigmaFonts.Spec> LIGHT = List.of(SigmaFonts.JELLO_LIGHT_12,
			SigmaFonts.JELLO_LIGHT_14, SigmaFonts.JELLO_LIGHT_18, SigmaFonts.JELLO_LIGHT_20,
			SigmaFonts.JELLO_LIGHT_24, SigmaFonts.JELLO_LIGHT_25, SigmaFonts.JELLO_LIGHT_28,
			SigmaFonts.JELLO_LIGHT_36, SigmaFonts.JELLO_LIGHT_40, SigmaFonts.JELLO_LIGHT_50);
	private static final List<SigmaFonts.Spec> MEDIUM = List.of(SigmaFonts.JELLO_MEDIUM_14,
			SigmaFonts.JELLO_MEDIUM_20, SigmaFonts.JELLO_MEDIUM_25, SigmaFonts.JELLO_MEDIUM_28,
			SigmaFonts.JELLO_MEDIUM_40, SigmaFonts.JELLO_MEDIUM_50);
	private static final List<SigmaFonts.Spec> SF_REGULAR = List.of(SigmaFonts.SF_REGULAR_12,
			SigmaFonts.SF_REGULAR_15, SigmaFonts.SF_REGULAR_17, SigmaFonts.SF_REGULAR_20,
			SigmaFonts.SF_REGULAR_25, SigmaFonts.SF_REGULAR_28, SigmaFonts.SF_REGULAR_40);
	private static final List<SigmaFonts.Spec> SF_BOLD = List.of(SigmaFonts.SF_BOLD_14, SigmaFonts.SF_BOLD_16,
			SigmaFonts.SF_BOLD_18, SigmaFonts.SF_BOLD_22);
	private static final List<SigmaFonts.Spec> REGULAR = List.of(SigmaFonts.REGULAR_20, SigmaFonts.REGULAR_40);

	public static final TrueTypeFont JelloLightFont12 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 12.0F);
	public static final TrueTypeFont JelloLightFont14 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 14.0F);
	public static final TrueTypeFont JelloLightFont18 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 18.0F);
	public static final TrueTypeFont JelloLightFont20 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 20.0F);
	public static final TrueTypeFont JelloLightFont25 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 25.0F);
	public static final TrueTypeFont JelloLightFont40 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 40.0F);
	public static final TrueTypeFont JelloLightFont50 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 50.0F);
	public static final TrueTypeFont JelloLightFont28 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 28.0F);
	public static final TrueTypeFont JelloLightFont24 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 24.0F);
	public static final TrueTypeFont JelloLightFont36 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue-light.ttf", 0, 36.0F);
	public static final TrueTypeFont RegularFont20 = getFont("com/mentalfrostbyte/gui/resources/font/regular.ttf", 0,
			20.0F);
	public static final TrueTypeFont RegularFont40 = getFont("com/mentalfrostbyte/gui/resources/font/regular.ttf", 0,
			40.0F);
	public static final TrueTypeFont JelloMediumFont14 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue medium.ttf", 0, 14.0F);
	public static final TrueTypeFont JelloMediumFont20 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue medium.ttf", 0, 20.0F);
	public static final TrueTypeFont JelloMediumFont25 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue medium.ttf", 0, 25.0F);
	public static final TrueTypeFont JelloMediumFont28 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue medium.ttf", 0, 28.0F);
	public static final TrueTypeFont JelloMediumFont40 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue medium.ttf", 0, 40.0F);
	public static final TrueTypeFont JelloMediumFont50 = getFont(
			"com/mentalfrostbyte/gui/resources/font/helvetica-neue medium.ttf", 0, 50.0F);
	public static final TrueTypeFont LyricsFont = new TrueTypeFont(SigmaFonts.HARMONY_MEDIUM_18);
	public static final TrueTypeFont JelloLightFont18_1 = new TrueTypeFont(SigmaFonts.JELLO_LIGHT_18_GLOW);
	public static final TrueTypeFont JelloMediumFont20_1 = new TrueTypeFont(SigmaFonts.JELLO_MEDIUM_20_GLOW);

	public static TrueTypeFont getFont2(String fontPath, int style, float size) {
		// The old getFont2 constructed TrueTypeFont(font, (int) size), which
		// produced a padded, blurred glyph atlas for Sigma's text shadows.
		SigmaFonts.Spec base = specFor(fontPath, size);
		if (base == SigmaFonts.JELLO_LIGHT_18) {
			return new TrueTypeFont(SigmaFonts.JELLO_LIGHT_18_GLOW);
		}
		if (base == SigmaFonts.JELLO_MEDIUM_20) {
			return new TrueTypeFont(SigmaFonts.JELLO_MEDIUM_20_GLOW);
		}
		return new TrueTypeFont(base);
	}

	public static TrueTypeFont getFont(String fontPath, int style, float size) {
		return new TrueTypeFont(specFor(fontPath, size));
	}

	private static SigmaFonts.Spec specFor(String fontPath, float size) {
		String path = fontPath == null ? "" : fontPath.toLowerCase(Locale.ROOT);
		if (path.contains("helvetica") && (path.contains("medium") || path.contains("bold"))) {
			return nearest(MEDIUM, size);
		}
		if (path.contains("helvetica")) {
			return nearest(LIGHT, size);
		}
		if (path.contains("sf-ui-display-regular")) {
			return nearest(SF_REGULAR, size);
		}
		if (path.contains("sf-ui-display-bold")) {
			return nearest(SF_BOLD, size);
		}
		if (path.contains("sf-ui-display-medium")) {
			return SigmaFonts.SF_MEDIUM_17;
		}
		if (path.contains("harmony")) {
			return SigmaFonts.HARMONY_MEDIUM_18;
		}
		if (path.contains("regular.ttf")) {
			return nearest(REGULAR, size);
		}
		return nearest(LIGHT, size);
	}

	private static SigmaFonts.Spec nearest(List<SigmaFonts.Spec> candidates, float size) {
		SigmaFonts.Spec best = candidates.get(0);
		float bestDistance = Math.abs(best.fontSize() - size);
		for (SigmaFonts.Spec candidate : candidates) {
			float distance = Math.abs(candidate.fontSize() - size);
			if (distance < bestDistance) {
				best = candidate;
				bestDistance = distance;
			}
		}
		return best;
	}
}
