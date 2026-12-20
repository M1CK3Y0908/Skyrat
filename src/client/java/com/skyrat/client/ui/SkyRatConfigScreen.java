package com.skyrat.client.ui;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import com.skyrat.client.config.SkyRatProfile;
import com.skyrat.client.config.SkyRatProfiles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/**
 * SigmaClient's Jello ConfigScreen, the 250 x 500 Profiles popover opened by
 * the ClickGUI options button. The visual layout, slide/scale animation,
 * add-menu expansion, current-profile check, hover drawer and inline rename
 * are ported from the original. Profiles are kept in memory.
 */
public final class SkyRatConfigScreen {
	private static final int WIDTH = 250;
	private static final int HEIGHT = 500;
	private static final int HEADER_HEIGHT = 69;
	private static final int VIEW_X = 10;
	private static final int VIEW_Y = 80;
	private static final int VIEW_WIDTH = WIDTH - 20;
	private static final int VIEW_HEIGHT = HEIGHT - 90;
	private static final int ROW_HEIGHT = 70;
	private static final int ADD_GROUP_HEIGHT = 200;
	private static final int DRAWER_WIDTH = (int) (VIEW_WIDTH * 0.8F);
	private static final int PANEL_COLOR = 0xFFF4F4F4;
	private static final int ACCENT_BLUE = 0xFF3B99FD;
	private static final int RENAME_PRIMARY = 0xFF527DD4;
	private static final int RENAME_SECONDARY = 0xFF476CB5;
	private static final int DELETE_PRIMARY = 0xFFCE5555;
	private static final int DELETE_SECONDARY = 0xFFB84545;
	private static final int EDIT_BACKGROUND = 0xFFCE5555;
	private static final int NO_PROFILES_WIDTH = 160;

	private final Minecraft mc = Minecraft.getInstance();
	private final int x;
	private final int y;
	private final SkyRatProfiles profiles = SkyRatProfiles.get();
	private final UiAnim animation = new UiAnim(300, 100);
	private final UiAnim addGroup = new UiAnim(300, 200, UiAnim.Direction.BACKWARDS);
	private final UiAnim addButtonLine;
	private final UiAnim blankButtonLine;
	private final UiAnim duplicateButtonLine;
	private final List<Row> rows = new ArrayList<>();

	private boolean closing;
	private int scroll;
	private float scrollFade;
	private long scrollShownUntil;
	private int mouseX;
	private int mouseY;
	private boolean addHovered;
	private boolean blankHovered;
	private boolean duplicateHovered;
	private Row editingRow;
	private String editText = "";
	private int editCursor;
	private int editSelection;
	private float editFocusProgress;

	public SkyRatConfigScreen(int screenWidth, int screenHeight) {
		// ConfigScreen(var3 - 250, var4 - 500), where ClickGuiScreen supplies
		// (width - 14, height - 14).
		this.x = screenWidth - 264;
		this.y = screenHeight - 514;
		int addDuration = this.lineDuration("Add", UiFont.LIGHT_25);
		this.addButtonLine = new UiAnim(addDuration, addDuration, UiAnim.Direction.BACKWARDS);
		int blankDuration = this.lineDuration("Blank", UiFont.LIGHT_20);
		this.blankButtonLine = new UiAnim(blankDuration, blankDuration, UiAnim.Direction.BACKWARDS);
		int duplicateDuration = this.lineDuration("Duplicate", UiFont.LIGHT_20);
		this.duplicateButtonLine = new UiAnim(duplicateDuration, duplicateDuration, UiAnim.Direction.BACKWARDS);
		this.refreshRows();
	}

	private int lineDuration(String text, UiFont.Spec font) {
		float width = Math.max(1.0F, UiFont.width(this.mc, font, text));
		return Math.max(1, (int) (210.0F * Math.sqrt(width / 242.0F)));
	}

	public int x() {
		return this.x;
	}

	public int y() {
		return this.y;
	}

	public boolean contains(float mouseX, float mouseY) {
		return Ui.inside(mouseX, mouseY, this.x, this.y, WIDTH, HEIGHT);
	}

	public boolean isClosing() {
		return this.closing;
	}

	public boolean isEditing() {
		return this.editingRow != null;
	}

	public boolean isFinished() {
		return this.closing && this.animation.calcPercent() <= 0.001F;
	}

	/** ClickGuiScreen closes the popover once the mouse leaves its top-left quadrant. */
	public void updateAutoClose(float mouseX, float mouseY) {
		if (!this.closing && (mouseX < this.x - 10 || mouseY < this.y - 10)) {
			this.startClosing();
		}
	}

	public void startClosing() {
		if (this.closing) {
			return;
		}
		this.commitEditing();
		this.closing = true;
		this.animation.changeDirection(UiAnim.Direction.BACKWARDS);
		this.addGroup.changeDirection(UiAnim.Direction.BACKWARDS);
		for (Row row : this.rows) {
			row.drawerAnim.changeDirection(UiAnim.Direction.BACKWARDS);
		}
	}

	private void refreshRows() {
		this.rows.clear();
		for (SkyRatProfile profile : this.profiles.getAllConfigs()) {
			this.rows.add(new Row(profile));
		}
		int maxScroll = Math.max(0, this.rows.size() * ROW_HEIGHT - VIEW_HEIGHT);
		this.scroll = UiMath.clampInt(this.scroll, 0, maxScroll);
	}

	private float addGroupEase() {
		float percent = this.addGroup.calcPercent();
		if (this.addGroup.getDirection() == UiAnim.Direction.BACKWARDS) {
			return UiMath.smoothInterpolate(percent, 0.61F, 0.01F, 0.87F, 0.16F);
		}
		return UiMath.smoothInterpolate(percent, 0.1F, 0.81F, 0.14F, 1.0F);
	}

	private float addGroupHeight() {
		return ADD_GROUP_HEIGHT * this.addGroupEase();
	}

	private int addButtonX() {
		return this.x + WIDTH - 55;
	}

	private int addButtonWidth() {
		return Math.max(1, UiFont.width(this.mc, UiFont.LIGHT_25, "Add"));
	}

	private int blankButtonX() {
		return this.x + 25;
	}

	private int blankButtonWidth() {
		return Math.max(1, UiFont.width(this.mc, UiFont.LIGHT_20, "Blank"));
	}

	private int duplicateButtonWidth() {
		return Math.max(1, UiFont.width(this.mc, UiFont.LIGHT_20, "Duplicate"));
	}

	private int duplicateButtonX() {
		return this.x + WIDTH - 25 - this.duplicateButtonWidth();
	}

	private int addGroupTop() {
		return this.y + HEADER_HEIGHT;
	}

	private int profileScrollBarX() {
		return this.x + VIEW_X + VIEW_WIDTH - 16;
	}

	private int profileScrollBarY() {
		return this.y + VIEW_Y + 5;
	}

	private int ownScrollBarHeight() {
		return VIEW_HEIGHT - 10;
	}

	private boolean overProfileBar(float mouseX, float mouseY) {
		int maxScroll = Math.max(0, this.rows.size() * ROW_HEIGHT - VIEW_HEIGHT);
		return maxScroll > 0 && Ui.inside(mouseX, mouseY, this.profileScrollBarX(), this.profileScrollBarY(),
				11, this.ownScrollBarHeight());
	}

	private int rowIndexAt(float mouseX, float mouseY) {
		if (!Ui.inside(mouseX, mouseY, this.x + VIEW_X, this.y + VIEW_Y, VIEW_WIDTH, VIEW_HEIGHT)) {
			return -1;
		}
		if (this.overProfileBar(mouseX, mouseY)) {
			return -1;
		}
		if (this.addGroupHeight() > 0.0F && Ui.inside(mouseX, mouseY, this.x, this.addGroupTop(),
				WIDTH, this.addGroupHeight())) {
			return -1;
		}
		int index = (int) ((mouseY - (this.y + VIEW_Y) + this.scroll) / ROW_HEIGHT);
		return index >= 0 && index < this.rows.size() ? index : -1;
	}

	private float drawerEase(Row row) {
		float percent = row.drawerAnim.calcPercent();
		if (row.drawerAnim.getDirection() == UiAnim.Direction.BACKWARDS) {
			return percent * percent * percent;
		}
		return UiMath.smoothInterpolate(percent, 0.28F, 1.26F, 0.33F, 1.04F);
	}

	private void updateInteractions() {
		float addMenuHeight = this.addGroupHeight();
		int hoveredIndex = this.rowIndexAt(this.mouseX, this.mouseY);
		for (int index = 0; index < this.rows.size(); index++) {
			Row row = this.rows.get(index);
			boolean hovered = index == hoveredIndex;
			row.hovered = hovered;
			row.hoverAnim.changeDirection(hovered ? UiAnim.Direction.FORWARDS : UiAnim.Direction.BACKWARDS);
			if (!hovered) {
				row.drawerAnim.changeDirection(UiAnim.Direction.BACKWARDS);
				row.renameHover = Math.max(0.0F, row.renameHover - 0.1F);
				row.deleteHover = Math.max(0.0F, row.deleteHover - 0.1F);
			} else {
				float ease = Math.max(0.0F, Math.min(1.0F, this.drawerEase(row)));
				int rowTop = this.y + VIEW_Y - this.scroll + index * ROW_HEIGHT;
				float drawerWidth = DRAWER_WIDTH * ease;
				float drawerLeft = this.x + VIEW_X + VIEW_WIDTH - drawerWidth;
				float midpoint = drawerLeft + drawerWidth / 2.0F;
				boolean drawerOpen = row.drawerAnim.calcPercent() > 0.0F;
				row.renameButtonHovered = drawerOpen && Ui.inside(this.mouseX, this.mouseY, drawerLeft, rowTop,
						drawerWidth / 2.0F, ROW_HEIGHT);
				row.deleteButtonHovered = drawerOpen && Ui.inside(this.mouseX, this.mouseY, midpoint, rowTop,
						drawerWidth / 2.0F, ROW_HEIGHT);
				row.renameHover = Math.max(0.0F, Math.min(1.0F,
						row.renameHover + (row.renameButtonHovered ? 0.1F : -0.1F)));
				row.deleteHover = Math.max(0.0F, Math.min(1.0F,
						row.deleteHover + (row.deleteButtonHovered ? 0.1F : -0.1F)));
			}
		}

		this.addHovered = Ui.inside(this.mouseX, this.mouseY, this.addButtonX(), this.y,
				this.addButtonWidth(), HEADER_HEIGHT);
		this.addButtonLine.changeDirection(this.addHovered ? UiAnim.Direction.FORWARDS : UiAnim.Direction.BACKWARDS);

		boolean groupVisible = this.addGroupEase() > 0.0F;
		this.blankHovered = groupVisible && Ui.inside(this.mouseX, this.mouseY, this.blankButtonX(),
				this.addGroupTop(), this.blankButtonWidth(), 30);
		this.duplicateHovered = groupVisible && Ui.inside(this.mouseX, this.mouseY, this.duplicateButtonX(),
				this.addGroupTop(), this.duplicateButtonWidth(), 30);
		this.blankButtonLine.changeDirection(this.blankHovered ? UiAnim.Direction.FORWARDS : UiAnim.Direction.BACKWARDS);
		this.duplicateButtonLine.changeDirection(this.duplicateHovered ? UiAnim.Direction.FORWARDS : UiAnim.Direction.BACKWARDS);

		// ConfigScreen.updatePanelDimensions closes the add menu when the pointer
		// moves below the currently expanded group.
		if (this.mouseY > this.addGroupTop() + addMenuHeight) {
			this.addGroup.changeDirection(UiAnim.Direction.BACKWARDS);
		}

		this.editFocusProgress += ((this.editingRow != null ? 1.0F : 0.0F) - this.editFocusProgress) / 2.0F;

		int maxScroll = Math.max(0, this.rows.size() * ROW_HEIGHT - VIEW_HEIGHT);
		boolean overBar = this.overProfileBar(this.mouseX, this.mouseY);
		boolean recent = System.currentTimeMillis() < this.scrollShownUntil;
		this.scrollFade = Math.max(0.0F, Math.min(1.0F,
				this.scrollFade + (maxScroll > 0 && (overBar || recent) ? 0.05F : -0.05F)));
	}

	public void render(GuiGraphicsExtractor graphics, int mouseDesignX, int mouseDesignY) {
		this.mouseX = mouseDesignX;
		this.mouseY = mouseDesignY;
		this.updateInteractions();

		float percent = this.animation.calcPercent();
		float popupEase = this.animation.getDirection() == UiAnim.Direction.BACKWARDS
				? UiMath.smoothInterpolate(percent, 0.38F, 0.73F, 0.0F, 1.0F)
				: UiMath.smoothInterpolate(percent, 0.37F, 1.48F, 0.17F, 0.99F);
		float scale = 0.8F + popupEase * 0.2F;
		int offsetX = (int) (WIDTH * 0.14F * (1.0F - popupEase));
		int offsetY = (int) (WIDTH * 0.25F * (1.0F - popupEase));

		graphics.pose().pushMatrix();
		// ConfigScreen.draw applies its scale around its own full bounds and then
		// its slide offsets (glScalef first, glTranslatef second).
		graphics.pose().translate(this.x + WIDTH / 2.0F, this.y + HEIGHT / 2.0F);
		graphics.pose().scale(scale, scale);
		graphics.pose().translate(-(this.x + WIDTH / 2.0F), -(this.y + HEIGHT / 2.0F));
		graphics.pose().translate(offsetX, offsetY);

		// Soft glow, dark inner square, and the 10px rounded #F4F4F4 panel.
		Ui.shadowRect(graphics, this.x + 5.0F, this.y + 5.0F, WIDTH - 10.0F, HEIGHT - 10.0F, 35.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, percent));
		Ui.rect(graphics, this.x + 5.0F, this.y + 5.0F, WIDTH - 10.0F, HEIGHT - 10.0F,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.25F * percent));
		Ui.roundRect(graphics, this.x, this.y, WIDTH, HEIGHT, 10.0F,
				Ui.applyAlpha(PANEL_COLOR, UiMath.easeOutQuad(percent)));

		UiFont.text(graphics, this.mc, UiFont.LIGHT_25, "Profiles", this.x + 25.0F, this.y + 20.0F,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.8F * percent), UiFont.H.LEFT, UiFont.V.TOP, false);
		Ui.rect(graphics, this.x + 25.0F, this.y + HEADER_HEIGHT, WIDTH - 50.0F, 1.0F,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.05F * percent));

		this.drawAddButton(graphics, percent);
		this.drawProfileList(graphics, percent);
		this.drawAddGroup(graphics, percent);
		graphics.pose().popMatrix();
	}

	private void drawAddButton(GuiGraphicsExtractor graphics, float percent) {
		float line = this.addButtonLine.calcPercent();
		this.drawTextButton(graphics, "Add", UiFont.LIGHT_25, this.addButtonX(), this.y,
				this.addButtonWidth(), HEADER_HEIGHT, line, percent);
	}

	private void drawTextButton(GuiGraphicsExtractor graphics, String label, UiFont.Spec font, int boxX, int boxY,
			int boxWidth, int boxHeight, float line, float percent) {
		float centerX = boxX + boxWidth / 2.0F;
		float centerY = boxY + boxHeight / 2.0F;
		UiFont.text(graphics, this.mc, font, label, centerX, centerY,
				Ui.applyAlpha(ACCENT_BLUE, percent), UiFont.H.CENTER, UiFont.V.CENTER, false);
		float textWidth = UiFont.width(this.mc, font, label);
		float spread = line * line * line;
		if (spread > 0.001F) {
			Ui.rect(graphics, centerX - textWidth / 2.0F * spread, centerY + 18.0F,
					textWidth * spread, 2.0F, Ui.applyAlpha(ACCENT_BLUE, percent));
		}
	}

	private void drawProfileList(GuiGraphicsExtractor graphics, float percent) {
		Ui.scissor(graphics, this.x + VIEW_X, this.y + VIEW_Y,
				this.x + VIEW_X + VIEW_WIDTH, this.y + VIEW_Y + VIEW_HEIGHT);
		for (int index = 0; index < this.rows.size(); index++) {
			int rowTop = this.y + VIEW_Y - this.scroll + index * ROW_HEIGHT;
			if (rowTop + ROW_HEIGHT < this.y + VIEW_Y || rowTop > this.y + VIEW_Y + VIEW_HEIGHT) {
				continue;
			}
			this.drawProfileRow(graphics, this.rows.get(index), rowTop, percent);
		}
		graphics.disableScissor();

		float maxScroll = Math.max(0, this.rows.size() * ROW_HEIGHT - VIEW_HEIGHT);
		if (maxScroll > 0.0F) {
			Ui.scrollbar(graphics, this.profileScrollBarX(), this.profileScrollBarY(), 11,
					this.ownScrollBarHeight(), this.scrollFade, VIEW_HEIGHT,
					this.rows.size() * ROW_HEIGHT, this.scroll, this.overProfileBar(this.mouseX, this.mouseY));
		}
	}

	private void drawProfileRow(GuiGraphicsExtractor graphics, Row row, int rowTop, float percent) {
		int rowX = this.x + VIEW_X;
		int rowWidth = VIEW_WIDTH;
		float hover = row.hoverAnim.calcPercent();
		float drawerRaw = row.drawerAnim.calcPercent();
		float drawer = this.drawerEase(row);
		float clampedDrawer = Math.max(0.0F, Math.min(1.0F, drawer));

		Ui.rect(graphics, rowX, rowTop, rowWidth, ROW_HEIGHT,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.04F * hover * percent));

		if (this.editingRow != row) {
			UiFont.text(graphics, this.mc, UiFont.LIGHT_24, row.profile.getName(),
					rowX + 20.0F - drawer * rowWidth, rowTop + 18.0F,
					Ui.applyAlpha(Ui.DEEP_TEAL, 0.9F * percent), UiFont.H.LEFT, UiFont.V.TOP, false);
		}
		if (this.profiles.getCurrentConfig() == row.profile) {
			Ui.blit(graphics, Ui.ACTIVE,
					rowX + rowWidth - 35.0F - drawer * rowWidth, rowTop + 27.0F, 17.0F, 13.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, (1.0F - drawerRaw) * percent));
		}

		if (clampedDrawer > 0.001F) {
			float drawerWidth = DRAWER_WIDTH * clampedDrawer;
			float drawerLeft = rowX + rowWidth - drawerWidth;
			float midpoint = drawerLeft + drawerWidth / 2.0F;

			Ui.rect(graphics, drawerLeft, rowTop, drawerWidth, ROW_HEIGHT,
					Ui.applyAlpha(EDIT_BACKGROUND, percent));
			this.drawEditButton(graphics, "Rename", RENAME_PRIMARY, RENAME_SECONDARY,
					drawerLeft, rowTop, drawerWidth / 2.0F, ROW_HEIGHT, row.renameButtonHovered,
					row.renameHover, percent);
			this.drawEditButton(graphics, "Delete", DELETE_PRIMARY, DELETE_SECONDARY,
					midpoint, rowTop, drawerWidth / 2.0F, ROW_HEIGHT, row.deleteButtonHovered,
					row.deleteHover, percent);
		}

		if (this.editingRow == row) {
			this.drawEditField(graphics, row, rowTop, drawer, percent);
		}
	}

	private void drawEditButton(GuiGraphicsExtractor graphics, String label, int primary, int secondary,
			float buttonX, float buttonY, float buttonWidth, float buttonHeight, boolean hovered,
			float hoverProgress, float percent) {
		float var4 = !hovered ? 0.3F : Math.max(percent * hoverProgress, 0.0F);
		int color = Ui.shiftTowardsOther(primary, secondary, 1.0F - var4);
		Ui.rect(graphics, buttonX, buttonY, buttonWidth, buttonHeight, Ui.applyAlpha(color, percent));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_18, label,
				buttonX + buttonWidth / 2.0F, buttonY + buttonHeight / 2.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, percent), UiFont.H.CENTER, UiFont.V.CENTER, false);
	}

	private void drawEditField(GuiGraphicsExtractor graphics, Row row, int rowTop, float drawer, float percent) {
		int fieldX = this.x + VIEW_X + 16 - Math.round(drawer * VIEW_WIDTH);
		int fieldY = rowTop + 8;
		int fieldWidth = VIEW_WIDTH - 60;
		float centerY = fieldY + 25.0F;
		float textAlpha = (this.editFocusProgress / 2.0F + 0.4F) * percent
				* (this.editText.isEmpty() ? 0.5F : 1.0F);

		if (this.editSelection != this.editCursor) {
			int from = Math.min(this.editSelection, this.editCursor);
			int to = Math.max(this.editSelection, this.editCursor);
			float fromX = fieldX + 4.0F + UiFont.width(this.mc, UiFont.LIGHT_24, this.editText.substring(0, from));
			float toX = fieldX + 4.0F + UiFont.width(this.mc, UiFont.LIGHT_24, this.editText.substring(0, to));
			Ui.rect(graphics, fromX, centerY - UiFont.LIGHT_24.lineHeight() / 2.0F, toX - fromX,
					UiFont.LIGHT_24.lineHeight(), Ui.applyAlpha(Ui.INPUT_SELECTION, percent));
		}
		UiFont.text(graphics, this.mc, UiFont.LIGHT_24, this.editText, fieldX + 4.0F, centerY,
				Ui.applyAlpha(Ui.DEEP_TEAL, textAlpha), UiFont.H.LEFT, UiFont.V.CENTER, false);
		float cursorX = fieldX + 4.0F + UiFont.width(this.mc, UiFont.LIGHT_24,
				this.editText.substring(0, Math.min(this.editCursor, this.editText.length())));
		long elapsed = System.currentTimeMillis() % 1000L;
		float cursorAlpha = elapsed < 500L ? 0.8F : 0.1F * percent;
		Ui.rect(graphics, cursorX, centerY - UiFont.LIGHT_24.lineHeight() / 2.0F + 2.0F, 1.0F,
				UiFont.LIGHT_24.lineHeight() - 3.0F, Ui.applyAlpha(Ui.DEEP_TEAL, cursorAlpha));
	}

	private void drawAddGroup(GuiGraphicsExtractor graphics, float percent) {
		float ease = this.addGroupEase();
		if (ease <= 0.001F) {
			return;
		}
		float groupHeight = ADD_GROUP_HEIGHT * ease;
		int groupTop = this.addGroupTop();

		Ui.blit(graphics, Ui.SHADOW_BOTTOM, this.x, groupTop + groupHeight, WIDTH, 50.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.3F * ease * percent));
		Ui.scissor(graphics, this.x, groupTop, this.x + WIDTH, groupTop + groupHeight);
		Ui.rect(graphics, this.x, groupTop, WIDTH, groupHeight,
				Ui.applyAlpha(PANEL_COLOR, percent));
		this.drawTextButton(graphics, "Blank", UiFont.LIGHT_20,
				this.blankButtonX(), groupTop, this.blankButtonWidth(), 30, this.blankButtonLine.calcPercent(), percent);
		this.drawTextButton(graphics, "Duplicate", UiFont.LIGHT_20,
				this.duplicateButtonX(), groupTop, this.duplicateButtonWidth(), 30,
				this.duplicateButtonLine.calcPercent(), percent);
		if (groupHeight > 40.0F) {
			this.drawCenteredText(graphics, "No Default Profiles Available", UiFont.LIGHT_14,
					this.x + 40.0F, groupTop + 110.0F, Ui.applyAlpha(Ui.MID_GREY, percent));
		}
		graphics.disableScissor();
	}

	private void drawCenteredText(GuiGraphicsExtractor graphics, String text, UiFont.Spec font,
			float textX, float textY, int color) {
		UiFont.text(graphics, this.mc, font, text, textX, textY, color, UiFont.H.LEFT, UiFont.V.TOP, false);
	}

	public boolean mouseClicked(float mouseX, float mouseY, boolean right) {
		if (!this.contains(mouseX, mouseY)) {
			return false;
		}
		if (this.editingRow != null) {
			Row editing = this.editingRow;
			int rowTop = this.y + VIEW_Y - this.scroll + this.rows.indexOf(editing) * ROW_HEIGHT;
			float drawer = this.drawerEase(editing);
			int fieldX = this.x + VIEW_X + 16 - Math.round(drawer * VIEW_WIDTH);
			if (Ui.inside(mouseX, mouseY, fieldX, rowTop + 8, VIEW_WIDTH - 60, 50)) {
				this.editCursor = this.cursorAt(mouseX, fieldX);
				this.editSelection = this.editCursor;
				return true;
			}
			this.commitEditing();
		}

		if (!right && Ui.inside(mouseX, mouseY, this.addButtonX(), this.y, this.addButtonWidth(), HEADER_HEIGHT)) {
			this.commitEditing();
			this.addGroup.changeDirection(UiAnim.Direction.FORWARDS);
			return true;
		}

		if (this.addGroupEase() > 0.0F) {
			float groupHeight = this.addGroupHeight();
			if (Ui.inside(mouseX, mouseY, this.x, this.addGroupTop(), WIDTH, groupHeight)) {
				if (!right && Ui.inside(mouseX, mouseY, this.blankButtonX(), this.addGroupTop(),
						this.blankButtonWidth(), 30)) {
					this.createBlankProfile();
					return true;
				}
				if (!right && Ui.inside(mouseX, mouseY, this.duplicateButtonX(), this.addGroupTop(),
						this.duplicateButtonWidth(), 30)) {
					this.duplicateCurrentProfile();
					return true;
				}
				return true;
			}
		}

		int index = this.rowIndexAt(mouseX, mouseY);
		if (index >= 0 && index < this.rows.size()) {
			Row row = this.rows.get(index);
			int rowTop = this.y + VIEW_Y - this.scroll + index * ROW_HEIGHT;
			float drawer = this.drawerEase(row);
			float clampedDrawer = Math.max(0.0F, Math.min(1.0F, drawer));
			float drawerWidth = DRAWER_WIDTH * clampedDrawer;
			float drawerLeft = this.x + VIEW_X + VIEW_WIDTH - drawerWidth;

			if (right) {
				row.drawerAnim.changeDirection(UiAnim.Direction.FORWARDS);
				return true;
			}
			if (row.drawerAnim.calcPercent() > 0.0F) {
				if (Ui.inside(mouseX, mouseY, drawerLeft, rowTop, drawerWidth, ROW_HEIGHT)) {
					float midpoint = drawerLeft + drawerWidth / 2.0F;
					if (mouseX < midpoint) {
						this.startEditing(row);
					} else {
						this.deleteProfile(row);
					}
				} else {
					row.drawerAnim.changeDirection(UiAnim.Direction.BACKWARDS);
				}
				return true;
			}
			this.profiles.setCurrentConfig(row.profile);
			return true;
		}

		return true;
	}

	public void onOutsideClick(float mouseX, float mouseY) {
		if (this.editingRow != null) {
			this.commitEditing();
		}
	}

	public boolean mouseScrolled(float mouseX, float mouseY, double scrollY) {
		if (!this.contains(mouseX, mouseY)) {
			return false;
		}
		int maxScroll = Math.max(0, this.rows.size() * ROW_HEIGHT - VIEW_HEIGHT);
		if (maxScroll <= 0) {
			return true;
		}
		if (this.rowIndexAt(mouseX, mouseY) < 0 && !Ui.inside(mouseX, mouseY,
				this.x + VIEW_X, this.y + VIEW_Y, VIEW_WIDTH, VIEW_HEIGHT)) {
			return true;
		}
		this.scroll = UiMath.clampInt(this.scroll - (int) Math.round(scrollY * 35.0D), 0, maxScroll);
		this.scrollShownUntil = System.currentTimeMillis() + 500L;
		return true;
	}

	public boolean keyPressed(KeyEvent event) {
		if (this.editingRow == null) {
			return false;
		}
		if (event.isEscape()) {
			this.commitEditing();
			return false;
		}
		if (event.isConfirmation()) {
			this.commitEditing();
			return true;
		}
		int length = this.editText.length();
		this.editCursor = UiMath.clampInt(this.editCursor, 0, length);
		this.editSelection = UiMath.clampInt(this.editSelection, 0, length);
		if (event.isSelectAll()) {
			this.editSelection = 0;
			this.editCursor = length;
			return true;
		}
		if (event.isCopy()) {
			this.copySelection();
			return true;
		}
		if (event.isCut()) {
			this.copySelection();
			this.replaceEditSelection("");
			return true;
		}
		if (event.isPaste()) {
			String clipboard = this.mc.keyboardHandler.getClipboard();
			if (clipboard != null) {
				this.replaceEditSelection(clipboard);
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_BACKSPACE) {
			if (this.editSelection != this.editCursor) {
				this.replaceEditSelection("");
			} else if (this.editCursor > 0) {
				this.editText = this.editText.substring(0, this.editCursor - 1)
						+ this.editText.substring(this.editCursor);
				this.editCursor--;
				this.editSelection = this.editCursor;
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_DELETE) {
			if (this.editSelection != this.editCursor) {
				this.replaceEditSelection("");
			} else if (this.editCursor < length) {
				this.editText = this.editText.substring(0, this.editCursor)
						+ this.editText.substring(this.editCursor + 1);
				this.editSelection = this.editCursor;
			}
			return true;
		}
		if (event.isLeft()) {
			if (this.editCursor > 0) {
				this.editCursor--;
				if (!event.hasShiftDown()) {
					this.editSelection = this.editCursor;
				}
			}
			return true;
		}
		if (event.isRight()) {
			if (this.editCursor < length) {
				this.editCursor++;
				if (!event.hasShiftDown()) {
					this.editSelection = this.editCursor;
				}
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_HOME) {
			this.editCursor = 0;
			if (!event.hasShiftDown()) {
				this.editSelection = 0;
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_END) {
			this.editCursor = length;
			if (!event.hasShiftDown()) {
				this.editSelection = length;
			}
			return true;
		}
		return true;
	}

	public boolean charTyped(CharacterEvent event) {
		if (this.editingRow == null) {
			return false;
		}
		if (Character.isISOControl(event.codepoint())) {
			return true;
		}
		this.replaceEditSelection(event.codepointAsString());
		return true;
	}

	private void copySelection() {
		if (this.editSelection != this.editCursor) {
			int from = Math.min(this.editSelection, this.editCursor);
			int to = Math.max(this.editSelection, this.editCursor);
			this.mc.keyboardHandler.setClipboard(this.editText.substring(from, to));
		}
	}

	private void replaceEditSelection(String replacement) {
		int from = Math.min(this.editSelection, this.editCursor);
		int to = Math.max(this.editSelection, this.editCursor);
		String insert = replacement == null ? "" : replacement;
		if (insert.length() > 128) {
			insert = insert.substring(0, 128);
		}
		this.editText = this.editText.substring(0, from) + insert + this.editText.substring(to);
		if (this.editText.length() > 128) {
			this.editText = this.editText.substring(0, 128);
		}
		this.editCursor = Math.min(128, from + insert.length());
		this.editSelection = this.editCursor;
	}

	private int cursorAt(float mouseX, int fieldX) {
		float target = mouseX - (fieldX + 4.0F);
		int best = 0;
		float bestDistance = Float.MAX_VALUE;
		for (int index = 0; index <= this.editText.length(); index++) {
			float width = UiFont.width(this.mc, UiFont.LIGHT_24, this.editText.substring(0, index));
			float distance = Math.abs(width - target);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = index;
			}
		}
		return best;
	}

	private void startEditing(Row row) {
		this.editingRow = row;
		this.editText = row.profile.getName();
		this.editCursor = this.editText.length();
		this.editSelection = 0;
		this.editFocusProgress = 0.0F;
		row.drawerAnim.changeDirection(UiAnim.Direction.BACKWARDS);
	}

	private void commitEditing() {
		if (this.editingRow == null) {
			return;
		}
		Row row = this.editingRow;
		String newName = this.editText;
		if (newName != null && !newName.isEmpty()) {
			SkyRatProfile existing = this.profiles.getConfigByCaseInsensitiveName(newName);
			if (existing == null || existing == row.profile) {
				row.profile.setName(newName);
			}
		}
		this.editingRow = null;
		this.editText = "";
		this.editCursor = 0;
		this.editSelection = 0;
		this.editFocusProgress = 0.0F;
	}

	private void createBlankProfile() {
		this.commitEditing();
		this.profiles.saveConfig(new SkyRatProfile(this.profiles.nextName("New Profile")));
		this.addGroup.changeDirection(UiAnim.Direction.BACKWARDS);
		this.refreshRows();
	}

	private void duplicateCurrentProfile() {
		this.commitEditing();
		SkyRatProfile current = this.profiles.getCurrentConfig();
		String base = current == null ? "New Profile" : current.getName() + " Copy";
		this.profiles.saveConfig(new SkyRatProfile(this.profiles.nextName(base)));
		this.addGroup.changeDirection(UiAnim.Direction.BACKWARDS);
		this.refreshRows();
	}

	private void deleteProfile(Row row) {
		if (this.editingRow == row) {
			this.cancelEditing();
		}
		this.profiles.removeConfig(row.profile);
		this.refreshRows();
	}

	private void cancelEditing() {
		this.editingRow = null;
		this.editText = "";
		this.editCursor = 0;
		this.editSelection = 0;
		this.editFocusProgress = 0.0F;
	}

	private static final class Row {
		private final SkyRatProfile profile;
		private final UiAnim hoverAnim = new UiAnim(100, 100, UiAnim.Direction.BACKWARDS);
		private final UiAnim drawerAnim = new UiAnim(290, 290, UiAnim.Direction.BACKWARDS);
		private boolean hovered;
		private boolean renameButtonHovered;
		private boolean deleteButtonHovered;
		private float renameHover;
		private float deleteHover;

		private Row(SkyRatProfile profile) {
			this.profile = profile;
		}
	}
}
