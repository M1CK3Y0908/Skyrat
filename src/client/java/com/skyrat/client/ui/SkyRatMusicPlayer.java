package com.skyrat.client.ui;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/**
 * SigmaClient's 800 x 600 Jello MusicPlayer shell. The dark main/sidebar
 * panels, Jello music logo, Search page, tab list, artwork, status strip,
 * playback controls, repeat button, volume slider, spectrum button, progress
 * strip and small time labels are ported from the original. Network-backed
 * Netease/YouTube content is intentionally not loaded, so source tabs show the
 * original empty content panel.
 */
public final class SkyRatMusicPlayer {
	public static final int WIDTH = 800;
	public static final int HEIGHT = 600;
	private static final int SIDEBAR_WIDTH = 250;
	private static final int CONTENT_WIDTH = 550;
	private static final int CONTENT_HEIGHT = 506;
	private static final int TABS_Y = 78;
	private static final int TABS_HEIGHT = 352;
	private static final int TAB_HEIGHT = 40;
	private static final int CONTROLS_Y = 506;
	private static final int CONTROLS_HEIGHT = 94;
	private static final int TITLE_HEIGHT = 64;
	private static final int MAIN_BG = 0xFF262626;
	private static final int SIDEBAR_BG = 0xFF000000;
	private static final String[] TABS = {
			"Search",
			"Local Music",
			"\u7F51\u6613\u4E91\u70ED\u6B4C",
			"\u7F51\u6613\u4E91\u65B0\u6B4C",
			"Wuthering Waves"
	};

	private final Minecraft mc = Minecraft.getInstance();
	private int x = 875;
	private int y = 55;
	private int selectedTab;
	private String searchText = "";
	private int searchCursor;
	private int searchSelection;
	private boolean searchFocused;
	private float searchFocusProgress;
	private int repeatMode = 1;
	private float volume = 0.5F;
	private boolean volumeDragging;
	private boolean dragging;
	private float dragOffsetX;
	private float dragOffsetY;
	private boolean spectrumEnabled = true;
	private final UiAnim spectrumHoverAnim = new UiAnim(100, 100);
	private final UiAnim edgeAnim = new UiAnim(80, 150, UiAnim.Direction.BACKWARDS);
	private final float[] iconHoverProgress = new float[3];
	private final boolean[] iconHovered = new boolean[3];

	public int x() {
		return this.x;
	}

	public int y() {
		return this.y;
	}

	public boolean isAvailable(int screenWidth, int screenHeight) {
		return screenWidth > WIDTH && screenHeight > HEIGHT;
	}

	public boolean isSearchFocused() {
		return this.searchFocused;
	}

	public void blurSearch() {
		this.searchFocused = false;
		this.searchSelection = this.searchCursor;
	}

	public boolean contains(float mouseX, float mouseY) {
		return Ui.inside(mouseX, mouseY, this.x, this.y, WIDTH, HEIGHT);
	}

	private int playX() {
		return this.x + 506;
	}

	private int playY() {
		return this.y + 533;
	}

	private int backwardsX() {
		return this.x + 392;
	}

	private int backwardsY() {
		return this.y + 529;
	}

	private int forwardsX() {
		return this.x + 620;
	}

	private int forwardsY() {
		return this.y + 529;
	}

	private int volumeX() {
		return this.x + 781;
	}

	private int volumeY() {
		return this.y + 520;
	}

	private int repeatX() {
		return this.x + 264;
	}

	private int repeatY() {
		return this.y + 540;
	}

	public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int screenWidth, int screenHeight,
			float partialTicks) {
		if (!this.isAvailable(screenWidth, screenHeight)) {
			return;
		}
		if (this.x >= screenWidth || this.y >= screenHeight || this.x + WIDTH <= 0 || this.y + HEIGHT <= 0) {
			return;
		}
		this.updateHover(mouseX, mouseY);
		// MusicPlayer.draw dims the whole player while it hangs over the right
		// window edge (field20873, 80/150ms).
		this.edgeAnim.changeDirection(this.x + WIDTH > screenWidth && !this.dragging
				? UiAnim.Direction.FORWARDS
				: UiAnim.Direction.BACKWARDS);
		float alpha = partialTicks * (0.5F + (1.0F - this.edgeAnim.calcPercent()) * 0.5F);
		this.searchFocusProgress += ((this.searchFocused ? 1.0F : 0.0F) - this.searchFocusProgress) / 2.0F;

		// MusicPlayer.draw: dark main area, black sidebar, then the artwork strip.
		Ui.rect(graphics, this.x + SIDEBAR_WIDTH, this.y, CONTENT_WIDTH, CONTENT_HEIGHT,
				Ui.applyAlpha(MAIN_BG, 0.8F * alpha));
		Ui.rect(graphics, this.x, this.y, SIDEBAR_WIDTH, CONTENT_HEIGHT,
				Ui.applyAlpha(SIDEBAR_BG, 0.95F * alpha));

		this.drawBottomStrip(graphics, alpha);
		this.drawTimes(graphics, alpha);

		UiFont.text(graphics, this.mc, UiFont.LIGHT_40, "Jello", this.x + 55.0F, this.y + 20.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.LEFT, UiFont.V.TOP, false);
		UiFont.text(graphics, this.mc, UiFont.LIGHT_20, "music", this.x + 135.0F, this.y + 40.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.LEFT, UiFont.V.TOP, false);
		Ui.shadowRect(graphics, this.x, this.y, WIDTH, HEIGHT, 14.0F, alpha);

		this.drawTabs(graphics, alpha);
		this.drawPlaybackControls(graphics, alpha);
		this.drawOpenFolder(graphics, alpha);
		this.drawSpectrum(graphics, alpha);
		this.drawProgress(graphics, alpha);
		if (this.selectedTab == 0) {
			this.drawSearchField(graphics, alpha);
		}
	}

	private void drawBottomStrip(GuiGraphicsExtractor graphics, float alpha) {
		Ui.blit(graphics, Ui.MUSIC_BG, this.x, this.y + CONTROLS_Y, WIDTH, CONTROLS_HEIGHT,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha * alpha));
		Ui.rect(graphics, this.x, this.y + CONTROLS_Y, WIDTH, CONTROLS_HEIGHT - 5,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.43F * alpha));
		Ui.rect(graphics, this.x, this.y + CONTROLS_Y + CONTROLS_HEIGHT - 5, SIDEBAR_WIDTH, 5,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.43F * alpha));
		Ui.blit(graphics, Ui.MUSIC_ARTWORK, this.x + 68, this.y + 430, 114.0F, 114.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));
		Ui.shadowRect(graphics, this.x + 68, this.y + 430, 114.0F, 114.0F, 14.0F, alpha);
	}

	private void drawTimes(GuiGraphicsExtractor graphics, float alpha) {
		String elapsed = "0:00";
		String total = "0:00";
		UiFont.text(graphics, this.mc, UiFont.LIGHT_14, elapsed, this.x + SIDEBAR_WIDTH + 14.0F,
				this.y + HEIGHT - 10 - 22.0F * alpha,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha * alpha), UiFont.H.LEFT, UiFont.V.TOP, false);
		int totalWidth = UiFont.width(this.mc, UiFont.LIGHT_14, total);
		UiFont.text(graphics, this.mc, UiFont.LIGHT_14, total,
				this.x + WIDTH - 14 - totalWidth, this.y + HEIGHT - 10 - 22.0F * alpha,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha * alpha), UiFont.H.LEFT, UiFont.V.TOP, false);
	}

	private void drawTabs(GuiGraphicsExtractor graphics, float alpha) {
		Ui.scissor(graphics, this.x, this.y + TABS_Y, this.x + SIDEBAR_WIDTH, this.y + TABS_Y + TABS_HEIGHT);
		for (int index = 0; index < TABS.length; index++) {
			UiFont.text(graphics, this.mc, UiFont.LIGHT_14, TABS[index],
					this.x + SIDEBAR_WIDTH / 2.0F, this.y + TABS_Y + index * TAB_HEIGHT + TAB_HEIGHT / 2.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.CENTER, UiFont.V.CENTER, false);
		}
		graphics.disableScissor();
	}

	private void drawOpenFolder(GuiGraphicsExtractor graphics, float alpha) {
		UiFont.text(graphics, this.mc, UiFont.LIGHT_14, "Open Folder", this.x + 190.0F, this.y + 25.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.CENTER, UiFont.V.CENTER, false);
	}

	private void drawPlaybackControls(GuiGraphicsExtractor graphics, float alpha) {
		this.drawIcon(graphics, Ui.MUSIC_PLAY, this.playX(), this.playY(), 38.0F, 38.0F, 0, alpha);
		this.drawIcon(graphics, Ui.MUSIC_BACKWARDS, this.backwardsX(), this.backwardsY(), 46.0F, 46.0F, 1, alpha);
		this.drawIcon(graphics, Ui.MUSIC_FORWARDS, this.forwardsX(), this.forwardsY(), 46.0F, 46.0F, 2, alpha);

		// Default manager volume is 50, which VolumeSlider maps to 1 - 50 / 100.
		float fill = Math.max(0.0F, Math.min(1.0F, this.volume));
		Ui.rect(graphics, this.volumeX(), this.volumeY(), 4.0F, 40.0F * fill,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.2F));
		Ui.rect(graphics, this.volumeX(), this.volumeY() + 40.0F * fill, 4.0F, 40.0F * (1.0F - fill),
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.2F));

		// ChangingButton's three-state 81x20 sheet, clipped to the 27x20 button.
		Ui.scissor(graphics, this.repeatX(), this.repeatY(), this.repeatX() + 27, this.repeatY() + 20);
		Ui.blit(graphics, Ui.MUSIC_REPEAT, this.repeatX() - this.repeatMode * 27, this.repeatY(), 81.0F, 20.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.35F));
		graphics.disableScissor();
	}

	private void drawIcon(GuiGraphicsExtractor graphics, net.minecraft.resources.Identifier texture, int boxX,
			int boxY, float width, float height, int hoverIndex, float alpha) {
		float hover = this.iconHoverProgress[hoverIndex];
		float var4 = !this.iconHovered[hoverIndex] ? 0.3F : Math.max(alpha * hover, 0.0F);
		int secondary = Ui.multiplyRgb(Ui.LIGHT_GREYISH_BLUE, 0.95F);
		int color = Ui.shiftTowardsOther(Ui.LIGHT_GREYISH_BLUE, secondary, 1.0F - var4);
		Ui.blit(graphics, texture, boxX, boxY, width, height, Ui.applyAlpha(color, alpha));
	}

	private void drawSpectrum(GuiGraphicsExtractor graphics, float alpha) {
		float hover = this.spectrumHoverAnim.calcPercent();
		float factor = alpha * (0.09F + 0.25F * hover + (this.spectrumEnabled ? 0.0F : 0.2F));
		int color = Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, factor);
		Ui.rect(graphics, this.x + 25.0F, this.y + 476.0F, 5.0F, 14.0F, color);
		Ui.rect(graphics, this.x + 32.0F, this.y + 470.0F, 5.0F, 20.0F, color);
		Ui.rect(graphics, this.x + 39.0F, this.y + 480.0F, 5.0F, 10.0F, color);
	}

	private void drawProgress(GuiGraphicsExtractor graphics, float alpha) {
		Ui.rect(graphics, this.x + SIDEBAR_WIDTH, this.y + HEIGHT - 5.0F, CONTENT_WIDTH, 5.0F,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.43F * alpha));
	}

	private void drawSearchField(GuiGraphicsExtractor graphics, float alpha) {
		int fieldX = this.x + 280;
		int fieldY = this.y + 14;
		int fieldWidth = 490;
		int fieldHeight = 70;
		UiFont.Spec font = UiFont.LIGHT_25;
		float focus = this.searchFocusProgress;
		float textAlpha = (focus / 2.0F + 0.4F) * alpha
				* (this.searchFocused && !this.searchText.isEmpty() ? 1.0F : 0.5F);
		float centerY = fieldY + fieldHeight / 2.0F;

		Ui.scissor(graphics, fieldX, fieldY, fieldX + fieldWidth, fieldY + fieldHeight);
		if (this.searchFocused && this.searchSelection != this.searchCursor) {
			int from = Math.min(this.searchSelection, this.searchCursor);
			int to = Math.max(this.searchSelection, this.searchCursor);
			float fromX = fieldX + 4.0F + UiFont.width(this.mc, font, this.searchText.substring(0, from));
			float toX = fieldX + 4.0F + UiFont.width(this.mc, font, this.searchText.substring(0, to));
			Ui.rect(graphics, fromX, centerY - font.lineHeight() / 2.0F, toX - fromX,
					font.lineHeight(), Ui.applyAlpha(Ui.INPUT_SELECTION, alpha));
		}
		UiFont.text(graphics, this.mc, font, this.searchText.isEmpty() ? "Search..." : this.searchText,
				fieldX + 4.0F, centerY, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, textAlpha),
				UiFont.H.LEFT, UiFont.V.CENTER, false);
		if (this.searchFocused) {
			int safeCursor = UiMath.clampInt(this.searchCursor, 0, this.searchText.length());
			float cursorX = fieldX + 4.0F
					+ UiFont.width(this.mc, font, this.searchText.substring(0, safeCursor));
			long elapsed = System.currentTimeMillis() % 1000L;
			float cursorAlpha = elapsed < 500L ? 0.8F : 0.1F * alpha;
			Ui.rect(graphics, cursorX, centerY - font.lineHeight() / 2.0F + 2.0F, 1.0F,
					font.lineHeight() - 3.0F, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, cursorAlpha));
		}
		graphics.disableScissor();

		Ui.rect(graphics, fieldX, fieldY + fieldHeight - 2.0F, fieldWidth, 2.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, (focus / 2.0F + 0.5F) * alpha));
	}

	private void updateHover(int mouseX, int mouseY) {
		this.iconHovered[0] = Ui.inside(mouseX, mouseY, this.playX(), this.playY(), 38, 38);
		this.iconHovered[1] = Ui.inside(mouseX, mouseY, this.backwardsX(), this.backwardsY(), 46, 46);
		this.iconHovered[2] = Ui.inside(mouseX, mouseY, this.forwardsX(), this.forwardsY(), 46, 46);
		for (int index = 0; index < this.iconHoverProgress.length; index++) {
			this.iconHoverProgress[index] = Math.max(0.0F, Math.min(1.0F,
					this.iconHoverProgress[index] + (this.iconHovered[index] ? 0.1F : -0.1F)));
		}
		boolean spectrumHovered = Ui.inside(mouseX, mouseY, this.x + 15.0F, this.y + 460.0F, 40.0F, 40.0F);
		this.spectrumHoverAnim.changeDirection(spectrumHovered ? UiAnim.Direction.FORWARDS : UiAnim.Direction.BACKWARDS);
	}

	public boolean mouseClicked(float mouseX, float mouseY, boolean right, int screenWidth, int screenHeight) {
		if (!this.isAvailable(screenWidth, screenHeight) || !this.contains(mouseX, mouseY)) {
			return false;
		}
		if (right) {
			return true;
		}

		if (Ui.inside(mouseX, mouseY, this.x, this.y + TABS_Y, SIDEBAR_WIDTH, TABS_HEIGHT)) {
			int index = (int) ((mouseY - (this.y + TABS_Y)) / TAB_HEIGHT);
			if (index >= 0 && index < TABS.length) {
				this.selectedTab = index;
				this.blurSearch();
			}
			return true;
		}

		if (this.selectedTab == 0
				&& Ui.inside(mouseX, mouseY, this.x + 280.0F, this.y + 14.0F, 490.0F, 70.0F)) {
			this.searchFocused = true;
			this.searchCursor = this.cursorAt(mouseX, this.x + 280);
			this.searchSelection = this.searchCursor;
			return true;
		}
		this.blurSearch();

		if (Ui.inside(mouseX, mouseY, this.x + 140.0F, this.y + 10.0F, 100.0F, 30.0F)) {
			return true;
		}
		if (Ui.inside(mouseX, mouseY, this.playX(), this.playY(), 38, 38)
				|| Ui.inside(mouseX, mouseY, this.backwardsX(), this.backwardsY(), 46, 46)
				|| Ui.inside(mouseX, mouseY, this.forwardsX(), this.forwardsY(), 46, 46)) {
			return true;
		}
		if (Ui.inside(mouseX, mouseY, this.repeatX(), this.repeatY(), 27, 20)) {
			this.repeatMode = (this.repeatMode + 1) % 3;
			return true;
		}
		if (Ui.inside(mouseX, mouseY, this.volumeX(), this.volumeY(), 4, 40)) {
			this.volumeDragging = true;
			this.updateVolume(mouseY);
			return true;
		}
		if (Ui.inside(mouseX, mouseY, this.x + 15.0F, this.y + 460.0F, 40.0F, 40.0F)) {
			this.spectrumEnabled = !this.spectrumEnabled;
			return true;
		}
		if (Ui.inside(mouseX, mouseY, this.x + SIDEBAR_WIDTH, this.y + HEIGHT - 5.0F, CONTENT_WIDTH, 5.0F)) {
			return true;
		}

		this.dragging = true;
		this.dragOffsetX = mouseX - this.x;
		this.dragOffsetY = mouseY - this.y;
		return true;
	}

	public void mouseDragged(float mouseX, float mouseY, int screenWidth, int screenHeight) {
		if (this.volumeDragging) {
			this.updateVolume(mouseY);
			return;
		}
		if (this.dragging) {
			this.x = UiMath.clampInt(Math.round(mouseX - this.dragOffsetX), 0,
					Math.max(0, screenWidth - WIDTH));
			this.y = UiMath.clampInt(Math.round(mouseY - this.dragOffsetY), 0,
					Math.max(0, screenHeight - HEIGHT));
		}
	}

	public void mouseReleased() {
		this.volumeDragging = false;
		this.dragging = false;
	}

	public boolean mouseScrolled(float mouseX, float mouseY, double scrollY) {
		return this.contains(mouseX, mouseY);
	}

	private void updateVolume(float mouseY) {
		this.volume = Math.max(0.0F, Math.min(1.0F, (mouseY - this.volumeY()) / 40.0F));
	}

	public boolean keyPressed(KeyEvent event) {
		if (!this.searchFocused) {
			return false;
		}
		if (event.isEscape()) {
			this.blurSearch();
			return false;
		}
		if (event.isConfirmation()) {
			this.blurSearch();
			return true;
		}
		int length = this.searchText.length();
		this.searchCursor = UiMath.clampInt(this.searchCursor, 0, length);
		this.searchSelection = UiMath.clampInt(this.searchSelection, 0, length);
		if (event.isSelectAll()) {
			this.searchSelection = 0;
			this.searchCursor = length;
			return true;
		}
		if (event.isCopy()) {
			this.copySelection();
			return true;
		}
		if (event.isCut()) {
			this.copySelection();
			this.replaceSearchSelection("");
			return true;
		}
		if (event.isPaste()) {
			String clipboard = this.mc.keyboardHandler.getClipboard();
			if (clipboard != null) {
				this.replaceSearchSelection(clipboard);
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_BACKSPACE) {
			if (this.searchSelection != this.searchCursor) {
				this.replaceSearchSelection("");
			} else if (this.searchCursor > 0) {
				this.searchText = this.searchText.substring(0, this.searchCursor - 1)
						+ this.searchText.substring(this.searchCursor);
				this.searchCursor--;
				this.searchSelection = this.searchCursor;
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_DELETE) {
			if (this.searchSelection != this.searchCursor) {
				this.replaceSearchSelection("");
			} else if (this.searchCursor < length) {
				this.searchText = this.searchText.substring(0, this.searchCursor)
						+ this.searchText.substring(this.searchCursor + 1);
				this.searchSelection = this.searchCursor;
			}
			return true;
		}
		if (event.isLeft()) {
			if (this.searchCursor > 0) {
				this.searchCursor--;
				if (!event.hasShiftDown()) {
					this.searchSelection = this.searchCursor;
				}
			}
			return true;
		}
		if (event.isRight()) {
			if (this.searchCursor < length) {
				this.searchCursor++;
				if (!event.hasShiftDown()) {
					this.searchSelection = this.searchCursor;
				}
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_HOME) {
			this.searchCursor = 0;
			if (!event.hasShiftDown()) {
				this.searchSelection = 0;
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_END) {
			this.searchCursor = length;
			if (!event.hasShiftDown()) {
				this.searchSelection = length;
			}
			return true;
		}
		return true;
	}

	public boolean charTyped(CharacterEvent event) {
		if (!this.searchFocused) {
			return false;
		}
		if (Character.isISOControl(event.codepoint())) {
			return true;
		}
		this.replaceSearchSelection(event.codepointAsString());
		return true;
	}

	private void copySelection() {
		if (this.searchSelection != this.searchCursor) {
			int from = Math.min(this.searchSelection, this.searchCursor);
			int to = Math.max(this.searchSelection, this.searchCursor);
			this.mc.keyboardHandler.setClipboard(this.searchText.substring(from, to));
		}
	}

	private void replaceSearchSelection(String replacement) {
		int from = Math.min(this.searchSelection, this.searchCursor);
		int to = Math.max(this.searchSelection, this.searchCursor);
		String insert = replacement == null ? "" : replacement;
		int available = 256 - (this.searchText.length() - (to - from));
		if (insert.length() > available) {
			insert = insert.substring(0, Math.max(0, available));
		}
		this.searchText = this.searchText.substring(0, from) + insert + this.searchText.substring(to);
		this.searchCursor = from + insert.length();
		this.searchSelection = this.searchCursor;
	}

	private int cursorAt(float mouseX, int fieldX) {
		float target = mouseX - (fieldX + 4.0F);
		int best = 0;
		float bestDistance = Float.MAX_VALUE;
		for (int index = 0; index <= this.searchText.length(); index++) {
			float width = UiFont.width(this.mc, UiFont.LIGHT_25, this.searchText.substring(0, index));
			float distance = Math.abs(width - target);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = index;
			}
		}
		return best;
	}
}
