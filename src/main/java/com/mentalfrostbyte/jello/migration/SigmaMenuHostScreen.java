package com.mentalfrostbyte.jello.migration;

import com.mentalfrostbyte.jello.gui.impl.jello.mainmenu.MainMenuScreen;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Minimal 26.4 screen host for the retained Sigma main-menu GUI. It owns the
 * old {@link MainMenuScreen} hierarchy, forwards input to it, updates its
 * pointer/hover state at the original 20 Hz cadence and extracts its rendering
 * inside the migrated design-pixel pose.
 */
public final class SigmaMenuHostScreen extends Screen {
	private static final int KEY_ESCAPE = InputConstants.KEY_ESCAPE;

	private MainMenuScreen root;
	private int lastMouseX;
	private int lastMouseY;

	public SigmaMenuHostScreen() {
		super(Component.literal("Sigma"));
	}

	@Override
	protected void init() {
		super.init();
		this.root = new MainMenuScreen();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		// The migrated main menu paints the entire legacy backdrop itself.
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (this.root == null) {
			return;
		}
		int width = this.minecraft.getWindow().getScreenWidth();
		int height = this.minecraft.getWindow().getScreenHeight();
		if (width <= 0 || height <= 0) {
			return;
		}
		float scale = SigmaUi.screenScale(this.minecraft);
		int mouseX = Math.round(graphics.mouseX() / scale);
		int mouseY = Math.round(graphics.mouseY() / scale);
		this.lastMouseX = Math.max(0, Math.min(width, mouseX));
		this.lastMouseY = Math.max(0, Math.min(height, mouseY));

		SigmaRenderContext.enter(graphics);
		try {
			SigmaUi.pushScaled(graphics, scale);
			this.root.draw(1.0F);
			SigmaUi.popScaled(graphics);
		} finally {
			SigmaRenderContext.leave();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.root != null) {
			this.root.updatePanelDimensions(this.lastMouseX, this.lastMouseY);
		}
	}

	@Override
	public void mouseMoved(double x, double y) {
		this.updatePointer(x, y);
		super.mouseMoved(x, y);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.root == null) {
			return super.mouseClicked(event, doubleClick);
		}
		int mouseX = Math.round(SigmaUi.toDesignX(this.minecraft, event.x()));
		int mouseY = Math.round(SigmaUi.toDesignY(this.minecraft, event.y()));
		this.setDesignPointer(mouseX, mouseY);
		this.root.updatePanelDimensions(mouseX, mouseY);
		this.root.onClick(mouseX, mouseY, event.button());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.root == null) {
			return super.mouseReleased(event);
		}
		int mouseX = Math.round(SigmaUi.toDesignX(this.minecraft, event.x()));
		int mouseY = Math.round(SigmaUi.toDesignY(this.minecraft, event.y()));
		this.setDesignPointer(mouseX, mouseY);
		this.root.updatePanelDimensions(mouseX, mouseY);
		this.root.onClick2(mouseX, mouseY, event.button());
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		this.updatePointer(event.x(), event.y());
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		this.updatePointer(x, y);
		if (this.root != null) {
			this.root.updatePanelDimensions(this.lastMouseX, this.lastMouseY);
			this.root.voidEvent3((float) scrollY);
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.root != null) {
			// MainMenuScreen treats Escape as the old "goOut" transition, which
			// closes the Changelog overlay when it is open and otherwise leaves
			// the idle title menu unchanged.
			this.root.keyPressed(event.input());
		}
		if (event.input() == KEY_ESCAPE) {
			// Escape must not close the hosted menu screen itself.
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.root != null) {
			this.root.charTyped((char) event.codepoint());
		}
		return true;
	}

	private void updatePointer(double guiX, double guiY) {
		int mouseX = Math.round(SigmaUi.toDesignX(this.minecraft, guiX));
		int mouseY = Math.round(SigmaUi.toDesignY(this.minecraft, guiY));
		this.setDesignPointer(mouseX, mouseY);
	}

	private void setDesignPointer(int mouseX, int mouseY) {
		int width = this.minecraft.getWindow().getScreenWidth();
		int height = this.minecraft.getWindow().getScreenHeight();
		this.lastMouseX = Math.max(0, Math.min(width, mouseX));
		this.lastMouseY = Math.max(0, Math.min(height, mouseY));
	}

	@Override
	public void removed() {
		this.root = null;
		super.removed();
	}
}
