package com.skyrat.client.ui;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import com.skyrat.client.SkyRatClient;
import com.skyrat.client.module.ModuleCatalog;
import com.skyrat.client.module.SkyRatModule;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/**
 * SigmaClient's Jello ClickGuiScreen. Category panels are laid out in the same
 * order and positions as the original, with the same module rows, hover
 * animation, scrolling, panel dragging and settings overlay. The full Jello
 * module catalog is shown; only the ported KeyStrokes module has gameplay-side
 * behaviour, all other entries keep their UI state.
 */
public final class SkyRatClickGuiScreen extends Screen {
	private static final int PANEL_WIDTH = 200;
	private static final int PANEL_HEIGHT = 350;
	private static final int HEADER_HEIGHT = 60;
	private static final int ROW_HEIGHT = 30;
	private static final int LIST_HEIGHT = PANEL_HEIGHT - HEADER_HEIGHT;
	private static final int SCROLL_STEP = 35;

	private final Minecraft mc = Minecraft.getInstance();
	private final List<CategoryPanel> panels = new ArrayList<>();
	private final UiAnim animation = new UiAnim(450, 125);

	private boolean closing;
	private CategoryPanel draggingPanel;
	private float dragOffsetX;
	private float dragOffsetY;
	private SkyRatSettingsOverlay settingsOverlay;
	private int mouseX;
	private int mouseY;
	private String notice;
	private long noticeUntil;
	private long lastFrameNanos;
	private float frameFactor;

	public SkyRatClickGuiScreen() {
		super(Component.literal("JelloScreen"));
		this.buildPanels();
	}

	private void buildPanels() {
		int x = 30;
		int y = 30;
		int index = 0;
		for (String category : ModuleCatalog.get().categoryOrder) {
			List<SkyRatModule> modules = new ArrayList<>(ModuleCatalog.get().modulesFor(category));
			CategoryPanel panel = new CategoryPanel(category, x, y, modules);
			this.panels.add(panel);
			x += PANEL_WIDTH + 10;
			if (++index == 4) {
				x = 30;
				y += PANEL_HEIGHT - 20;
			}
		}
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
		// Jello's blur overlay; 26.4 can only express one screen-wide blur per frame.
		graphics.blurBeforeThisStratum();
	}

	private boolean fullyOpen() {
		return this.animation.calcPercent() >= 0.999F;
	}

	private boolean interactive() {
		return this.fullyOpen() && !this.closing;
	}

	private void beginClosing() {
		if (this.closing) {
			return;
		}
		this.closing = true;
		this.animation.changeDirection(UiAnim.Direction.BACKWARDS);
		this.draggingPanel = null;
	}

	/** Called by the settings overlay after it edits a setting. */
	public void onSettingsChanged() {
		// The UI state is intentionally kept in memory; module behaviour is ported separately.
	}

	@Override
	public void tick() {
		if (this.settingsOverlay != null && this.settingsOverlay.isFinished()) {
			this.settingsOverlay = null;
		}
		if (this.closing && this.animation.calcPercent() <= 0.001F) {
			this.mc.gui.setScreen(null);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		long now = System.nanoTime();
		if (this.lastFrameNanos != 0L) {
			float elapsed = (now - this.lastFrameNanos) / 1.810361E7F / 2.0F;
			this.frameFactor = Math.max(0.0F, Math.min(10.0F, elapsed));
		}
		this.lastFrameNanos = now;

		int width = this.mc.getWindow().getScreenWidth();
		int height = this.mc.getWindow().getScreenHeight();
		if (width <= 0 || height <= 0) {
			return;
		}
		float scale = Ui.screenScale(this.mc);
		this.mouseX = (int) (graphics.mouseX() / scale);
		this.mouseY = (int) (graphics.mouseY() / scale);
		float openPercent = this.animation.calcPercent();
		this.updateHover(openPercent);

		Ui.pushScaled(graphics, scale);
		Ui.rect(graphics, 0.0F, 0.0F, width, height, Ui.applyAlpha(Ui.DEEP_TEAL, 0.2F * openPercent));

		// Opening zoom: children are 1.5x at percent 0 and 1.0x at percent 1.
		float zoom = 1.0F + 0.5F * (1.0F - openPercent);
		graphics.pose().pushMatrix();
		graphics.pose().translate(width / 2.0F, height / 2.0F);
		graphics.pose().scale(zoom, zoom);
		graphics.pose().translate(-width / 2.0F, -height / 2.0F);
		for (CategoryPanel panel : this.panels) {
			this.drawPanel(graphics, panel, openPercent);
		}
		this.drawAuxButtons(graphics, width, height, openPercent);
		graphics.pose().popMatrix();

		Ui.popScaled(graphics);

		if (this.settingsOverlay != null) {
			Ui.pushScaled(graphics, scale);
			this.settingsOverlay.render(graphics, this.mouseX, this.mouseY);
			Ui.popScaled(graphics);
		}
		this.drawNotice(graphics, width, height);
	}

	private void drawAuxButtons(GuiGraphicsExtractor graphics, int width, int height, float alpha) {
		float ircX = width - 132.0F;
		float moreX = width - 69.0F;
		float buttonY = height - 55.0F;
		boolean ircHovered = Ui.inside(this.mouseX, this.mouseY, ircX, buttonY, 55, 41);
		Ui.roundRect(graphics, ircX, buttonY, 55.0F, 41.0F, 12.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, (ircHovered ? 0.2F : 0.13F) * alpha));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_18, "IRC", ircX + 27.5F, buttonY + 20.5F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.CENTER, UiFont.V.CENTER, false);
		Ui.blit(graphics, Ui.OPTIONS, moreX, buttonY, 55.0F, 41.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.3F * alpha));
	}

	private void drawNotice(GuiGraphicsExtractor graphics, int width, int height) {
		long now = Util.getMillis();
		if (this.notice == null || now >= this.noticeUntil) {
			return;
		}
		long remaining = this.noticeUntil - now;
		float alpha = Math.min(1.0F, remaining / 400.0F);
		Ui.pushScaled(graphics, Ui.screenScale(this.mc));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_25, this.notice, width / 2.0F, height - 80.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha * 0.85F), UiFont.H.CENTER, UiFont.V.TOP, false);
		Ui.popScaled(graphics);
	}

	private void showNotice(String text) {
		this.notice = text;
		this.noticeUntil = Util.getMillis() + 2600L;
	}

	private void updateHover(float openPercent) {
		long nowMs = System.currentTimeMillis();
		boolean canHover = openPercent >= 0.999F && !this.closing && this.settingsOverlay == null;
		CategoryPanel topPanel = null;
		if (canHover) {
			for (int i = this.panels.size() - 1; i >= 0; i--) {
				CategoryPanel panel = this.panels.get(i);
				if (Ui.inside(this.mouseX, this.mouseY, panel.x, panel.y, PANEL_WIDTH, PANEL_HEIGHT)) {
					topPanel = panel;
					break;
				}
			}
		}
		for (CategoryPanel panel : this.panels) {
			boolean overList = Ui.inside(this.mouseX, this.mouseY, panel.x, panel.y + HEADER_HEIGHT,
					PANEL_WIDTH, LIST_HEIGHT);
			boolean overBar = topPanel == panel && Ui.inside(this.mouseX, this.mouseY, panel.x + PANEL_WIDTH - 16,
					panel.y + HEADER_HEIGHT + 5, 11, LIST_HEIGHT - 10);
			for (int i = 0; i < panel.modules.size(); i++) {
				int rowTop = panel.y + HEADER_HEIGHT - panel.scroll + i * ROW_HEIGHT;
				boolean hovered = canHover && topPanel == panel && overList && !overBar
						&& this.mouseY >= rowTop && this.mouseY < rowTop + ROW_HEIGHT
						&& rowTop + ROW_HEIGHT > panel.y + HEADER_HEIGHT && rowTop < panel.y + PANEL_HEIGHT;
				float delta = hovered ? 0.1F : -0.1F;
				panel.hover[i] = Math.max(0.0F, Math.min(1.0F, panel.hover[i] + delta));
			}
			boolean show = (topPanel == panel && overBar) || nowMs < panel.scrollShownUntil;
			panel.scrollFade = Math.max(0.0F, Math.min(1.0F, panel.scrollFade + (show ? 0.05F : -0.05F)));
		}
	}

	private void drawPanel(GuiGraphicsExtractor graphics, CategoryPanel panel, float alpha) {
		Minecraft mc = this.mc;
		int x = panel.x;
		int y = panel.y;
		int width = PANEL_WIDTH;
		int height = PANEL_HEIGHT;

		// Soft outer glow and the translucent white header/body (PanelGroup.draw).
		Ui.shadowRect(graphics, x, y, width, height, 20.0F, alpha);
		Ui.rect(graphics, x, y, width, HEADER_HEIGHT,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, Math.min(1.0F, alpha * 0.9F)));
		Ui.rect(graphics, x, y + HEADER_HEIGHT, width, height - HEADER_HEIGHT, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));
		UiFont.text(graphics, mc, UiFont.LIGHT_25, panel.category, x + 20.0F, y + 30.0F,
				Ui.applyAlpha(Ui.DEEP_TEAL, alpha * 0.5F), UiFont.H.LEFT, UiFont.V.CENTER, false);

		Ui.scissor(graphics, x, y + HEADER_HEIGHT, x + width, y + height);
		float contentAlpha = alpha * alpha;
		for (int i = 0; i < panel.modules.size(); i++) {
			SkyRatModule module = panel.modules.get(i);
			int rowTop = y + HEADER_HEIGHT - panel.scroll + i * ROW_HEIGHT;
			if (rowTop + ROW_HEIGHT < y + HEADER_HEIGHT || rowTop > y + height) {
				continue;
			}
			boolean enabled = module.isEnabled();
			int primary = enabled ? Ui.MODULE_ON : Ui.MODULE_OFF;
			int secondary = enabled ? Ui.MODULE_ON_SECONDARY : Ui.MODULE_OFF_SECONDARY;
			float var4 = panel.hover[i] > 0.0F ? panel.hover[i] : 0.3F;
			int rowColor = Ui.shiftTowardsOther(primary, secondary, 1.0F - var4);
			rowColor = Ui.applyAlpha(rowColor, Ui.alpha(primary) * contentAlpha);
			Ui.rect(graphics, x, rowTop, width, ROW_HEIGHT, rowColor);
			int textColor = enabled ? Ui.LIGHT_GREYISH_BLUE : Ui.DEEP_TEAL;
			UiFont.text(graphics, mc, UiFont.LIGHT_20, module.name, x + (enabled ? 30.0F : 22.0F),
					rowTop + ROW_HEIGHT / 2.0F, Ui.applyAlpha(textColor, contentAlpha), UiFont.H.LEFT, UiFont.V.CENTER, false);
		}

		if (panel.scroll > 0) {
			Ui.blit(graphics, Ui.SHADOW_BOTTOM, x, y + HEADER_HEIGHT, width, 18.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.5F * alpha));
		}

		int contentHeight = panel.modules.size() * ROW_HEIGHT;
		if (contentHeight > LIST_HEIGHT) {
			int barX = x + width - 16;
			int barY = y + HEADER_HEIGHT + 5;
			Ui.scrollbar(graphics, barX, barY, 11, LIST_HEIGHT - 10, panel.scrollFade * contentAlpha, LIST_HEIGHT,
					contentHeight, panel.scroll, Ui.inside(this.mouseX, this.mouseY, barX, barY, 11, LIST_HEIGHT - 10));
		}
		graphics.disableScissor();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!event.isLeftMouse() && !event.isRightMouse()) {
			return false;
		}
		float mouseX = Ui.toDesignX(this.mc, event.x());
		float mouseY = Ui.toDesignY(this.mc, event.y());
		this.mouseX = Math.round(mouseX);
		this.mouseY = Math.round(mouseY);

		if (this.settingsOverlay != null) {
			this.settingsOverlay.mouseClicked(event);
			return true;
		}
		if (!this.interactive()) {
			return false;
		}
		int designWidth = this.mc.getWindow().getScreenWidth();
		int designHeight = this.mc.getWindow().getScreenHeight();
		if (event.isLeftMouse()) {
			if (Ui.inside(mouseX, mouseY, designWidth - 132.0F, designHeight - 55.0F, 55, 41)) {
				this.showNotice("IRC chat is not available in SkyRat yet.");
				return true;
			}
			if (Ui.inside(mouseX, mouseY, designWidth - 69.0F, designHeight - 55.0F, 55, 41)) {
				this.showNotice("Config screen is not available in SkyRat yet.");
				return true;
			}
		}

		for (int pi = this.panels.size() - 1; pi >= 0; pi--) {
			CategoryPanel panel = this.panels.get(pi);
			if (!Ui.inside(mouseX, mouseY, panel.x, panel.y, PANEL_WIDTH, PANEL_HEIGHT)) {
				continue;
			}
			this.bringToFront(panel);
			if (event.isLeftMouse() && mouseY < panel.y + HEADER_HEIGHT) {
				this.draggingPanel = panel;
				this.dragOffsetX = mouseX - panel.x;
				this.dragOffsetY = mouseY - panel.y;
				return true;
			}
			if (mouseY >= panel.y + HEADER_HEIGHT) {
				int index = (int) ((mouseY - (panel.y + HEADER_HEIGHT) + panel.scroll) / ROW_HEIGHT);
				if (index >= 0 && index < panel.modules.size()) {
					SkyRatModule module = panel.modules.get(index);
					if (event.isRightMouse()) {
						this.settingsOverlay = new SkyRatSettingsOverlay(this, module);
					} else {
						module.toggle();
					}
					return true;
				}
			}
			return true;
		}
		return false;
	}

	private void bringToFront(CategoryPanel panel) {
		if (this.panels.get(this.panels.size() - 1) != panel) {
			this.panels.remove(panel);
			this.panels.add(panel);
		}
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.settingsOverlay != null) {
			this.settingsOverlay.mouseReleased();
			return true;
		}
		this.draggingPanel = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.settingsOverlay != null) {
			this.settingsOverlay.mouseDragged(event);
			return true;
		}
		if (this.draggingPanel != null) {
			float mouseX = Ui.toDesignX(this.mc, event.x());
			float mouseY = Ui.toDesignY(this.mc, event.y());
			int designW = this.mc.getWindow().getScreenWidth();
			int designH = this.mc.getWindow().getScreenHeight();
			this.draggingPanel.x = UiMath.clampInt(Math.round(mouseX - this.dragOffsetX), 0,
					Math.max(0, designW - PANEL_WIDTH));
			this.draggingPanel.y = UiMath.clampInt(Math.round(mouseY - this.dragOffsetY), 0,
					Math.max(0, designH - PANEL_HEIGHT));
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (this.settingsOverlay != null) {
			this.settingsOverlay.mouseScrolled(x, y, scrollY);
			return true;
		}
		if (!this.interactive()) {
			return true;
		}
		float mouseX = Ui.toDesignX(this.mc, x);
		float mouseY = Ui.toDesignY(this.mc, y);
		for (int i = this.panels.size() - 1; i >= 0; i--) {
			CategoryPanel panel = this.panels.get(i);
			if (!Ui.inside(mouseX, mouseY, panel.x, panel.y + HEADER_HEIGHT, PANEL_WIDTH, LIST_HEIGHT)) {
				continue;
			}
			int contentHeight = panel.modules.size() * ROW_HEIGHT;
			int maxScroll = Math.max(0, contentHeight - LIST_HEIGHT);
			if (maxScroll > 0) {
				panel.scroll = UiMath.clampInt(panel.scroll - (int) Math.round(scrollY * SCROLL_STEP), 0, maxScroll);
				panel.scrollShownUntil = System.currentTimeMillis() + 500L;
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		boolean escape = event.isEscape();
		boolean guiKey = this.isClickGuiKey(event);
		if (this.closing) {
			return true;
		}
		if (this.settingsOverlay != null) {
			this.settingsOverlay.keyPressed(event);
			if (escape) {
				this.beginClosing();
				return true;
			}
			if (guiKey) {
				// Sigma only handles its ClickGUI binding while no setting group is open.
				return true;
			}
			return true;
		}
		if (escape || guiKey) {
			this.beginClosing();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.settingsOverlay != null) {
			this.settingsOverlay.charTyped(event);
			return true;
		}
		return super.charTyped(event);
	}

	private boolean isClickGuiKey(KeyEvent event) {
		KeyMapping mapping = SkyRatClient.clickGuiKey();
		if (mapping == null) {
			return false;
		}
		InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(mapping);
		return bound != null && bound.getType() == InputConstants.Type.KEYBOARD && bound.getValue() == event.input();
	}

	private static final class CategoryPanel {
		private final String category;
		private int x;
		private int y;
		private final List<SkyRatModule> modules;
		private final float[] hover;
		private int scroll;
		private float scrollFade;
		private long scrollShownUntil;

		private CategoryPanel(String category, int x, int y, List<SkyRatModule> modules) {
			this.category = category;
			this.x = x;
			this.y = y;
			this.modules = modules;
			this.hover = new float[modules.size()];
		}
	}
}
