package com.skyrat.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * SigmaClient's BrainFreezeOverlay. When the BrainFreeze GUI module is enabled,
 * the ClickGUI spawns snow particles in the GUI-scaled coordinate space and
 * draws each at double size over the full window, below the category panels.
 */
public final class SkyRatBrainFreezeOverlay {
	private final Minecraft mc = Minecraft.getInstance();
	private final Random random = new Random();
	private final List<Particle> particles = new ArrayList<>();
	private final HorizontalDrift drift = new HorizontalDrift(this.random);

	public void render(GuiGraphicsExtractor graphics, float alpha) {
		int scaledWidth = this.mc.getWindow().getGuiScaledWidth();
		int scaledHeight = this.mc.getWindow().getGuiScaledHeight();
		if (scaledWidth <= 0 || scaledHeight <= 0) {
			return;
		}

		int targetCount = scaledWidth / 2;
		boolean changed = false;
		while (this.particles.size() < targetCount) {
			this.particles.add(new Particle(this.random, scaledWidth, scaledHeight));
			changed = true;
		}
		while (this.particles.size() > targetCount) {
			this.particles.remove(0);
			changed = true;
		}
		if (changed) {
			for (Particle particle : this.particles) {
				particle.initialX = this.random.nextInt(scaledWidth);
				particle.y = this.random.nextInt(scaledHeight);
			}
		}

		this.drift.update();
		float currentValue = this.drift.getValue();
		for (Particle particle : this.particles) {
			particle.initialX += currentValue + particle.direction;
			particle.y += particle.movementSpeed;
			if (particle.initialX < 0.0F) {
				particle.initialX = scaledWidth;
			} else if (particle.initialX > scaledWidth) {
				particle.initialX = 0.0F;
			}
			if (particle.y < 0.0F) {
				particle.y = scaledHeight;
			} else if (particle.y > scaledHeight) {
				particle.y = 0.0F;
			}
			Ui.circle(graphics, particle.initialX * 2.0F, particle.y * 2.0F, particle.size,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha * 0.7F));
		}
	}

	private static final class Particle {
		private float initialX;
		private float y;
		private final float size;
		private final float movementSpeed;
		private final float direction;

		private Particle(Random random, int width, int height) {
			this.initialX = random.nextInt(width);
			this.y = random.nextInt(height);
			this.size = random.nextInt(2) + 1 + random.nextFloat();
			this.movementSpeed = random.nextFloat();
			this.direction = random.nextBoolean() ? -random.nextFloat() / 2.0F : random.nextFloat() / 2.0F;
		}
	}

	/** Approximates Sigma's AnimationManager: a slowly changing horizontal wind. */
	private static final class HorizontalDrift {
		private final Random random;
		private float currentValue;
		private float targetValue = -1.0F;
		private boolean animating;
		private long nextInterval;
		private long targetChangedAt;

		private HorizontalDrift(Random random) {
			this.random = random;
			this.currentValue = random.nextFloat();
			this.nextInterval = 8000L + random.nextInt(2000);
			this.targetChangedAt = System.currentTimeMillis();
		}

		private void update() {
			long now = System.currentTimeMillis();
			if (now - this.targetChangedAt > this.nextInterval) {
				this.nextInterval = 8000L + this.random.nextInt(2000);
				this.targetValue = this.random.nextFloat() + 0.75F;
				if (this.random.nextBoolean()) {
					this.targetValue = -this.targetValue;
				}
				this.animating = true;
				this.targetChangedAt = now;
			}
			if (!this.animating || this.targetValue == -1.0F) {
				return;
			}
			if (this.targetValue > this.currentValue) {
				this.currentValue += 0.02F;
				if (this.currentValue >= this.targetValue) {
					this.currentValue = this.targetValue;
					this.animating = false;
					this.targetValue = -1.0F;
				}
			} else {
				this.currentValue -= 0.02F;
				if (this.currentValue <= this.targetValue) {
					this.currentValue = this.targetValue;
					this.animating = false;
					this.targetValue = -1.0F;
				}
			}
		}

		private float getValue() {
			return this.currentValue;
		}
	}
}
