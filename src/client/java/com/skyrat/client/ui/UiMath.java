package com.skyrat.client.ui;

/** Small mathematical helpers ported from Sigma's easing and interpolation utilities. */
public final class UiMath {
	private UiMath() {
	}

	public static float easeOutCubic(float progress) {
		float t = Math.max(0.0F, Math.min(1.0F, progress));
		return (t - 1.0F) * (t - 1.0F) * (t - 1.0F) + 1.0F;
	}

	public static float easeInCubic(float progress) {
		float t = Math.max(0.0F, Math.min(1.0F, progress));
		return t * t * t;
	}

	public static float easeOutQuad(float progress) {
		float t = Math.max(0.0F, Math.min(1.0F, progress));
		return -t * (t - 2.0F);
	}

	public static float easeOutBack(float progress) {
		float t = Math.max(0.0F, Math.min(1.0F, progress));
		float s = 1.70158F;
		float ratio = t - 1.0F;
		return ratio * ratio * ((s + 1.0F) * ratio + s) + 1.0F;
	}

	/**
	 * The cubic spline used by SmoothInterpolator.interpolate(t, x1, y1, x2, y2):
	 * a cubic Bezier through the control points (0,0), (x1,y1), (x2,y2), (1,1),
	 * sampled at 1/180 steps and evaluated at x = t.
	 */
	public static float smoothInterpolate(float t, float x1, float y1, float x2, float y2) {
		if (t <= 0.0F) {
			return 0.0F;
		}
		if (t >= 1.0F) {
			return 1.0F;
		}
		float[] px = {0.0F, x1, x2, 1.0F};
		float[] py = {0.0F, y1, y2, 1.0F};
		float step = 0.0055555557F;
		float previousX = 0.0F;
		float previousY = 0.0F;
		float sampleX = 0.0F;
		float sampleY = 0.0F;
		for (float s = 0.0F; s < 1.0F; s += step) {
			float o = 1.0F - s;
			sampleX = px[0] * o * o * o + 3.0F * px[1] * s * o * o + 3.0F * px[2] * s * s * o + px[3] * s * s * s;
			sampleY = py[0] * o * o * o + 3.0F * py[1] * s * o * o + 3.0F * py[2] * s * s * o + py[3] * s * s * s;
			if (sampleX > t) {
				break;
			}
			previousX = sampleX;
			previousY = sampleY;
		}
		float deltaX = sampleX - previousX;
		if (Math.abs(deltaX) < 1.0E-6F) {
			return sampleY;
		}
		return previousY + (sampleY - previousY) * ((t - previousX) / deltaX);
	}

	public static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}

	public static int clampInt(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
