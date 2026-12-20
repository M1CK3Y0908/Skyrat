package com.mentalfrostbyte.jello.migration;

import com.mentalfrostbyte.jello.gui.base.elements.impl.button.types.TextButton;
import com.mentalfrostbyte.jello.gui.combined.CustomGuiScreen;
import com.mentalfrostbyte.jello.gui.impl.jello.mainmenu.MainMenuScreen;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Minimal 26.4 screen host for the retained Sigma main-menu GUI. It owns the
 * old {@link MainMenuScreen} hierarchy, forwards input to it, updates its
 * pointer/hover state at the original 20 Hz cadence and extracts its rendering
 * inside the migrated design-pixel pose.
 */
public final class SigmaMenuHostScreen extends Screen {
	private static final Logger LOGGER = LoggerFactory.getLogger("SigmaMigration");
	private static final int KEY_ESCAPE = InputConstants.KEY_ESCAPE;

	private MainMenuScreen root;
	private int lastMouseX;
	private int lastMouseY;
	private boolean hasPointer;
	private int debugTicks;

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
		this.hasPointer = true;
		this.applyDebugPointer();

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
		this.applyDebugPointer();
		if (this.root != null) {
			this.root.updatePanelDimensions(this.lastMouseX, this.lastMouseY);
		}
		if (++this.debugTicks == 160 && Boolean.getBoolean("sigma.migration.screenshot")) {
			Screenshot.grab(this.minecraft, false);
		}
		if (Boolean.getBoolean("sigma.migration.debug")
				&& (this.debugTicks == 40 || this.debugTicks == 80 || this.debugTicks == 160)) {
			LOGGER.info("[SigmaDebug] hasPointer={} mouse=({},{}) root={}", this.hasPointer, this.lastMouseX,
					this.lastMouseY, this.root == null ? "null" : "present");
			if (this.root != null) {
				for (CustomGuiScreen child : this.root.getChildren()) {
					this.logDebugTree(child, 1);
				}
			}
		}
		if (this.debugTicks == 140 && Boolean.getBoolean("sigma.migration.autoClick") && this.root != null) {
			int clickX = this.lastMouseX;
			int clickY = this.lastMouseY;
			LOGGER.info("[SigmaDebug] injecting click at ({},{})", clickX, clickY);
			this.root.onClick(clickX, clickY, 0);
			this.root.onClick2(clickX, clickY, 0);
			Thread screenshotThread = new Thread(() -> {
				try {
					Thread.sleep(2000L);
				} catch (InterruptedException ignored) {
				}
				Minecraft.getInstance().execute(() -> Screenshot.grab(Minecraft.getInstance(), false));
			}, "Sigma-AutoClick-Screenshot");
			screenshotThread.setDaemon(true);
			screenshotThread.start();
		}
	}

	private void applyDebugPointer() {
		String pointer = System.getProperty("sigma.migration.pointer");
		if (pointer == null || pointer.isBlank()) {
			return;
		}
		String[] parts = pointer.split(",");
		if (parts.length != 2) {
			return;
		}
		try {
			this.setDesignPointer(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
		} catch (NumberFormatException ignored) {
		}
	}

	private void logDebugTree(CustomGuiScreen node, int depth) {
		if (node == null) {
			return;
		}
		if (depth <= 3 || node.getName().matches("switch|changelog|quit|Singleplayer|Multiplayer|Realms|Options|Alt Manager")) {
			LOGGER.info("[SigmaDebug] {}{} xy=({},{}) wh=({},{}) hovered={} inside={} visible={}",
					"  ".repeat(depth), node.getName(), node.getXA(), node.getYA(), node.getWidthA(), node.getHeightA(),
					node.isHovered(), node.method13298(), node.isSelfVisible());
			if (node instanceof TextButton textButton) {
				LOGGER.info("[SigmaDebug] {}  lineAnim direction={} percent={}", "  ".repeat(depth),
						textButton.lineAnim.getDirection(), textButton.lineAnim.calcPercent());
			}
		}
		for (CustomGuiScreen child : node.getChildren()) {
			this.logDebugTree(child, depth + 1);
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
			this.root.voidEvent3((float) scrollY);
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.input() == KEY_ESCAPE) {
			// Escape must not close the hosted menu. The legacy root would start
			// its goodbye fade, which has no further screen transition in a
			// title-screen host.
			return true;
		}
		if (this.root != null) {
			this.root.keyPressed(event.input());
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
		this.hasPointer = true;
	}

	@Override
	public void removed() {
		this.root = null;
		super.removed();
	}
}
