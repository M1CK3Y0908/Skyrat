package com.mentalfrostbyte.jello.migration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The legacy Sigma GUI is a retained-mode hierarchy whose {@code draw(float)}
 * methods do not receive a graphics object. Rendering helpers therefore obtain
 * the current 26.4 extractor from this thread-local context while a Sigma host
 * screen (or the HUD hook) is extracting render state.
 */
public final class SigmaRenderContext {
	public record State(GuiGraphicsExtractor graphics, Minecraft minecraft) {
	}

	private static final ThreadLocal<State> CURRENT = new ThreadLocal<>();

	private SigmaRenderContext() {
	}

	public static void enter(GuiGraphicsExtractor graphics) {
		if (graphics == null) {
			CURRENT.remove();
			return;
		}
		CURRENT.set(new State(graphics, Minecraft.getInstance()));
	}

	public static void leave() {
		CURRENT.remove();
	}

	public static State current() {
		return CURRENT.get();
	}

	public static boolean active() {
		return CURRENT.get() != null;
	}

	public static GuiGraphicsExtractor graphics() {
		State state = CURRENT.get();
		if (state == null || state.graphics() == null) {
			throw new IllegalStateException("No Sigma render context is active");
		}
		return state.graphics();
	}

	public static GuiGraphicsExtractor graphicsOrNull() {
		State state = CURRENT.get();
		return state == null ? null : state.graphics();
	}

	public static Minecraft minecraft() {
		State state = CURRENT.get();
		return state != null && state.minecraft() != null ? state.minecraft() : Minecraft.getInstance();
	}
}
