package com.skyrat.client.ui;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.skyrat.client.module.ModuleCatalog;
import com.skyrat.client.module.SkyRatModule;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Port of SigmaClient's Jello KeyStrokes HUD. The geometry, colours, timings
 * and the six keys (W/A/S/D plus the two mouse buttons) follow KeyStrokes.java.
 */
public final class KeystrokesHud implements HudElement {
	private static final int BASE_X = 10;
	private static final int BASE_Y = 99;
	private static final int KEY_WIDTH = 48;
	private static final int KEY_HEIGHT = 48;
	private static final int PADDING = 3;
	private static final int SHADOW = 10;
	private static final int ANIMATION_DURATION = 300;
	private static final int ANIMATION_RADIUS = 0xFFA9A9A9;

	private final List<KeyAnimation> animations = new ArrayList<>();
	private final boolean[] wasDown = new boolean[Keystroke.values().length];
	private final SkyRatModule module;

	public KeystrokesHud() {
		this.module = ModuleCatalog.get().moduleByName("KeyStrokes");
	}

	@Override
	public void update(DeltaTracker deltaTracker) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || graphics == null) {
			return;
		}
		if (this.module == null || !this.module.isEnabled()) {
			this.animations.clear();
			for (int i = 0; i < this.wasDown.length; i++) {
				this.wasDown[i] = false;
			}
			return;
		}
		if (minecraft.gui.hud.isHidden() || minecraft.getDebugOverlay().showDebugScreen()) {
			return;
		}

		Keystroke[] keys = Keystroke.values();
		boolean[] down = new boolean[keys.length];
		for (int i = 0; i < keys.length; i++) {
			down[i] = keys[i].mapping(minecraft).isDown();
			if (!down[i] && this.wasDown[i]) {
				this.animations.add(new KeyAnimation(keys[i]));
			}
			this.wasDown[i] = down[i];
		}

		float scale = Ui.screenScale(minecraft);
		Ui.pushScaled(graphics, scale);

		for (int i = 0; i < keys.length; i++) {
			Keystroke key = keys[i];
			KeyPosition topLeft = key.topLeft();
			int x = BASE_X + topLeft.x;
			int y = BASE_Y + topLeft.y;
			int background = down[i]
					? Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.5F)
					: Ui.applyAlpha(Ui.DEEP_TEAL, 0.5F);
			Ui.rect(graphics, x, y, key.width, key.height, background);
			Ui.shadowRect(graphics, x, y, key.width, key.height, SHADOW, 0.75F);
			String keyName = key.label(minecraft);
			UiFont.text(graphics, minecraft, UiFont.LIGHT_18, keyName,
					x + (key.width - UiFont.width(minecraft, UiFont.LIGHT_18, keyName)) / 2.0F,
					y + 12.0F, Ui.LIGHT_GREYISH_BLUE);
		}

		Iterator<KeyAnimation> iterator = this.animations.iterator();
		while (iterator.hasNext()) {
			KeyAnimation animation = iterator.next();
			Keystroke key = animation.key;
			KeyPosition topLeft = key.topLeft();
			int duplicates = 0;
			for (KeyAnimation other : this.animations) {
				if (other.key == key) {
					duplicates++;
				}
			}
			if (key.mapping(minecraft).isDown() && animation.animation.calcPercent() >= 0.7F && duplicates < 2) {
				animation.animation.updateStartTime(0.7F);
			}
			float percent = animation.animation.calcPercent();
			float alpha = (1.0F - percent * (0.5F + percent * 0.5F)) * 0.8F;
			int color = Ui.applyAlpha(ANIMATION_RADIUS, alpha);
			float centerX = BASE_X + topLeft.x + key.width / 2.0F;
			float centerY = BASE_Y + topLeft.y + key.height / 2.0F;
			float radius = (key.width - 4) * percent + 3.0F;
			Ui.circle(graphics, centerX, centerY, radius, color);
			if (animation.animation.calcPercent() >= 1.0F) {
				iterator.remove();
			}
		}

		Ui.popScaled(graphics);
	}

	private static final class KeyAnimation {
		private final Keystroke key;
		private final UiAnim animation;

		private KeyAnimation(Keystroke key) {
			this.key = key;
			this.animation = new UiAnim(ANIMATION_DURATION, ANIMATION_DURATION);
		}
	}

	private record KeyPosition(int x, int y) {
	}

	private enum Keystroke {
		LEFT(0.0F, 1.0F, KEY_WIDTH, KEY_HEIGHT),
		RIGHT(2.0F, 1.0F, KEY_WIDTH, KEY_HEIGHT),
		FORWARD(1.0F, 0.0F, KEY_WIDTH, KEY_HEIGHT),
		BACK(1.0F, 1.0F, KEY_WIDTH, KEY_HEIGHT),
		ATTACK(0.0F, 2.0F, 74, KEY_HEIGHT),
		USE_ITEM(1.02F, 2.0F, 73, KEY_HEIGHT);

		private final float positionX;
		private final float positionY;
		private final int width;
		private final int height;

		Keystroke(float positionX, float positionY, int width, int height) {
			this.positionX = positionX;
			this.positionY = positionY;
			this.width = width;
			this.height = height;
		}

		private KeyPosition topLeft() {
			return new KeyPosition((int) (this.positionX * (this.width + PADDING)),
					(int) (this.positionY * (this.height + PADDING)));
		}

		private KeyMapping mapping(Minecraft minecraft) {
			return switch (this) {
				case LEFT -> minecraft.options.keyLeft;
				case RIGHT -> minecraft.options.keyRight;
				case FORWARD -> minecraft.options.keyUp;
				case BACK -> minecraft.options.keyDown;
				case ATTACK -> minecraft.options.keyAttack;
				case USE_ITEM -> minecraft.options.keyUse;
			};
		}

		private String label(Minecraft minecraft) {
			if (this == ATTACK) {
				return "L";
			}
			if (this == USE_ITEM) {
				return "R";
			}
			return this.mapping(minecraft).getTranslatedKeyMessage().getString();
		}
	}
}
