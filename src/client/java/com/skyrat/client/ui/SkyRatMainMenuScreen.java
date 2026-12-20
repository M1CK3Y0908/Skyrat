package com.skyrat.client.ui;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.realmsclient.RealmsMainScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

/**
 * SigmaClient's Jello mode main menu (MainMenuScreen + JelloMainMenu). Layout,
 * background layers, bubbles, button hover behaviour, the exit transition and
 * the changelog overlay follow the original classes.
 */
public final class SkyRatMainMenuScreen extends Screen {
	private static final String COPYRIGHT = "© Sigma Prod";
	private static final String VERSION_TEXT = "Jello for Sigma 5.1.1b16  -  1.7.2 to 1.21.11";
	private static final String[] GOODBYE_TITLES = {
			"Goodbye.", "See you soon.", "Bye!", "Au revoir", "See you!", "Ciao!", "Adios", "Farewell",
			"See you later!", "Have a good day!", "See you arround.", "See you tomorrow!", "Goodbye, friend.",
			"Logging out.", "Signing off!", "Shutting down.", "Was good to see you!"
	};
	private static final String[] GOODBYE_MESSAGES = {
			"The two hardest things to say in life are hello for the first time and goodbye for the last.",
			"Don’t cry because it’s over, smile because it happened.",
			"It’s time to say goodbye, but I think goodbyes are sad and I’d much rather say hello. Hello to a new adventure.",
			"We’ll meet again, Don’t know where, don’t know when, But I know we’ll meet again, some sunny day.",
			"This is not a goodbye but a 'see you soon'.",
			"You are my hardest goodbye.",
			"Goodbyes are not forever, are not the end; it simply means I’ll miss you until we meet again.",
			"Good friends never say goodbye. They simply say \"See you soon\".",
			"Every goodbye always makes the next hello closer.",
			"Where's the good in goodbye?",
			"And I'm sorry, so sorry. But, I have to say goodbye."
	};

	private final Minecraft minecraft = Minecraft.getInstance();
	private final Random random = new Random();
	private final List<Bubble> bubbles = new ArrayList<>();
	private final IconButton[] icons = new IconButton[5];
	private final TextButton exitButton = new TextButton("Exit", 30, 24, 50, 50, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.4F));
	private final TextButton switchButton = new TextButton("Switch", 220, 24, 50, 50, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.7F));
	private final TextButton changelogButton = new TextButton("Changelog", 90, 24, 110, 50, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.7F));

	private final UiAnim transition = new UiAnim(200, 200, UiAnim.Direction.BACKWARDS);
	private final UiAnim goodbyeAnim = new UiAnim(200, 200, UiAnim.Direction.BACKWARDS);
	private final UiAnim changelogAnim = new UiAnim(380, 200, UiAnim.Direction.BACKWARDS);

	private final List<ChangelogEntry> changelogEntries = new ArrayList<>();
	private int changelogScroll;
	private int changelogContentHeight;
	private long changelogScrollShownUntil;
	private float changelogScrollFade;
	private boolean changelogOpen;
	private boolean exitTransition;
	private long stopAt;
	private boolean changelogLoaded;

	private boolean bubblesBuilt;
	private int bubblesWidth;
	private int bubblesHeight;
	private int mouseDesignX;
	private int mouseDesignY;
	private float frameFactor;
	private long lastFrameNanos;
	private float offsetX;
	private float offsetY;
	private boolean offsetsInitialized;
	private String notice;
	private long noticeUntil;
	private String goodbyeTitle;
	private String goodbyeMessage;

	public SkyRatMainMenuScreen() {
		super(Component.literal("Main Screen"));
		this.icons[0] = new IconButton("Singleplayer", Ui.ICON_SINGLEPLAYER, 128);
		this.icons[1] = new IconButton("Multiplayer", Ui.ICON_MULTIPLAYER, 128);
		this.icons[2] = new IconButton("Realms", Ui.ICON_REALMS, 128);
		this.icons[3] = new IconButton("Options", Ui.ICON_OPTIONS, 128);
		this.icons[4] = new IconButton("Alt Manager", Ui.ICON_ALT, 128);
		this.goodbyeTitle = GOODBYE_TITLES[this.random.nextInt(GOODBYE_TITLES.length)];
		this.goodbyeMessage = GOODBYE_MESSAGES[this.random.nextInt(GOODBYE_MESSAGES.length)];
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
		// The whole main menu background is drawn in extractRenderState.
	}

	private int designWidth() {
		return this.minecraft.getWindow().getScreenWidth();
	}

	private int designHeight() {
		return this.minecraft.getWindow().getScreenHeight();
	}

	private float uiScale() {
		return Ui.screenScale(this.minecraft);
	}

	private void rebuildBubbles(int width, int height) {
		this.bubbles.clear();
		int count = width * height / 14000;
		for (int i = 0; i < count; i++) {
			int x = this.random.nextInt(Math.max(1, width));
			int y = this.random.nextInt(Math.max(1, height));
			int radius = 7 + this.random.nextInt(5);
			int vx = (1 + this.random.nextInt(4)) * (this.random.nextBoolean() ? 1 : -1);
			int vy = 1 + this.random.nextInt(2);
			this.bubbles.add(new Bubble(x, y, radius, vx, vy, this.random));
		}
		this.bubblesBuilt = true;
		this.bubblesWidth = width;
		this.bubblesHeight = height;
	}

	@Override
	public void tick() {
		if (this.stopAt > 0L && Util.getMillis() >= this.stopAt) {
			this.stopAt = 0L;
			this.minecraft.stop();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		Minecraft mc = this.minecraft;
		int width = this.designWidth();
		int height = this.designHeight();
		if (width <= 0 || height <= 0) {
			return;
		}
		if (!this.bubblesBuilt || this.bubblesWidth != width || this.bubblesHeight != height) {
			this.rebuildBubbles(width, height);
		}

		long nowNanos = System.nanoTime();
		if (this.lastFrameNanos != 0L) {
			float elapsed = (nowNanos - this.lastFrameNanos) / 1.810361E7F / 2.0F;
			this.frameFactor = Math.max(0.0F, Math.min(10.0F, elapsed));
		}
		this.lastFrameNanos = nowNanos;

		float scale = this.uiScale();
		this.mouseDesignX = (int) (graphics.mouseX() / scale);
		this.mouseDesignY = (int) (graphics.mouseY() / scale);
		float changelogProgress = this.changelogAnim.calcPercent();
		float transitionPercent = this.transition.getDirection() == UiAnim.Direction.BACKWARDS
				? UiMath.easeInCubic(this.transition.calcPercent())
				: UiMath.easeOutCubic(this.transition.calcPercent());
		float menuAlpha = 1.0F - transitionPercent;
		boolean menuActive = transitionPercent <= 0.001F && !this.exitTransition;
		boolean changelogVisible = changelogProgress > 0.001F && transitionPercent > 0.001F;

		Ui.pushScaled(graphics, scale);

		float targetOffsetX = this.mouseDesignX / (float) width * -114.0F;
		float targetOffsetY = -this.mouseDesignY;
		if (!this.offsetsInitialized) {
			this.offsetX = targetOffsetX;
			this.offsetY = targetOffsetY;
			this.offsetsInitialized = true;
		} else {
			float smooth = Math.max(0.35F, Math.min(0.85F, this.frameFactor * 1.35F));
			this.offsetX += (targetOffsetX - this.offsetX) * smooth;
			this.offsetY += (targetOffsetY - this.offsetY) * smooth;
		}

		float parallax = 0.5F - this.offsetY / width * -1.0F;
		float bgWidth = 600.0F * width / 1920.0F;
		float midWidth = 450.0F * width / 1920.0F;

		Ui.blit(graphics, Ui.BACKGROUND, this.offsetY - bgWidth * parallax, this.offsetX,
				width * 2.0F + bgWidth, height + 114.0F, Ui.WHITE);
		Ui.blit(graphics, Ui.MIDDLE, this.offsetY - midWidth * parallax, this.offsetX,
				width * 2.0F + midWidth, height + 114.0F, Ui.WHITE);

		for (Bubble bubble : this.bubbles) {
			bubble.update(this.frameFactor, this.mouseDesignX, this.mouseDesignY, width, height);
			bubble.draw(graphics);
		}

		Ui.blit(graphics, Ui.FOREGROUND, this.offsetY, this.offsetX, width * 2.0F, height + 114.0F, Ui.WHITE);
		if (transitionPercent > 0.0F) {
			Ui.blit(graphics, Ui.PANORAMA, this.offsetY, this.offsetX - 50.0F, width * 2.0F, height + 200.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, transitionPercent));
			Ui.rect(graphics, 0.0F, 0.0F, width, height,
					Ui.applyAlpha(Ui.DEEP_TEAL, transitionPercent * 0.3F));
		}

		if (menuAlpha > 0.0001F) {
			this.drawMainMenu(graphics, width, height, menuAlpha, menuActive, transitionPercent);
		}

		this.loadChangelog();
		this.updateChangelogEntryAnimations();
		if (changelogVisible) {
			this.drawChangelog(graphics, width, height, changelogProgress);
		}

		if (this.goodbyeAnim.getDirection() == UiAnim.Direction.FORWARDS) {
			float alpha = this.goodbyeAnim.calcPercent();
			UiFont.text(graphics, mc, UiFont.MEDIUM_50, this.goodbyeTitle, width / 2.0F, height / 2.0F - 30.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.CENTER, UiFont.V.CENTER, false);
			UiFont.text(graphics, mc, UiFont.LIGHT_18, "\"" + this.goodbyeMessage + "\"", width / 2.0F,
					height / 2.0F + 30.0F, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha * 0.5F),
					UiFont.H.CENTER, UiFont.V.CENTER, false);
		}

		this.drawNotice(graphics, width, height);

		Ui.popScaled(graphics);
	}

	private void drawMainMenu(GuiGraphicsExtractor graphics, int width, int height, float alpha, boolean menuActive,
			float transitionPercent) {
		Minecraft mc = this.minecraft;
		float menuScale = 1.0F - 0.07F * transitionPercent;

		graphics.pose().pushMatrix();
		graphics.pose().translate(width / 2.0F, height / 2.0F);
		graphics.pose().scale(menuScale, menuScale);
		graphics.pose().translate(-width / 2.0F, -height / 2.0F);

		// Logo (JelloMainMenu.draw).
		boolean hidpi = mc.getWindow().getWidth() > mc.getWindow().getScreenWidth();
		Identifier logo = hidpi ? Ui.LOGO_2X : Ui.LOGO;
		Ui.blit(graphics, logo, width / 2.0F - 168.0F, height / 2.0F - 178.0F, 336.0F, 178.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));

		for (IconButton icon : this.icons) {
			icon.position(width, height);
			this.drawIcon(graphics, icon, alpha, menuActive);
		}

		this.exitButton.draw(graphics, mc, alpha, this.mouseDesignX, this.mouseDesignY, menuActive);
		this.switchButton.draw(graphics, mc, alpha, this.mouseDesignX, this.mouseDesignY, menuActive);
		this.changelogButton.draw(graphics, mc, alpha, this.mouseDesignX, this.mouseDesignY, menuActive);

		// Copyright and version (top-left aligned, shadowed).
		int bottomY = height - 31;
		this.drawShadowedText(graphics, COPYRIGHT, 10.0F, bottomY, alpha);
		int versionWidth = UiFont.width(mc, UiFont.LIGHT_20, VERSION_TEXT);
		this.drawShadowedText(graphics, VERSION_TEXT, width - versionWidth - 9.0F, bottomY, alpha);

		graphics.pose().popMatrix();
	}

	private void drawShadowedText(GuiGraphicsExtractor graphics, String text, float x, float y, float alpha) {
		// ModernUI-style soft shadow: accumulate a small Gaussian-like footprint
		// around the glyphs instead of drawing a single hard offset copy. The text
		// itself follows the ModernUI-style AWT glyph path (see AwtGlyphProvider).
		for (int ox = -2; ox <= 2; ox++) {
			for (int oy = -2; oy <= 2; oy++) {
				UiFont.text(graphics, this.minecraft, UiFont.LIGHT_20, text, x + ox, y + oy,
						Ui.applyAlpha(Ui.DEEP_TEAL, alpha * 0.012F));
			}
		}
		// Keep the glyphs in a later GUI stratum so the accumulated shadow
		// cannot be sorted over the foreground text.
		graphics.nextStratum();
		UiFont.text(graphics, this.minecraft, UiFont.LIGHT_20, text, x, y,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));
	}

	private void drawIcon(GuiGraphicsExtractor graphics, IconButton icon, float alpha, boolean menuActive) {
		Minecraft mc = this.minecraft;
		boolean hovered = menuActive && Ui.inside(this.mouseDesignX, this.mouseDesignY, icon.x, icon.y, icon.width, icon.height);
		icon.hover.changeDirection(hovered ? UiAnim.Direction.FORWARDS : UiAnim.Direction.BACKWARDS);
		float percent = icon.hover.calcPercent();
		float hoverValue = icon.hover.getDirection() == UiAnim.Direction.FORWARDS
				? UiMath.smoothInterpolate(percent, 0.24F, 0.88F, 0.3F, 1.0F)
				: UiMath.smoothInterpolate(percent, 0.45F, 0.02F, 0.59F, 0.28F);

		int scaledWidth = (int) (icon.width * (1.0D + hoverValue * 0.2D));
		int scaledHeight = (int) (icon.height * (1.0D + hoverValue * 0.2D));
		int drawX = icon.x - (scaledWidth - icon.width) / 2;
		int drawY = (int) ((double) (icon.y - (scaledHeight - icon.height) / 2)
				- (double) ((float) (icon.height / 2) * hoverValue) * 0.2D);

		Ui.blit(graphics, Ui.ICON_SHADOW, drawX - 85.0F, drawY - 85.0F, scaledWidth + 170.0F, scaledHeight + 170.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, percent * 0.7F * alpha));
		Ui.blit(graphics, icon.texture, drawX, drawY, scaledWidth, scaledHeight,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));

		if (hoverValue > 0.0F) {
			String label = icon.name;
			int textWidth = UiFont.width(mc, UiFont.LIGHT_25, label);
			float labelScale = 0.8F + hoverValue * 0.2F;
			float pivotX = icon.x + icon.width / 2.0F - textWidth / 2.0F;
			float pivotY = icon.y + icon.height - 40.0F;

			graphics.pose().pushMatrix();
			graphics.pose().translate(pivotX, pivotY);
			graphics.pose().scale(labelScale, labelScale);

			float shadowX = (1.0F - labelScale) * textWidth / 2.0F + 1.0F - textWidth / 2.0F;
			Ui.blit(graphics, Ui.ICON_SHADOW, shadowX, UiFont.LIGHT_25.lineHeight() / 3.0F, textWidth * 2.0F,
					UiFont.LIGHT_25.lineHeight() * 3.0F, Ui.applyAlpha(Ui.WHITE, hoverValue * 0.6F * alpha));
			UiFont.text(graphics, mc, UiFont.LIGHT_25, label, (1.0F - labelScale) * textWidth / 2.0F + 1.0F, 40.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, hoverValue * 0.6F * alpha), UiFont.H.CENTER, UiFont.V.CENTER,
					false);
			graphics.pose().popMatrix();
		}
	}

	private void drawNotice(GuiGraphicsExtractor graphics, int width, int height) {
		long now = Util.getMillis();
		if (this.notice == null || now >= this.noticeUntil) {
			return;
		}
		long remaining = this.noticeUntil - now;
		float alpha = Math.min(1.0F, remaining / 400.0F);
		UiFont.text(graphics, this.minecraft, UiFont.LIGHT_25, this.notice, width / 2.0F, height - 64.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha * 0.85F), UiFont.H.CENTER, UiFont.V.TOP, false);
	}

	private void showNotice(String text) {
		this.notice = text;
		this.noticeUntil = Util.getMillis() + 2600L;
	}

	private void playClick() {
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
	}

	private void openChangelog() {
		this.changelogOpen = true;
		this.transition.changeDirection(UiAnim.Direction.FORWARDS);
		this.changelogAnim.changeDirection(UiAnim.Direction.FORWARDS);
	}

	private void closeChangelog() {
		if (!this.changelogOpen && this.changelogAnim.getDirection() == UiAnim.Direction.BACKWARDS) {
			return;
		}
		this.changelogOpen = false;
		this.transition.changeDirection(UiAnim.Direction.BACKWARDS);
		this.changelogAnim.changeDirection(UiAnim.Direction.BACKWARDS);
	}

	private void startExit() {
		if (this.exitTransition) {
			return;
		}
		this.exitTransition = true;
		this.transition.changeDirection(UiAnim.Direction.FORWARDS);
		this.goodbyeAnim.changeDirection(UiAnim.Direction.FORWARDS);
		this.stopAt = Util.getMillis() + 2000L;
	}

	private void loadChangelog() {
		if (this.changelogLoaded) {
			return;
		}
		this.changelogLoaded = true;
		try (InputStream stream = SkyRatMainMenuScreen.class.getResourceAsStream("/assets/skyrat/ui/changelog.json")) {
			if (stream == null) {
				return;
			}
			JsonArray array = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
			for (JsonElement element : array) {
				if (!element.isJsonObject()) {
					continue;
				}
				JsonObject object = element.getAsJsonObject();
				String title = object.has("title") ? object.get("title").getAsString() : "";
				List<String> changes = new ArrayList<>();
				if (object.has("changes")) {
					for (JsonElement change : object.getAsJsonArray("changes")) {
						changes.add(change.getAsString());
					}
				}
				this.changelogEntries.add(new ChangelogEntry(title, changes));
			}
			int height = 75;
			for (ChangelogEntry entry : this.changelogEntries) {
				height += 55 + entry.changes.size() * 22 + 75;
			}
			this.changelogContentHeight = height;
		} catch (Exception exception) {
			this.changelogEntries.clear();
			this.changelogContentHeight = 0;
		}
	}

	private void updateChangelogEntryAnimations() {
		if (this.changelogOpen) {
			for (ChangelogEntry entry : this.changelogEntries) {
				entry.animation.changeDirection(UiAnim.Direction.FORWARDS);
				if (entry.animation.calcPercent() < 0.5F) {
					break;
				}
			}
		} else {
			for (ChangelogEntry entry : this.changelogEntries) {
				entry.animation.changeDirection(UiAnim.Direction.BACKWARDS);
			}
		}
	}

	private void drawChangelog(GuiGraphicsExtractor graphics, int width, int height, float progress) {
		this.loadChangelog();
		Minecraft mc = this.minecraft;
		int panelX = 100;
		int panelY = 200;
		int panelWidth = width - 200;
		int panelHeight = height - 200;
		int viewHeight = Math.max(1, panelHeight);
		int maxScroll = Math.max(0, this.changelogContentHeight - viewHeight);
		this.changelogScroll = UiMath.clampInt(this.changelogScroll, 0, maxScroll);

		float fadeFactor = this.changelogOpen
				? UiMath.smoothInterpolate(progress, 0.17F, 1.0F, 0.51F, 1.0F)
				: 1.0F;
		graphics.pose().pushMatrix();
		graphics.pose().translate(0.0F, 150.0F * (1.0F - fadeFactor));

		UiFont.text(graphics, mc, UiFont.LIGHT_36, "Changelog", 100.0F, 100.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, progress));
		UiFont.text(graphics, mc, UiFont.LIGHT_25, "You're currently using Sigma 5.1.1b16", 100.0F, 150.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.6F * progress));

		Ui.scissor(graphics, panelX, panelY, panelX + panelWidth, panelY + panelHeight);
		int contentY = 75 - this.changelogScroll;
		for (ChangelogEntry entry : this.changelogEntries) {
			float entryPercent = entry.animation.calcPercent();
			float entryFade = UiMath.smoothInterpolate(entryPercent, 0.17F, 1.0F, 0.51F, 1.0F);
			float entrySlide = 100.0F * (1.0F - entryFade);
			float entryAlpha = progress * entryPercent;
			int y = panelY + contentY;
			UiFont.text(graphics, mc, UiFont.MEDIUM_40, entry.title, panelX, y + entrySlide,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, entryAlpha));
			int changeY = y + 55;
			for (String change : entry.changes) {
				UiFont.text(graphics, mc, UiFont.LIGHT_20, " - " + change, panelX, changeY + entrySlide,
						Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.8F * entryAlpha));
				changeY += 22;
			}
			contentY += 55 + entry.changes.size() * 22 + 75;
		}
		graphics.disableScissor();

		if (maxScroll > 0) {
			int scrollbarX = panelX + panelWidth - 16;
			int scrollbarY = panelY + 5;
			int scrollbarHeight = panelHeight - 10;
			boolean mouseOverBar = Ui.inside(this.mouseDesignX, this.mouseDesignY, scrollbarX, scrollbarY, 11, scrollbarHeight);
			boolean show = mouseOverBar || Util.getMillis() < this.changelogScrollShownUntil;
			this.changelogScrollFade = UiMath.clamp(this.changelogScrollFade + (show ? 0.05F : -0.05F), 0.0F, 1.0F);
			if (this.changelogScrollFade > 0.01F) {
				Ui.scrollbar(graphics, scrollbarX, scrollbarY, 11, scrollbarHeight, this.changelogScrollFade,
						viewHeight, this.changelogContentHeight, this.changelogScroll, mouseOverBar);
			}
		}
		graphics.pose().popMatrix();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!event.isLeftMouse() && !event.isRightMouse()) {
			return false;
		}
		float mouseX = Ui.toDesignX(this.minecraft, event.x());
		float mouseY = Ui.toDesignY(this.minecraft, event.y());
		int width = this.designWidth();
		int height = this.designHeight();
		float progress = this.transition.getDirection() == UiAnim.Direction.BACKWARDS
				? UiMath.easeInCubic(this.transition.calcPercent())
				: UiMath.easeOutCubic(this.transition.calcPercent());
		boolean menuActive = progress <= 0.001F && !this.exitTransition;

		if (this.changelogOpen) {
			// The changelog panel sits above the main menu; clicks outside it close the overlay.
			return true;
		}
		if (!menuActive) {
			return false;
		}

		if (this.exitButton.contains(mouseX, mouseY)) {
			this.startExit();
			return true;
		}
		if (this.switchButton.contains(mouseX, mouseY)) {
			this.playClick();
			this.showNotice("Switch screen is not available yet.");
			return true;
		}
		if (this.changelogButton.contains(mouseX, mouseY)) {
			this.openChangelog();
			return true;
		}

		for (IconButton icon : this.icons) {
			icon.position(width, height);
			if (Ui.inside(mouseX, mouseY, icon.x, icon.y, icon.width, icon.height)) {
				if (icon.name.equals("Singleplayer")) {
					this.playClick();
					this.minecraft.gui.setScreen(new SelectWorldScreen(this));
				} else if (icon.name.equals("Multiplayer")) {
					this.playClick();
					this.minecraft.gui.setScreen(this.minecraft.options.skipMultiplayerWarning
							? new JoinMultiplayerScreen(this)
							: new SafetyScreen(this));
				} else if (icon.name.equals("Realms")) {
					this.playClick();
					this.minecraft.gui.setScreen(new RealmsMainScreen(this));
				} else if (icon.name.equals("Options")) {
					this.playClick();
					this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options));
				} else {
					this.playClick();
					this.showNotice("Alt Manager is not available yet.");
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		float mouseX = Ui.toDesignX(this.minecraft, x);
		float mouseY = Ui.toDesignY(this.minecraft, y);
		int width = this.designWidth();
		int height = this.designHeight();
		if (this.changelogAnim.calcPercent() > 0.001F && Ui.inside(mouseX, mouseY, 100.0F, 200.0F, width - 200.0F, height - 200.0F)) {
			int viewHeight = Math.max(1, height - 200);
			int maxScroll = Math.max(0, this.changelogContentHeight - viewHeight);
			this.changelogScroll = UiMath.clampInt(this.changelogScroll - (int) Math.round(scrollY * 35.0D), 0, maxScroll);
			this.changelogScrollShownUntil = Util.getMillis() + 500L;
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isEscape()) {
			if (this.exitTransition) {
				return true;
			}
			if (this.changelogOpen || this.transition.getDirection() == UiAnim.Direction.FORWARDS) {
				this.closeChangelog();
				return true;
			}
			return true;
		}
		return super.keyPressed(event);
	}

	private final class IconButton {
		private final String name;
		private final Identifier texture;
		private final int width;
		private final int height;
		private final UiAnim hover = new UiAnim(160, 140, UiAnim.Direction.BACKWARDS);
		private int x;
		private int y;

		private IconButton(String name, Identifier texture, int size) {
			this.name = name;
			this.texture = texture;
			this.width = size;
			this.height = size;
		}

		private void position(int screenWidth, int screenHeight) {
			int index = 0;
			for (int i = 0; i < SkyRatMainMenuScreen.this.icons.length; i++) {
				if (SkyRatMainMenuScreen.this.icons[i] == this) {
					index = i;
					break;
				}
			}
			this.x = screenWidth / 2 - 305 + index * 128 + index * -6;
			this.y = screenHeight / 2 + 14;
		}
	}

	private final class TextButton {
		private final String label;
		private final int x;
		private final int y;
		private final int width;
		private final int height;
		private final int color;
		private final UiAnim line;

		private TextButton(String label, int x, int y, int width, int height, int color) {
			this.label = label;
			this.x = x;
			this.y = y;
			this.width = width;
			this.height = height;
			this.color = color;
			int duration = (int) (210.0D * Math.sqrt(width / 242.0F));
			this.line = new UiAnim(Math.max(1, duration), Math.max(1, duration));
		}

		private boolean contains(float mouseX, float mouseY) {
			return Ui.inside(mouseX, mouseY, this.x, this.y, this.width, this.height);
		}

		private void draw(GuiGraphicsExtractor graphics, Minecraft mc, float alpha, float mouseX, float mouseY,
				boolean menuActive) {
			boolean hovered = menuActive && this.contains(mouseX, mouseY);
			this.line.changeDirection(hovered ? UiAnim.Direction.FORWARDS : UiAnim.Direction.BACKWARDS);
			float centerX = this.x + this.width / 2.0F;
			float centerY = this.y + this.height / 2.0F;
			UiFont.text(graphics, mc, UiFont.LIGHT_20, this.label, centerX, centerY,
					Ui.applyAlpha(this.color, alpha), UiFont.H.CENTER, UiFont.V.CENTER, false);
			float linePercent = (float) Math.pow(this.line.calcPercent(), 3.0D);
			if (linePercent > 0.0F) {
				int textWidth = UiFont.width(mc, UiFont.LIGHT_20, this.label);
				float half = textWidth / 2.0F * linePercent;
				Ui.roundRect(graphics, centerX - half, centerY + 18.0F, half * 2.0F, 2.0F, 0.0F,
						Ui.applyAlpha(this.color, alpha));
			}
		}
	}

	private static final class ChangelogEntry {
		private final String title;
		private final List<String> changes;
		private final UiAnim animation = new UiAnim(370, 150, UiAnim.Direction.BACKWARDS);

		private ChangelogEntry(String title, List<String> changes) {
			this.title = title;
			this.changes = changes;
		}
	}

	private static final class Bubble {
		private float x;
		private float y;
		private float vx;
		private float vy;
		private final float homeVx;
		private final float homeVy;
		private final float radius;
		private float proximity;

		private Bubble(float x, float y, float radius, float vx, float vy, Random random) {
			this.x = x;
			this.y = y;
			this.radius = radius;
			this.vx = vx;
			this.vy = vy;
			this.homeVx = vx;
			this.homeVy = vy;
		}

		private void update(float factor, float mouseX, float mouseY, int width, int height) {
			this.x += this.vx * factor;
			this.y += this.vy * factor;
			if (this.x + this.radius < 0.0F) {
				this.x = width;
			} else if (this.x > width) {
				this.x = -this.radius;
			}
			if (this.y + this.radius < 0.0F) {
				this.y = height;
			} else if (this.y > height) {
				this.y = -this.radius;
			}
			float dx = this.x - mouseX;
			float dy = this.y - mouseY;
			float distance = (float) Math.sqrt(dx * dx + dy * dy);
			float radiusLimit = 114.0F;
			this.proximity = Math.max(0.0F, 1.0F - distance / radiusLimit);
			if (distance >= radiusLimit) {
				this.vx -= (this.vx - this.homeVx) * 0.05F * factor;
				this.vy -= (this.vy - this.homeVy) * 0.05F * factor;
			} else if (distance > 0.001F) {
				float half = distance / 2.0F;
				float nx = dx / half;
				float ny = dy / half;
				this.vx += nx / (1.0F + this.proximity) * factor;
				this.vy += ny / (1.0F + this.proximity) * factor;
			}
		}

		private void draw(GuiGraphicsExtractor graphics) {
			float alpha = 0.07F + Math.max(0.0F, this.proximity) * 0.3F;
			Ui.circle(graphics, this.x, this.y, this.radius - 1.0F, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));
		}
	}
}
