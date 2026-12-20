package com.mentalfrostbyte.jello.migration;

import org.joml.Matrix3x2fStack;

/**
 * A small replacement for the legacy fixed-function OpenGL calls that the
 * retired Sigma GUI used for 2D transforms. Matrix operations are forwarded to
 * the current 26.4 render-state extractor pose; colour/blend state calls are
 * intentionally inert because the migrated drawing helpers set colours
 * explicitly on each draw call.
 */
public final class SigmaGl {
	private SigmaGl() {
	}

	private static Matrix3x2fStack pose() {
		return SigmaRenderContext.graphics().pose();
	}

	public static void glPushMatrix() {
		pose().pushMatrix();
	}

	public static void glPopMatrix() {
		pose().popMatrix();
	}

	public static void glTranslatef(float x, float y, float z) {
		pose().translate(x, y);
	}

	public static void glTranslated(double x, double y, double z) {
		pose().translate((float) x, (float) y);
	}

	public static void glScalef(float x, float y, float z) {
		pose().scale(x, y);
	}

	public static void glScaled(double x, double y, double z) {
		pose().scale((float) x, (float) y);
	}

	public static void glRotatef(float degrees, float x, float y, float z) {
		pose().rotate((float) Math.toRadians(degrees));
	}

	public static void glRotated(double degrees, double x, double y, double z) {
		pose().rotate((float) Math.toRadians(degrees));
	}

	public static void glColor4f(float r, float g, float b, float a) {
	}

	public static void glColor3f(float r, float g, float b) {
	}

	public static void glColor4d(double r, double g, double b, double a) {
	}

	public static void glAlphaFunc(int func, float ref) {
	}

	public static void glEnable(int cap) {
	}

	public static void glDisable(int cap) {
	}

	public static void glBlendFunc(int src, int dst) {
	}

	public static void glLineWidth(float width) {
	}

	public static void glPointSize(float size) {
	}
}
