package org.newdawn.slick;

/**
 * Minimal compatibility version of Slick's Color used by the legacy Sigma
 * source. Colours are kept as 0..1 floats, matching Slick's public fields.
 */
public class Color {
	public static final Color white = new Color(1.0F, 1.0F, 1.0F, 1.0F);
	public static final Color black = new Color(0.0F, 0.0F, 0.0F, 1.0F);
	public static final Color red = new Color(1.0F, 0.0F, 0.0F, 1.0F);
	public static final Color green = new Color(0.0F, 1.0F, 0.0F, 1.0F);
	public static final Color blue = new Color(0.0F, 0.0F, 1.0F, 1.0F);
	public static final Color yellow = new Color(1.0F, 1.0F, 0.0F, 1.0F);
	public static final Color darkGray = new Color(0.25F, 0.25F, 0.25F, 1.0F);
	public static final Color gray = new Color(0.5F, 0.5F, 0.5F, 1.0F);
	public static final Color lightGray = new Color(0.75F, 0.75F, 0.75F, 1.0F);

	public float r;
	public float g;
	public float b;
	public float a;

	public Color(float r, float g, float b, float a) {
		this.r = r;
		this.g = g;
		this.b = b;
		this.a = a;
	}

	public Color(float r, float g, float b) {
		this(r, g, b, 1.0F);
	}

	public Color(int r, int g, int b, int a) {
		this(r / 255.0F, g / 255.0F, b / 255.0F, a / 255.0F);
	}

	public Color(int argb) {
		this((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >> 24) & 0xFF);
	}

	public Color(Color other) {
		this(other.r, other.g, other.b, other.a);
	}

	public int getRed() {
		return Math.round(this.r * 255.0F);
	}

	public int getGreen() {
		return Math.round(this.g * 255.0F);
	}

	public int getBlue() {
		return Math.round(this.b * 255.0F);
	}

	public int getAlpha() {
		return Math.round(this.a * 255.0F);
	}

	public int getRedByte() {
		return this.getRed();
	}

	public int getGreenByte() {
		return this.getGreen();
	}

	public int getBlueByte() {
		return this.getBlue();
	}

	public int getAlphaByte() {
		return this.getAlpha();
	}

	public int toARGB() {
		return (this.getAlpha() << 24) | (this.getRed() << 16) | (this.getGreen() << 8) | this.getBlue();
	}

	public Color copy() {
		return new Color(this.r, this.g, this.b, this.a);
	}
}
