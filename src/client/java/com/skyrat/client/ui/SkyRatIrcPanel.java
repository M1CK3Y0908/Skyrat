package com.skyrat.client.ui;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * SigmaClient's JelloIRCChatPanel. It is a 520 x 360 chat window with a
 * rounded dark background, "IRC Chat" header, Disconnected status, message
 * history, gradient text field, rounded Send button and close icon.
 *
 * SkyRat has no IRC connection. The panel therefore only renders the local
 * history; sending while disconnected adds the same "[IRC] Not connected to
 * server" system message Sigma's fallback produces.
 */
public final class SkyRatIrcPanel {
	public static final int PANEL_WIDTH = 520;
	public static final int PANEL_HEIGHT = 360;
	private static final int HEADER_HEIGHT = 58;
	private static final int FOOTER_HEIGHT = 62;
	private static final int MESSAGE_LINE_HEIGHT = 18;
	private static final int INPUT_X = 22;
	private static final int INPUT_Y = PANEL_HEIGHT - 48;
	private static final int INPUT_WIDTH = PANEL_WIDTH - 112;
	private static final int INPUT_HEIGHT = 34;
	private static final int SEND_X = PANEL_WIDTH - 82;
	private static final int SEND_Y = PANEL_HEIGHT - 48;
	private static final int SEND_WIDTH = 60;
	private static final int SEND_HEIGHT = 34;
	private static final int CLOSE_X = PANEL_WIDTH - 42;
	private static final int CLOSE_Y = 18;
	private static final int CLOSE_SIZE = 22;
	private static final int MAX_MESSAGE_LENGTH = 512;
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
	private static final List<IrcLine> HISTORY = new ArrayList<>();

	private final Minecraft mc = Minecraft.getInstance();
	private int x;
	private int y;
	private boolean visible;
	private boolean dragging;
	private float dragOffsetX;
	private float dragOffsetY;
	private boolean inputFocused;
	private String input = "";
	private int cursor;
	private int selectionStart;
	private float focusProgress;
	private boolean sendHovered;
	private boolean closeHovered;
	private float sendHoverProgress;
	private float closeHoverProgress;
	private boolean sendHoverVisible;
	private boolean closeHoverVisible;

	public SkyRatIrcPanel(int x, int y) {
		this.x = x;
		this.y = y;
	}

	public boolean isVisible() {
		return this.visible;
	}

	public boolean isInputFocused() {
		return this.inputFocused;
	}

	public void show() {
		this.visible = true;
	}

	public void hide() {
		this.visible = false;
		this.dragging = false;
		this.inputFocused = false;
		this.selectionStart = this.cursor;
	}

	public boolean contains(float mouseX, float mouseY) {
		return Ui.inside(mouseX, mouseY, this.x, this.y, PANEL_WIDTH, PANEL_HEIGHT);
	}

	public void blurInput() {
		this.inputFocused = false;
		this.selectionStart = this.cursor;
	}

	private static void addSystemMessage(String message) {
		String clean = message == null ? "" : message.replaceAll("[\\p{Cntrl}&&[^\\n]]", " ").trim();
		if (clean.isEmpty()) {
			return;
		}
		if (clean.length() > MAX_MESSAGE_LENGTH) {
			clean = clean.substring(0, MAX_MESSAGE_LENGTH);
		}
		String line = "[" + LocalTime.now().format(TIME_FORMAT) + "] " + clean;
		synchronized (HISTORY) {
			HISTORY.add(new IrcLine(line, true));
			while (HISTORY.size() > 120) {
				HISTORY.remove(0);
			}
		}
	}

	private void sendCurrentMessage() {
		String message = this.input == null ? "" : this.input.trim();
		if (message.isEmpty()) {
			return;
		}
		this.input = "";
		this.cursor = 0;
		this.selectionStart = 0;

		// IRCUtlis.printMessage's disconnected fallback: add to history and chat.
		addSystemMessage("[IRC] Not connected to server");
		if (this.mc.player != null) {
			this.mc.player.sendSystemMessage(Component.literal("[IRC] Not connected to server"));
		}
	}

	public void render(GuiGraphicsExtractor graphics, int mouseDesignX, int mouseDesignY, float partialTicks) {
		float alpha = Math.max(0.0F, Math.min(1.0F, partialTicks));
		this.focusProgress += ((this.inputFocused ? 1.0F : 0.0F) - this.focusProgress) / 2.0F;

		this.sendHovered = Ui.inside(mouseDesignX, mouseDesignY, this.x + SEND_X, this.y + SEND_Y,
				SEND_WIDTH, SEND_HEIGHT);
		this.closeHovered = Ui.inside(mouseDesignX, mouseDesignY, this.x + CLOSE_X, this.y + CLOSE_Y,
				CLOSE_SIZE, CLOSE_SIZE);
		this.sendHoverProgress = Math.max(0.0F, Math.min(1.0F,
				this.sendHoverProgress + (this.sendHovered ? 0.1F : -0.1F)));
		this.closeHoverProgress = Math.max(0.0F, Math.min(1.0F,
				this.closeHoverProgress + (this.closeHovered ? 0.1F : -0.1F)));

		// JelloIRCChatPanel.draw: soft glow, dark rounded panel, 8% header band.
		Ui.shadowRect(graphics, this.x, this.y, PANEL_WIDTH, PANEL_HEIGHT, 16.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.65F * alpha));
		Ui.roundRect(graphics, this.x, this.y, PANEL_WIDTH, PANEL_HEIGHT, 16.0F,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.88F * alpha));
		Ui.rect(graphics, this.x, this.y, PANEL_WIDTH, HEADER_HEIGHT,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.08F * alpha));

		UiFont.text(graphics, this.mc, UiFont.MEDIUM_25, "IRC Chat", this.x + 22.0F, this.y + 17.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.LEFT, UiFont.V.TOP, false);
		UiFont.text(graphics, this.mc, UiFont.LIGHT_14, "Disconnected", this.x + 130.0F, this.y + 27.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.55F * alpha), UiFont.H.LEFT, UiFont.V.TOP, false);

		this.drawMessages(graphics, alpha);
		this.drawTextInput(graphics, alpha);
		this.drawSendButton(graphics, alpha);
		this.drawCloseButton(graphics, alpha);
	}

	private void drawMessages(GuiGraphicsExtractor graphics, float alpha) {
		int left = this.x + 22;
		int top = this.y + HEADER_HEIGHT + 12;
		int width = PANEL_WIDTH - 44;
		int height = PANEL_HEIGHT - HEADER_HEIGHT - FOOTER_HEIGHT - 22;
		List<WrappedLine> lines = this.collectVisibleLines(width, height);

		Ui.scissor(graphics, left, top, left + width, top + height);
		int y = top + 4;
		for (WrappedLine line : lines) {
			int color = line.system
					? Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.48F * alpha)
					: Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.86F * alpha);
			UiFont.text(graphics, this.mc, UiFont.LIGHT_14, line.text, left, y, color,
					UiFont.H.LEFT, UiFont.V.TOP, false);
			y += MESSAGE_LINE_HEIGHT;
		}
		graphics.disableScissor();
	}

	private List<WrappedLine> collectVisibleLines(int width, int height) {
		int maxLines = Math.max(1, height / MESSAGE_LINE_HEIGHT);
		List<WrappedLine> visible = new ArrayList<>();
		List<IrcLine> snapshot;
		synchronized (HISTORY) {
			snapshot = new ArrayList<>(HISTORY);
		}
		for (int i = snapshot.size() - 1; i >= 0 && visible.size() < maxLines; i--) {
			IrcLine entry = snapshot.get(i);
			List<String> wrapped = wrapForWidth(entry.text, width);
			for (int j = wrapped.size() - 1; j >= 0 && visible.size() < maxLines; j--) {
				visible.add(0, new WrappedLine(wrapped.get(j), entry.system));
			}
		}
		return visible;
	}

	private List<String> wrapForWidth(String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		String remaining = text == null ? "" : text;
		while (!remaining.isEmpty()) {
			if (UiFont.width(this.mc, UiFont.LIGHT_14, remaining) <= maxWidth) {
				lines.add(remaining);
				break;
			}
			int cut = remaining.length() - 1;
			while (cut > 1 && UiFont.width(this.mc, UiFont.LIGHT_14, remaining.substring(0, cut)) > maxWidth) {
				cut--;
			}
			int space = remaining.lastIndexOf(' ', cut);
			if (space > 0) {
				cut = space;
			}
			lines.add(remaining.substring(0, cut));
			remaining = cut < remaining.length() && remaining.charAt(cut) == ' '
					? remaining.substring(cut + 1)
					: remaining.substring(cut);
		}
		if (lines.isEmpty()) {
			lines.add("");
		}
		return lines;
	}

	private void drawTextInput(GuiGraphicsExtractor graphics, float alpha) {
		int textX = this.x + INPUT_X + 4;
		int textY = this.y + INPUT_Y + INPUT_HEIGHT / 2;
		int fieldWidth = INPUT_WIDTH - 4;
		UiFont.Spec font = UiFont.LIGHT_18;
		boolean empty = this.input.isEmpty();

		float textAlpha = (this.focusProgress / 2.0F + 0.4F) * alpha
				* (this.inputFocused && !empty ? 1.0F : 0.5F);

		Ui.scissor(graphics, this.x + INPUT_X, this.y + INPUT_Y,
				this.x + INPUT_X + INPUT_WIDTH, this.y + INPUT_Y + INPUT_HEIGHT);
		if (this.inputFocused && this.selectionStart != this.cursor) {
			int from = Math.min(this.selectionStart, this.cursor);
			int to = Math.max(this.selectionStart, this.cursor);
			float fromX = textX + UiFont.width(this.mc, font, this.input.substring(0, from));
			float toX = textX + UiFont.width(this.mc, font, this.input.substring(0, to));
			Ui.rect(graphics, fromX, textY - font.lineHeight() / 2.0F, toX - fromX,
					font.lineHeight(), Ui.applyAlpha(Ui.INPUT_SELECTION, alpha));
		}
		UiFont.text(graphics, this.mc, font, empty ? "Message..." : this.input, textX, textY,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, textAlpha), UiFont.H.LEFT, UiFont.V.CENTER, false);
		if (this.inputFocused) {
			float cursorX = textX + UiFont.width(this.mc, font, this.input.substring(0, Math.min(this.cursor, this.input.length())));
			long elapsed = System.currentTimeMillis() % 1000L;
			float cursorAlpha = elapsed < 500L ? 0.8F : 0.1F * alpha;
			Ui.rect(graphics, cursorX, textY - font.lineHeight() / 2.0F + 2.0F, 1.0F,
					font.lineHeight() - 3.0F, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, cursorAlpha));
		}
		graphics.disableScissor();

		// TextField's bottom underline overrides its primary colour with the
		// focus-progress alpha, so it is light greyish blue rather than 18% blue.
		Ui.rect(graphics, this.x + INPUT_X, this.y + INPUT_Y + INPUT_HEIGHT - 2.0F, INPUT_WIDTH, 2.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, (this.focusProgress / 2.0F + 0.5F) * alpha));
	}

	private void drawSendButton(GuiGraphicsExtractor graphics, float alpha) {
		int primary = Ui.applyAlpha(Ui.DEEP_TEAL, 0.55F);
		int secondary = Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.22F);
		float var4 = !this.sendHovered ? 0.3F : Math.max(alpha * this.sendHoverProgress, 0.0F);
		int color = Ui.shiftTowardsOther(primary, secondary, 1.0F - var4);
		Ui.roundRect(graphics, this.x + SEND_X, this.y + SEND_Y, SEND_WIDTH, SEND_HEIGHT, 12.0F,
				Ui.applyAlpha(color, 0.55F * alpha));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_14, "Send",
				this.x + SEND_X + SEND_WIDTH / 2.0F, this.y + SEND_Y + SEND_HEIGHT / 2.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha), UiFont.H.CENTER, UiFont.V.CENTER, false);
	}

	private void drawCloseButton(GuiGraphicsExtractor graphics, float alpha) {
		float var4 = !this.closeHovered ? 0.3F : Math.max(alpha * this.closeHoverProgress, 0.0F);
		int color = Ui.shiftTowardsOther(Ui.LIGHT_GREYISH_BLUE, Ui.DEEP_TEAL, 1.0F - var4);
		Ui.blit(graphics, Ui.XMARK, this.x + CLOSE_X, this.y + CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE,
				Ui.applyAlpha(color, alpha));
	}

	/** Returns true when the press was inside the panel and belongs to it. */
	public boolean mouseClicked(float mouseX, float mouseY, boolean right, float designWidth, float designHeight) {
		if (!this.contains(mouseX, mouseY)) {
			return false;
		}
		if (!right) {
			if (Ui.inside(mouseX, mouseY, this.x + CLOSE_X, this.y + CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE)) {
				this.hide();
				return true;
			}
			if (Ui.inside(mouseX, mouseY, this.x + SEND_X, this.y + SEND_Y, SEND_WIDTH, SEND_HEIGHT)) {
				this.sendCurrentMessage();
				this.inputFocused = false;
				return true;
			}
			if (Ui.inside(mouseX, mouseY, this.x + INPUT_X, this.y + INPUT_Y, INPUT_WIDTH, INPUT_HEIGHT)) {
				this.inputFocused = true;
				this.cursor = this.cursorAt(mouseX, designWidth);
				this.selectionStart = this.cursor;
				return true;
			}
			this.inputFocused = false;
			this.selectionStart = this.cursor;
			if (mouseY < this.y + HEADER_HEIGHT) {
				this.dragging = true;
				this.dragOffsetX = mouseX - this.x;
				this.dragOffsetY = mouseY - this.y;
			}
		}
		return true;
	}

	private int cursorAt(float mouseX, float designWidth) {
		float target = mouseX - (this.x + INPUT_X + 4);
		int best = 0;
		float bestDistance = Float.MAX_VALUE;
		for (int i = 0; i <= this.input.length(); i++) {
			float width = UiFont.width(this.mc, UiFont.LIGHT_18, this.input.substring(0, i));
			float distance = Math.abs(width - target);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = i;
			}
		}
		return best;
	}

	public void mouseReleased() {
		this.dragging = false;
	}

	public void mouseDragged(float mouseX, float mouseY, float designWidth, float designHeight) {
		if (!this.dragging) {
			return;
		}
		this.x = UiMath.clampInt(Math.round(mouseX - this.dragOffsetX), 0,
				Math.max(0, (int) designWidth - PANEL_WIDTH));
		this.y = UiMath.clampInt(Math.round(mouseY - this.dragOffsetY), 0,
				Math.max(0, (int) designHeight - PANEL_HEIGHT));
	}

	public boolean keyPressed(KeyEvent event) {
		if (!this.visible || !this.inputFocused) {
			return false;
		}
		if (event.isEscape()) {
			this.blurInput();
			return false;
		}
		if (event.isConfirmation()) {
			this.sendCurrentMessage();
			return true;
		}
		int length = this.input.length();
		this.cursor = UiMath.clampInt(this.cursor, 0, length);
		this.selectionStart = UiMath.clampInt(this.selectionStart, 0, length);
		if (event.isSelectAll()) {
			this.selectionStart = 0;
			this.cursor = length;
			return true;
		}
		if (event.isCopy()) {
			if (this.selectionStart != this.cursor) {
				int from = Math.min(this.selectionStart, this.cursor);
				int to = Math.max(this.selectionStart, this.cursor);
				this.mc.keyboardHandler.setClipboard(this.input.substring(from, to));
			}
			return true;
		}
		if (event.isCut()) {
			if (this.selectionStart != this.cursor) {
				int from = Math.min(this.selectionStart, this.cursor);
				int to = Math.max(this.selectionStart, this.cursor);
				this.mc.keyboardHandler.setClipboard(this.input.substring(from, to));
				this.replaceSelection("");
			}
			return true;
		}
		if (event.isPaste()) {
			String pasted = this.mc.keyboardHandler.getClipboard();
			if (pasted != null) {
				this.replaceSelection(pasted);
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_BACKSPACE) {
			if (this.selectionStart != this.cursor) {
				this.replaceSelection("");
			} else if (this.cursor > 0) {
				this.input = this.input.substring(0, this.cursor - 1) + this.input.substring(this.cursor);
				this.cursor--;
				this.selectionStart = this.cursor;
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_DELETE) {
			if (this.selectionStart != this.cursor) {
				this.replaceSelection("");
			} else if (this.cursor < length) {
				this.input = this.input.substring(0, this.cursor) + this.input.substring(this.cursor + 1);
				this.selectionStart = this.cursor;
			}
			return true;
		}
		if (event.isLeft()) {
			if (this.cursor > 0) {
				this.cursor--;
				if (!event.hasShiftDown()) {
					this.selectionStart = this.cursor;
				}
			}
			return true;
		}
		if (event.isRight()) {
			if (this.cursor < length) {
				this.cursor++;
				if (!event.hasShiftDown()) {
					this.selectionStart = this.cursor;
				}
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_HOME) {
			this.cursor = 0;
			if (!event.hasShiftDown()) {
				this.selectionStart = 0;
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_END) {
			this.cursor = length;
			if (!event.hasShiftDown()) {
				this.selectionStart = length;
			}
			return true;
		}
		if (event.hasControlDownWithQuirk()) {
			return true;
		}
		return true;
	}

	private void replaceSelection(String replacement) {
		int from = Math.min(this.selectionStart, this.cursor);
		int to = Math.max(this.selectionStart, this.cursor);
		String before = this.input.substring(0, from);
		String after = this.input.substring(to);
		int room = MAX_MESSAGE_LENGTH - before.length() - after.length();
		String insert = replacement == null ? "" : replacement;
		if (insert.length() > room) {
			insert = insert.substring(0, Math.max(0, room));
		}
		this.input = before + insert + after;
		this.cursor = from + insert.length();
		this.selectionStart = this.cursor;
	}

	public boolean charTyped(CharacterEvent event) {
		if (!this.visible || !this.inputFocused) {
			return false;
		}
		if (Character.isISOControl(event.codepoint())) {
			return false;
		}
		this.replaceSelection(event.codepointAsString());
		return true;
	}

	private record IrcLine(String text, boolean system) {
	}

	private record WrappedLine(String text, boolean system) {
	}
}
