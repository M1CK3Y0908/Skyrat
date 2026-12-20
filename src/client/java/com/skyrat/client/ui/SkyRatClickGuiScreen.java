package com.skyrat.client.ui;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import com.skyrat.client.SkyRatClient;
import com.skyrat.client.config.SkyRatProfile;
import com.skyrat.client.config.SkyRatProfiles;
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
 * SigmaClient's Jello ClickGuiScreen. The category panels, entry animation,
 * per-child scale/offset, module rows, hover animation, scrolling, panel
 * dragging and settings overlay follow the original Jello ClickGuiScreen.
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

	/*
	 * Sigma's ClickGuiScreen keeps two booleans around its 450/125 ms animation.
	 * animationCompleted is true while the screen is opening or closing, and
	 * animationStarted switches the Animation direction exactly like the original.
	 */
	private boolean animationStarted;
	private boolean animationCompleted = true;

	private CategoryPanel draggingPanel;
	private float dragOffsetX;
	private float dragOffsetY;
	private final SkyRatIrcPanel ircPanel;
	private final SkyRatBrainFreezeOverlay brainFreezeOverlay = new SkyRatBrainFreezeOverlay();
	private final SkyRatMusicPlayer musicPlayer = new SkyRatMusicPlayer();
	private boolean ircMouseCapture;
	private boolean musicMouseCapture;
	private SkyRatConfigScreen configScreen;
	private SkyRatSettingsOverlay settingsOverlay;
	private int mouseX;
	private int mouseY;
	private String notice;
	private long noticeUntil;
	private float ircHoverProgress;
	private float moreHoverProgress;
	private boolean ircHovered;
	private boolean moreHovered;

	public SkyRatClickGuiScreen() {
		super(Component.literal("JelloScreen"));
		this.buildPanels();
		int designWidth = this.mc.getWindow().getScreenWidth();
		this.ircPanel = new SkyRatIrcPanel(
				Math.max(30, designWidth - SkyRatIrcPanel.PANEL_WIDTH - 20), 90);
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

	/*
	 * ClickGuiScreen's own animation state machine. It mirrors updatePanelDimensions
	 * of the original: while an animation is running it advances toward the current
	 * target and closes the screen when the reverse animation reaches zero.
	 */
	private boolean updateAnimation() {
		if (this.animationCompleted) {
			UiAnim.Direction direction = this.animation.getDirection();
			this.animation.changeDirection(!this.animationStarted
					? UiAnim.Direction.FORWARDS
					: UiAnim.Direction.BACKWARDS);

			if (this.animation.calcPercent() <= 0.0F && this.animationStarted) {
				this.animationStarted = false;
				return this.handleAnimationCompletion(false);
			}
			if (this.animation.calcPercent() >= 1.0F && this.animation.getDirection() == direction) {
				this.animationStarted = true;
				return this.handleAnimationCompletion(true);
			}
		}
		return false;
	}

	private boolean handleAnimationCompletion(boolean started) {
		this.animationCompleted = false;
		return !started;
	}

	/** ClickGuiScreen.keyPressed's toggle logic for Escape and its key bind. */
	private void toggleScreenAnimation() {
		if (this.animationCompleted) {
			this.animationStarted = !this.animationStarted;
		}
		this.animationCompleted = true;
	}

	/** ClickGuiScreen.method13317. */
	private float method13317(float progress, float segment) {
		if (this.animation.getDirection() == UiAnim.Direction.BACKWARDS) {
			float inv = 1.0F - progress;
			return 1.0F - inv * inv;
		}
		return (float) (Math.pow(2.0, -10.0F * progress)
				* Math.sin((double) (progress - segment / 4.0F) * (Math.PI * 2.0) / (double) segment) + 1.0);
	}

	private float alphaFactor() {
		float progress = this.animation.calcPercent();
		if (this.animationCompleted && !this.animationStarted) {
			return this.method13317(progress, 0.8F) * 0.5F + 0.5F;
		}
		if (!this.animationCompleted) {
			return 1.0F;
		}
		return this.method13317(progress, 1.0F);
	}

	/** EasingFunctions.easeOutBack(progress, 0, 1, 1). */
	private float easeOutBack(float progress) {
		float s = 1.70158F;
		float ratio = progress - 1.0F;
		return ratio * ratio * ((s + 1.0F) * ratio + s) + 1.0F;
	}

	private boolean interactive() {
		return !this.animationCompleted;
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
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (this.updateAnimation()) {
			// As in ClickGuiScreen.handleAnimationCompletion, the screen is gone as soon
			// as the closing animation completes, before it can render another frame.
			this.mc.gui.setScreen(null);
			return;
		}

		int width = this.mc.getWindow().getScreenWidth();
		int height = this.mc.getWindow().getScreenHeight();
		if (width <= 0 || height <= 0) {
			return;
		}
		float scale = Ui.screenScale(this.mc);
		this.mouseX = Math.round(graphics.mouseX() / scale);
		this.mouseY = Math.round(graphics.mouseY() / scale);

		if (this.configScreen != null) {
			this.configScreen.updateAutoClose(this.mouseX, this.mouseY);
			if (this.configScreen.isFinished()) {
				this.configScreen = null;
			}
		}

		float alphaFactor = this.alphaFactor();
		this.updateHover(width, height);

		Ui.pushScaled(graphics, scale);

		/*
		 * ClickGuiScreen.draw: the deep teal dim uses the ClickGUI animation's base
		 * factor. Only afterwards does an open SettingGroup zoom and dim the other
		 * children (alphaFactor *= 1.0 + easeOutBack * 0.2, fadeAmount -= 0.1).
		 */
		Ui.rect(graphics, 0.0F, 0.0F, width, height,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.2F * alphaFactor));

		float fadeAmount = 1.0F;
		if (this.settingsOverlay != null) {
			float settingPercent = this.settingsOverlay.mainUiPercent();
			float settingEase = this.settingsOverlay.isClosing()
					? settingPercent * settingPercent * settingPercent
					: this.easeOutBack(settingPercent);
			fadeAmount -= settingPercent * 0.1F;
			alphaFactor *= 1.0F + settingEase * 0.2F;
		}
		float childAlpha = Math.min(1.0F, alphaFactor) * fadeAmount;

		SkyRatProfile currentConfig = SkyRatProfiles.get().getCurrentConfig();
		if (currentConfig != null) {
			String configName = currentConfig.getName();
			UiFont.text(graphics, this.mc, UiFont.LIGHT_20, configName,
					width - UiFont.width(this.mc, UiFont.LIGHT_20, configName) - 80.0F, height - 47.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE,
							0.5F * Math.max(0.0F, Math.min(1.0F, alphaFactor))),
					UiFont.H.LEFT, UiFont.V.TOP, false);
		}

		SkyRatModule brainFreeze = ModuleCatalog.get().moduleByName("BrainFreeze");
		if (brainFreeze != null && brainFreeze.isEnabled()) {
			this.brainFreezeOverlay.render(graphics, childAlpha);
		}

		float childScale = 1.5F - alphaFactor * 0.5F;
		for (CategoryPanel panel : this.panels) {
			float centerX = panel.x + PANEL_WIDTH / 2.0F;
			float centerY = panel.y + PANEL_HEIGHT / 2.0F;
			int offsetX = (int) ((centerX - width / 2.0F) * (1.0F - alphaFactor) * 0.5F);
			int offsetY = (int) ((centerY - height / 2.0F) * (1.0F - alphaFactor) * 0.5F);

			graphics.pose().pushMatrix();
			// PanelGroup calls method13224 (scale around its centre) before
			// method13225 (translation); OpenGL post-multiplies, so the offset is
			// applied in the panel's local coordinate space.
			graphics.pose().translate(centerX, centerY);
			graphics.pose().scale(childScale, childScale);
			graphics.pose().translate(-centerX, -centerY);
			graphics.pose().translate(offsetX, offsetY);
			this.drawPanel(graphics, panel, childAlpha);
			graphics.pose().popMatrix();
		}

		// MusicPlayer is a child after the category panels and before the two
		// corner buttons in ClickGuiScreen. It applies the same child centre
		// scale/offset as the panels.
		if (this.musicPlayer.isAvailable(width, height)) {
			float playerCenterX = this.musicPlayer.x() + SkyRatMusicPlayer.WIDTH / 2.0F;
			float playerCenterY = this.musicPlayer.y() + SkyRatMusicPlayer.HEIGHT / 2.0F;
			int playerOffsetX = (int) ((playerCenterX - width / 2.0F) * (1.0F - alphaFactor) * 0.5F);
			int playerOffsetY = (int) ((playerCenterY - height / 2.0F) * (1.0F - alphaFactor) * 0.5F);
			graphics.pose().pushMatrix();
			graphics.pose().translate(playerCenterX, playerCenterY);
			graphics.pose().scale(childScale, childScale);
			graphics.pose().translate(-playerCenterX, -playerCenterY);
			graphics.pose().translate(playerOffsetX, playerOffsetY);
			this.musicPlayer.render(graphics, this.mouseX, this.mouseY, width, height, childAlpha);
			graphics.pose().popMatrix();
		}

		this.drawAuxButtons(graphics, width, height, childAlpha);
		if (this.ircPanel.isVisible()) {
			this.ircPanel.render(graphics, this.mouseX, this.mouseY, childAlpha);
		}
		if (this.configScreen != null) {
			this.configScreen.render(graphics, this.mouseX, this.mouseY);
		}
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

		/*
		 * The IRC Button uses a ColorHelper with equal light-greyish-blue primary and
		 * secondary RGB values. RenderUtil2.applyAlpha overrides the blended alpha
		 * with the primary alpha (0.10), so the rounded background stays at 10%
		 * opacity independent of hover. Its text is drawn at full opacity.
		 */
		Ui.roundRect(graphics, ircX, buttonY, 55.0F, 41.0F, 12.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.10F * alpha));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_18, "IRC", ircX + 27.5F, buttonY + 20.5F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.CENTER, UiFont.V.CENTER, false);

		/*
		 * SmallImage "more" button: primary is light-greyish-blue at 30% alpha,
		 * secondary is the same RGB darkened by 10%. The hover progress shifts
		 * between the two, while the final alpha remains 30% of the child alpha.
		 */
		float moreVar4 = !this.moreHovered ? 0.3F : Math.max(alpha * this.moreHoverProgress, 0.0F);
		int morePrimary = Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.3F);
		int moreSecondary = Ui.multiplyRgb(Ui.LIGHT_GREYISH_BLUE, 0.9F);
		int moreColor = Ui.shiftTowardsOther(morePrimary, moreSecondary, 1.0F - moreVar4);
		Ui.blit(graphics, Ui.OPTIONS, moreX, buttonY, 55.0F, 41.0F,
				Ui.applyAlpha(moreColor, 0.3F * alpha));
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

	private void updateHover(int width, int height) {
		long nowMs = System.currentTimeMillis();
		boolean coveredByOverlay = this.settingsOverlay != null
				|| (this.configScreen != null && this.configScreen.contains(this.mouseX, this.mouseY))
				|| (this.ircPanel.isVisible() && this.ircPanel.contains(this.mouseX, this.mouseY));
		boolean canHover = !coveredByOverlay;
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
			int contentHeight = panel.modules.size() * ROW_HEIGHT;
			boolean scrollable = contentHeight > LIST_HEIGHT;
			boolean overList = canHover && topPanel == panel
					&& Ui.inside(this.mouseX, this.mouseY, panel.x, panel.y + HEADER_HEIGHT,
							PANEL_WIDTH, LIST_HEIGHT);
			boolean overBar = canHover && topPanel == panel && scrollable
					&& Ui.inside(this.mouseX, this.mouseY, panel.x + PANEL_WIDTH - 16,
							panel.y + HEADER_HEIGHT + 5, 11, LIST_HEIGHT - 10);

			int hoveredRow = -1;
			if (overList && !overBar) {
				int index = (int) ((this.mouseY - (panel.y + HEADER_HEIGHT) + panel.scroll) / ROW_HEIGHT);
				if (index >= 0 && index < panel.modules.size()) {
					int rowTop = panel.y + HEADER_HEIGHT - panel.scroll + index * ROW_HEIGHT;
					if (this.mouseY >= rowTop && this.mouseY < rowTop + ROW_HEIGHT
							&& rowTop + ROW_HEIGHT > panel.y + HEADER_HEIGHT && rowTop < panel.y + PANEL_HEIGHT) {
						hoveredRow = index;
					}
				}
			}
			panel.hoveredRow = hoveredRow;

			for (int i = 0; i < panel.modules.size(); i++) {
				float delta = i == hoveredRow ? 0.1F : -0.1F;
				panel.hoverProgress[i] = Math.max(0.0F, Math.min(1.0F, panel.hoverProgress[i] + delta));
			}

			// Button.field20909 is and-ed with field20908 in CustomGuiScreen, so a
			// pressed row loses its pressed state as soon as the pointer leaves it.
			if (panel.pressedRow != -1 && panel.pressedRow != hoveredRow) {
				panel.pressedRow = -1;
			}

			boolean overBarOrRecent = (canHover && topPanel == panel && overBar) || nowMs < panel.scrollShownUntil;
			panel.scrollFade = Math.max(0.0F, Math.min(1.0F,
					panel.scrollFade + (overBarOrRecent ? 0.05F : -0.05F)));
		}

		boolean overIrc = canHover && Ui.inside(this.mouseX, this.mouseY, width - 132.0F, height - 55.0F, 55, 41);
		boolean overMore = canHover && Ui.inside(this.mouseX, this.mouseY, width - 69.0F, height - 55.0F, 55, 41);
		this.ircHovered = overIrc;
		this.moreHovered = overMore;
		this.ircHoverProgress = Math.max(0.0F, Math.min(1.0F,
				this.ircHoverProgress + (overIrc ? 0.1F : -0.1F)));
		this.moreHoverProgress = Math.max(0.0F, Math.min(1.0F,
				this.moreHoverProgress + (overMore ? 0.1F : -0.1F)));
	}

	private void drawPanel(GuiGraphicsExtractor graphics, CategoryPanel panel, float alpha) {
		int x = panel.x;
		int y = panel.y;
		int width = PANEL_WIDTH;
		int height = PANEL_HEIGHT;

		// PanelGroup.draw: soft white glow, 90% header, opaque body, LightFont25 title.
		Ui.shadowRect(graphics, x, y, width, height, 20.0F, alpha);
		Ui.rect(graphics, x, y, width, HEADER_HEIGHT,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, Math.min(1.0F, alpha * 0.9F)));
		Ui.rect(graphics, x, y + HEADER_HEIGHT, width, height - HEADER_HEIGHT,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_25, panel.category, x + 20.0F, y + 30.0F,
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
			boolean hovered = panel.hoveredRow == i;
			boolean pressed = panel.pressedRow == i;

			/*
			 * Button.draw: at rest 0.3, pressed 1.5, otherwise the stored hover
			 * progress multiplied by the partial ticks of the row. The latter is the
			 * panel partial ticks squared (PanelGroup -> ModListView -> Button).
			 */
			float var4 = !hovered ? 0.3F
					: (pressed ? 1.5F : Math.max(contentAlpha * panel.hoverProgress[i], 0.0F));
			int primary = enabled ? Ui.MODULE_ON : Ui.MODULE_OFF;
			int secondary = enabled ? Ui.MODULE_ON_SECONDARY : Ui.MODULE_OFF_SECONDARY;
			int rowColor = Ui.shiftTowardsOther(primary, secondary, 1.0F - var4);
			rowColor = Ui.applyAlpha(rowColor, Ui.alpha(primary) * contentAlpha);
			Ui.rect(graphics, x, rowTop, width, ROW_HEIGHT, rowColor);

			int textColor = enabled ? Ui.LIGHT_GREYISH_BLUE : Ui.DEEP_TEAL;
			UiFont.text(graphics, this.mc, UiFont.LIGHT_20, module.name, x + (enabled ? 30.0F : 22.0F),
					rowTop + ROW_HEIGHT / 2.0F, Ui.applyAlpha(textColor, contentAlpha),
					UiFont.H.LEFT, UiFont.V.CENTER, false);
		}

		if (panel.scroll > 0) {
			Ui.blit(graphics, Ui.SHADOW_BOTTOM, x, y + HEADER_HEIGHT, width, 18.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.5F * alpha));
		}

		int contentHeight = panel.modules.size() * ROW_HEIGHT;
		if (contentHeight > LIST_HEIGHT) {
			int barX = x + width - 16;
			int barY = y + HEADER_HEIGHT + 5;
			Ui.scrollbar(graphics, barX, barY, 11, LIST_HEIGHT - 10, panel.scrollFade * contentAlpha,
					LIST_HEIGHT, contentHeight, panel.scroll,
					Ui.inside(this.mouseX, this.mouseY, barX, barY, 11, LIST_HEIGHT - 10));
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
			this.musicPlayer.blurSearch();
			this.ircPanel.blurInput();
			this.settingsOverlay.mouseClicked(event);
			return true;
		}
		int designWidth = this.mc.getWindow().getScreenWidth();
		int designHeight = this.mc.getWindow().getScreenHeight();
		if (this.configScreen != null) {
			if (this.configScreen.contains(mouseX, mouseY)) {
				this.musicPlayer.blurSearch();
				this.ircPanel.blurInput();
				this.configScreen.mouseClicked(mouseX, mouseY, event.isRightMouse());
				return true;
			}
			this.configScreen.onOutsideClick(mouseX, mouseY);
		}
		if (this.ircPanel.isVisible()) {
			if (this.ircPanel.contains(mouseX, mouseY)) {
				this.musicPlayer.blurSearch();
				this.ircMouseCapture = true;
				this.ircPanel.mouseClicked(mouseX, mouseY, event.isRightMouse(), designWidth, designHeight);
				return true;
			}
			this.ircPanel.blurInput();
		}
		if (!this.interactive()) {
			return false;
		}
		if (event.isLeftMouse()) {
			if (Ui.inside(mouseX, mouseY, designWidth - 132.0F, designHeight - 55.0F, 55, 41)) {
				this.musicPlayer.blurSearch();
				this.ircPanel.show();
				return true;
			}
			if (Ui.inside(mouseX, mouseY, designWidth - 69.0F, designHeight - 55.0F, 55, 41)) {
				this.musicPlayer.blurSearch();
				if (this.configScreen == null) {
					this.configScreen = new SkyRatConfigScreen(designWidth, designHeight);
				} else {
					// ConfigScreen arrived in children after the buttons; its own
					// bounds cover the options icon, so this is only the original
					// More-button toggle path for a popover that is already gone.
					this.configScreen = null;
				}
				return true;
			}
		}

		if (this.musicPlayer.isAvailable(designWidth, designHeight)
				&& this.musicPlayer.contains(mouseX, mouseY)) {
			this.ircPanel.blurInput();
			this.musicMouseCapture = true;
			this.musicPlayer.mouseClicked(mouseX, mouseY, event.isRightMouse(), designWidth, designHeight);
			return true;
		}
		this.musicPlayer.blurSearch();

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
					int rowTop = panel.y + HEADER_HEIGHT - panel.scroll + index * ROW_HEIGHT;
					if (mouseY >= rowTop && mouseY < rowTop + ROW_HEIGHT
							&& rowTop + ROW_HEIGHT > panel.y + HEADER_HEIGHT && rowTop < panel.y + PANEL_HEIGHT) {
						SkyRatModule module = panel.modules.get(index);
						if (event.isRightMouse()) {
							this.settingsOverlay = new SkyRatSettingsOverlay(this, module);
						} else {
							panel.pressedRow = index;
							module.toggle();
						}
						return true;
					}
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
		for (CategoryPanel panel : this.panels) {
			panel.pressedRow = -1;
		}
		if (this.ircMouseCapture) {
			this.ircMouseCapture = false;
			this.ircPanel.mouseReleased();
			return true;
		}
		if (this.musicMouseCapture) {
			this.musicMouseCapture = false;
			this.musicPlayer.mouseReleased();
			return true;
		}
		if (this.settingsOverlay != null) {
			this.settingsOverlay.mouseReleased();
			return true;
		}
		this.draggingPanel = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.ircMouseCapture) {
			float mouseX = Ui.toDesignX(this.mc, event.x());
			float mouseY = Ui.toDesignY(this.mc, event.y());
			this.ircPanel.mouseDragged(mouseX, mouseY,
					this.mc.getWindow().getScreenWidth(), this.mc.getWindow().getScreenHeight());
			return true;
		}
		if (this.musicMouseCapture) {
			float mouseX = Ui.toDesignX(this.mc, event.x());
			float mouseY = Ui.toDesignY(this.mc, event.y());
			this.musicPlayer.mouseDragged(mouseX, mouseY,
					this.mc.getWindow().getScreenWidth(), this.mc.getWindow().getScreenHeight());
			return true;
		}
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
		float mouseX = Ui.toDesignX(this.mc, x);
		float mouseY = Ui.toDesignY(this.mc, y);
		if (this.configScreen != null && this.configScreen.contains(mouseX, mouseY)) {
			this.configScreen.mouseScrolled(mouseX, mouseY, scrollY);
			return true;
		}
		if (this.ircPanel.isVisible() && this.ircPanel.contains(mouseX, mouseY)) {
			return true;
		}
		int screenWidth = this.mc.getWindow().getScreenWidth();
		int screenHeight = this.mc.getWindow().getScreenHeight();
		if (this.musicPlayer.isAvailable(screenWidth, screenHeight)
				&& this.musicPlayer.contains(mouseX, mouseY)) {
			this.musicPlayer.mouseScrolled(mouseX, mouseY, scrollY);
			return true;
		}
		if (!this.interactive()) {
			return true;
		}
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

		if (this.settingsOverlay != null) {
			this.settingsOverlay.keyPressed(event);
			if (escape) {
				this.settingsOverlay.requestClose();
				this.toggleScreenAnimation();
				return true;
			}
			if (guiKey) {
				// Sigma only handles its ClickGUI binding while no setting group is open.
				return true;
			}
			return true;
		}
		boolean configEditing = this.configScreen != null && this.configScreen.isEditing();
		boolean configHandled = configEditing && this.configScreen.keyPressed(event);
		boolean ircFocused = this.ircPanel.isVisible() && this.ircPanel.isInputFocused();
		boolean ircHandled = !configEditing && this.ircPanel.isVisible() && this.ircPanel.keyPressed(event);
		int screenWidth = this.mc.getWindow().getScreenWidth();
		int screenHeight = this.mc.getWindow().getScreenHeight();
		boolean musicFocused = this.musicPlayer.isAvailable(screenWidth, screenHeight)
				&& this.musicPlayer.isSearchFocused();
		boolean musicHandled = !configEditing && !ircFocused && musicFocused
				&& this.musicPlayer.keyPressed(event);
		if (escape) {
			this.toggleScreenAnimation();
			return true;
		}
		if (guiKey) {
			// A focused TextField (profile rename, IRC message or music search)
			// blocks the ClickGUI binding in ClickGuiScreen.keyPressed.
			if (configEditing || ircFocused || musicFocused) {
				return true;
			}
			this.toggleScreenAnimation();
			return true;
		}
		if (configHandled || ircHandled || musicHandled) {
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
		if (this.configScreen != null && this.configScreen.charTyped(event)) {
			return true;
		}
		if (this.ircPanel.isVisible() && this.ircPanel.charTyped(event)) {
			return true;
		}
		int screenWidth = this.mc.getWindow().getScreenWidth();
		int screenHeight = this.mc.getWindow().getScreenHeight();
		if (this.musicPlayer.isAvailable(screenWidth, screenHeight) && this.musicPlayer.charTyped(event)) {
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
		private final float[] hoverProgress;
		private int hoveredRow = -1;
		private int pressedRow = -1;
		private int scroll;
		private float scrollFade;
		private long scrollShownUntil;

		private CategoryPanel(String category, int x, int y, List<SkyRatModule> modules) {
			this.category = category;
			this.x = x;
			this.y = y;
			this.modules = modules;
			this.hoverProgress = new float[modules.size()];
		}
	}
}
