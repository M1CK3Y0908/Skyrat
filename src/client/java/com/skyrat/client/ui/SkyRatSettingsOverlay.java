package com.skyrat.client.ui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;
import com.skyrat.client.module.ModuleSetting;
import com.skyrat.client.module.SkyRatModule;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of SigmaClient's SettingGroup/SettingPanel overlay used by the Jello
 * ClickGUI. Common settings (boolean, number, mode, input, colour, multi-select
 * and sub-options) can be edited; the panel layout, row spacing, scrolling and
 * visual states follow the original code.
 */
public final class SkyRatSettingsOverlay {
	private static final int PANEL_WIDTH = 500;
	private static final int DROPDOWN_TEXT = 0xFF131313;
	private static final int PICKER_CELL = 40;
	private static final int PICKER_COLUMNS = 4;
	private static final int PICKER_VIEW_HEIGHT = 160;

	private static List<PickerEntry> allItemsCache;
	private static List<PickerEntry> blockItemsCache;

	private final SkyRatClickGuiScreen parent;
	private final Minecraft mc = Minecraft.getInstance();
	private final SkyRatModule module;
	/*
	 * Sigma's SettingGroup keeps two independent animations: animation1
	 * (200/120 ms) drives its own backdrop, panel, title and scale, while
	 * animation (240/200 ms) is what ClickGuiScreen reads to zoom and dim the
	 * rest of the ClickGUI behind the setting panel.
	 */
	private final UiAnim animation = new UiAnim(240, 200);
	private final UiAnim animation1 = new UiAnim(200, 120);
	private final List<Row> rows = new ArrayList<>();

	private boolean closing;
	private int screenWidth;
	private int screenHeight;
	private int x;
	private int y;
	private int width;
	private int height;
	private int viewX;
	private int viewY;
	private int viewWidth;
	private int viewHeight;
	private int contentHeight;
	private int scroll;

	private Row activeInput;
	private Row activeSearch;
	private int cursor;
	private int selectionStart;
	private Row activeSlider;
	private Row activeColorBlock;
	private Row activeColorHue;
	private Row openDropdown;
	private UiAnim dropdownAnimation;
	private long scrollShownUntil;
	private float scrollFade;
	private final String[] hoveredHint = new String[2];
	private int mouseX;
	private int mouseY;

	public SkyRatSettingsOverlay(SkyRatClickGuiScreen parent, SkyRatModule module) {
		this.parent = parent;
		this.module = module;
		this.rebuildRows();
	}

	public SkyRatModule module() {
		return this.module;
	}

	public boolean isClosing() {
		return this.closing;
	}

	public boolean isFinished() {
		return this.closing && this.animation1.calcPercent() <= 0.001F;
	}

	/** SettingGroup.animation's progress, used by ClickGuiScreen to zoom the rest of the GUI. */
	public float mainUiPercent() {
		return this.animation.calcPercent();
	}

	public void requestClose() {
		if (this.closing) {
			return;
		}
		this.closing = true;
		this.animation.changeDirection(UiAnim.Direction.BACKWARDS);
		this.animation1.changeDirection(UiAnim.Direction.BACKWARDS);
		this.activeInput = null;
		this.activeSearch = null;
		this.activeSlider = null;
		this.activeColorBlock = null;
		this.activeColorHue = null;
		this.openDropdown = null;
	}

	private void updateGeometry() {
		this.screenWidth = this.mc.getWindow().getScreenWidth();
		this.screenHeight = this.mc.getWindow().getScreenHeight();
		this.width = PANEL_WIDTH;
		this.height = (int) Math.min(600.0F, this.screenHeight * 0.7F);
		this.x = (this.screenWidth - this.width) / 2;
		this.y = (this.screenHeight - this.height) / 2 + 20;
		this.viewX = this.x + 10;
		this.viewY = this.y + 59;
		this.viewWidth = this.width - 20;
		this.viewHeight = this.height - 69;
		this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.contentHeight - this.viewHeight)));
	}

	private static void ensurePickerCache() {
		if (allItemsCache != null) {
			return;
		}
		List<PickerEntry> all = new ArrayList<>();
		List<PickerEntry> blocks = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR) {
				continue;
			}
			ItemStack stack = new ItemStack(item);
			String id = BuiltInRegistries.ITEM.getKey(item).toString();
			String search = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
			PickerEntry entry = new PickerEntry(item, stack, id, search);
			all.add(entry);
			if (item instanceof BlockItem) {
				blocks.add(entry);
			}
		}
		allItemsCache = all;
		blockItemsCache = blocks;
	}

	private List<PickerEntry> pickerItems(Row row) {
		if (row.pickerItems != null) {
			return row.pickerItems;
		}
		ensurePickerCache();
		List<PickerEntry> base = row.setting.listEnabled ? blockItemsCache : allItemsCache;
		if (row.pickerQuery == null || row.pickerQuery.isEmpty()) {
			row.pickerItems = base;
			return base;
		}
		String query = row.pickerQuery.toLowerCase(Locale.ROOT);
		List<PickerEntry> starts = new ArrayList<>();
		List<PickerEntry> contains = new ArrayList<>();
		List<PickerEntry> rest = new ArrayList<>();
		for (PickerEntry entry : base) {
			if (entry.searchName.startsWith(query)) {
				starts.add(entry);
			} else if (entry.searchName.contains(query)) {
				contains.add(entry);
			} else {
				rest.add(entry);
			}
		}
		starts.addAll(contains);
		starts.addAll(rest);
		row.pickerItems = starts;
		return starts;
	}

	private static int pickerMaxScroll(Row row, List<PickerEntry> items) {
		int rows = (items.size() + PICKER_COLUMNS - 1) / PICKER_COLUMNS;
		return Math.max(0, rows * PICKER_CELL - PICKER_VIEW_HEIGHT);
	}

	private void rebuildRows() {
		this.rows.clear();
		this.activeInput = null;
		this.activeSearch = null;
		this.activeSlider = null;
		this.activeColorBlock = null;
		this.activeColorHue = null;
		this.openDropdown = null;
		List<ModuleSetting> settings = this.module.visibleSettings();
		Layout layout = this.layout(settings, 0);
		for (Row row : layout.rows) {
			this.rows.add(row);
		}
		this.contentHeight = layout.cursor + 20;
		this.updateGeometry();
	}

	private Layout layout(List<ModuleSetting> settings, int baseY) {
		Layout result = new Layout();
		int cursor = 0;
		int maxBottom = 0;
		for (ModuleSetting setting : settings) {
			if (setting.type == ModuleSetting.Type.SUBOPTION) {
				Layout nested = this.layout(setting.children, 0);
				for (Row row : nested.rows) {
					row.y += baseY + cursor;
					result.rows.add(row);
				}
				maxBottom = Math.max(maxBottom, cursor + nested.maxBottom);
				cursor += nested.maxBottom + 10;
			} else {
				int grow = growFor(setting);
				int extent = extentFor(setting);
				result.rows.add(new Row(setting, baseY + cursor, grow, extent));
				maxBottom = Math.max(maxBottom, cursor + extent);
				cursor += grow;
			}
		}
		result.cursor = cursor;
		result.maxBottom = maxBottom;
		return result;
	}

	private static int growFor(ModuleSetting setting) {
		return switch (setting.type) {
			case BOOLEAN, NUMBER -> 34;
			case INPUT, MODE, TEXTBOX -> 37;
			case COLOR -> 114;
			case BOOLEAN2 -> 210;
			case FONT_SWITCH -> 510;
			case SPEEDRAMP -> 150;
			case SUBOPTION -> 10;
		};
	}

	private static int extentFor(ModuleSetting setting) {
		return switch (setting.type) {
			case BOOLEAN, NUMBER -> 30;
			case INPUT, MODE -> 32;
			case COLOR -> 114;
			case BOOLEAN2 -> 205;
			case FONT_SWITCH -> 500;
			case TEXTBOX -> 33;
			case SPEEDRAMP -> 150;
			case SUBOPTION -> 0;
		};
	}

	private int rowTop(Row row) {
		return this.viewY + 20 + row.y - this.scroll;
	}

	private int labelX() {
		return this.viewX + 20;
	}

	private int checkboxX() {
		return this.viewX + this.viewWidth - 24 - 20;
	}

	private int sliderX() {
		return this.viewX + this.viewWidth - 126 - 20;
	}

	private int inputX() {
		return this.viewX + this.viewWidth - 114 - 20;
	}

	private int dropdownX() {
		return this.viewX + this.viewWidth - 123 - 20;
	}

	private int colorPickerX(Row row) {
		return this.viewX + this.viewWidth - 160 - 20 + 10;
	}

	private int pickerX() {
		return this.viewX + this.viewWidth - 175 - 20;
	}

	public void render(GuiGraphicsExtractor graphics, int mouseDesignX, int mouseDesignY) {
		this.mouseX = mouseDesignX;
		this.mouseY = mouseDesignY;
		this.updateGeometry();

		float percent = this.animation1.calcPercent();
		float panelAlpha = percent;
		this.hoveredHint[0] = null;
		this.hoveredHint[1] = null;

		// Dark backdrop, then the white panel with its title and description.
		Ui.rect(graphics, 0.0F, 0.0F, this.screenWidth, this.screenHeight,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.45F * panelAlpha));
		float scale = this.closing ? 0.8F + 0.2F * UiMath.easeOutQuad(percent)
				: 0.8F + 0.2F * UiMath.easeOutBack(percent);
		// SettingGroup has full-screen bounds, so its own scale animation is
		// pivoted around the screen centre rather than around the 500px panel.
		graphics.pose().pushMatrix();
		graphics.pose().translate(this.screenWidth / 2.0F, this.screenHeight / 2.0F);
		graphics.pose().scale(scale, scale);
		graphics.pose().translate(-(this.screenWidth / 2.0F), -(this.screenHeight / 2.0F));

		Ui.roundRect(graphics, this.x, this.y, this.width, this.height, 10.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, panelAlpha));
		UiFont.text(graphics, this.mc, UiFont.MEDIUM_40, this.module.name, this.x, this.y - 60.0F,
				Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, panelAlpha));
		Ui.scissor(graphics, this.x, this.y, this.x + this.width - 30.0F, this.y + this.height);
		UiFont.text(graphics, this.mc, UiFont.LIGHT_20, this.module.description, this.x + 30.0F, this.y + 30.0F,
				Ui.applyAlpha(Ui.DEEP_TEAL, 0.7F * panelAlpha));
		graphics.disableScissor();

		// Settings viewport.
		Ui.scissor(graphics, this.viewX, this.viewY, this.viewX + this.viewWidth, this.viewY + this.viewHeight);
		Row labelHover = null;
		for (Row row : this.rows) {
			if (this.drawRow(graphics, row, panelAlpha)) {
				labelHover = row;
			}
		}
		this.drawDropdownPopup(graphics, panelAlpha);
		if (labelHover != null) {
			this.hoveredHint[0] = labelHover.setting.name;
			this.hoveredHint[1] = labelHover.setting.description;
		}

		// Scrollbar (fades in while the mouse is over it or shortly after scrolling).
		int maxScroll = Math.max(0, this.contentHeight - this.viewHeight);
		if (maxScroll > 0) {
			int barX = this.viewX + this.viewWidth - 11 - 5;
			int barY = this.viewY + 5;
			int barH = this.viewHeight - 10;
			boolean mouseOverBar = Ui.inside(this.mouseX, this.mouseY, barX, barY, 11, barH);
			boolean visible = mouseOverBar && Ui.inside(this.mouseX, this.mouseY, this.viewX, this.viewY, this.viewWidth, this.viewHeight);
			boolean recent = System.currentTimeMillis() < this.scrollShownUntil;
			this.scrollFade = UiMath.clamp(this.scrollFade + (visible || recent ? 0.05F : -0.05F), 0.0F, 1.0F);
			Ui.scrollbar(graphics, barX, barY, 11, barH, this.scrollFade, this.viewHeight, this.contentHeight,
					this.scroll, visible);
		}
		graphics.disableScissor();

		if (this.hoveredHint[0] != null && !this.closing) {
			String hint = this.hoveredHint[0];
			String desc = this.hoveredHint[1] == null ? "" : this.hoveredHint[1];
			int hintY = this.viewY + this.viewHeight + 24;
			UiFont.text(graphics, this.mc, UiFont.LIGHT_14, hint, this.viewX + 10.0F, hintY,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.5F * panelAlpha));
			UiFont.text(graphics, this.mc, UiFont.LIGHT_14, hint, this.viewX + 11.0F, hintY,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.5F * panelAlpha));
			int hintWidth = UiFont.width(this.mc, UiFont.LIGHT_14, hint);
			UiFont.text(graphics, this.mc, UiFont.LIGHT_14, desc, this.viewX + 14.0F + hintWidth + 2.0F, hintY,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.5F * panelAlpha));
		}

		graphics.pose().popMatrix();
	}

	/** Returns true when the mouse is over the row's label (for the hint line). */
	private boolean drawRow(GuiGraphicsExtractor graphics, Row row, float alpha) {
		ModuleSetting setting = row.setting;
		int top = this.rowTop(row);
		int labelX = this.labelX();
		boolean labelHovered = setting.type != ModuleSetting.Type.FONT_SWITCH && !this.closing
				&& Ui.inside(this.mouseX, this.mouseY, labelX, top + labelOffset(setting), 200,
						Math.min(row.extent, labelHeight(setting))) && Ui.inside(this.mouseX, this.mouseY,
								this.viewX, this.viewY, this.viewWidth, this.viewHeight);
		if (setting.type == ModuleSetting.Type.SUBOPTION) {
			return false;
		}
		if (setting.type != ModuleSetting.Type.FONT_SWITCH) {
			UiFont.text(graphics, this.mc, UiFont.LIGHT_25, setting.name, labelX, top + labelOffset(setting),
					Ui.applyAlpha(Ui.DEEP_TEAL, alpha));
		}

		switch (setting.type) {
			case BOOLEAN -> this.drawCheckbox(graphics, row, this.checkboxX(), top + 6, alpha);
			case NUMBER -> this.drawNumber(graphics, row, top, alpha);
			case INPUT -> this.drawInput(graphics, row, top, alpha);
			case MODE -> this.drawMode(graphics, row, top, alpha);
			case COLOR -> this.drawColorPicker(graphics, row, top, alpha);
			case BOOLEAN2 -> this.drawPicker(graphics, row, top, alpha);
			case FONT_SWITCH -> this.drawFontSwitch(graphics, row, top, alpha);
			default -> {
			}
		}
		return labelHovered;
	}

	private static int labelOffset(ModuleSetting setting) {
		return setting.type == ModuleSetting.Type.MODE ? 2 : 0;
	}

	private static int labelHeight(ModuleSetting setting) {
		return switch (setting.type) {
			case BOOLEAN, NUMBER -> 24;
			case INPUT, MODE, TEXTBOX -> 27;
			case COLOR -> 24;
			case BOOLEAN2, FONT_SWITCH -> 200;
			default -> 24;
		};
	}

	private boolean mouseInControl(int top, int controlX, int controlY, int w, int h) {
		return !this.closing && Ui.inside(this.mouseX, this.mouseY, this.viewX, this.viewY, this.viewWidth, this.viewHeight)
				&& Ui.inside(this.mouseX, this.mouseY, controlX, controlY, w, h);
	}

	private void drawCheckbox(GuiGraphicsExtractor graphics, Row row, int x, int y, float alpha) {
		if (row.checkAnim == null) {
			return;
		}
		float percent = row.checkAnim.calcPercent();
		Ui.roundRect(graphics, x, y, 24.0F, 24.0F, 10.0F,
				Ui.applyAlpha(Ui.CHECKBOX_OFF, 0.43F * percent * alpha));
		float checkAlpha = (1.0F - percent) * alpha;
		Ui.roundRect(graphics, x, y, 24.0F, 24.0F, 10.0F, Ui.applyAlpha(Ui.MODULE_ON, checkAlpha));
		if (checkAlpha > 0.001F) {
			float scale = 1.5F - 0.5F * checkAlpha;
			float centerX = x + 12.0F;
			float centerY = y + 12.0F;
			graphics.pose().pushMatrix();
			graphics.pose().translate(centerX, centerY);
			graphics.pose().scale(scale, scale);
			graphics.pose().translate(-centerX, -centerY);
			Ui.blit(graphics, Ui.CHECK, x, y, 24.0F, 24.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, checkAlpha));
			graphics.pose().popMatrix();
		}
	}

	private void drawNumber(GuiGraphicsExtractor graphics, Row row, int top, float alpha) {
		ModuleSetting setting = row.setting;
		int x = this.sliderX();
		int y = top + 6;
		boolean hovered = this.mouseInControl(top, x, y, 126, 24);
		float ratio = (setting.getNumber() - setting.min) / (setting.max - setting.min);
		ratio = UiMath.clamp(ratio, 0.0F, 1.0F);
		int segmentEnd = 6 + (int) (102.0F * ratio);
		int trackX = x + 9;
		int trackY = y + 9;
		Ui.roundRect(graphics, trackX, trackY, segmentEnd, 6.0F, 3.0F,
				Ui.applyAlpha(Ui.SLIDER, alpha * alpha * alpha));
		Ui.roundRect(graphics, trackX + segmentEnd, trackY, 111 - segmentEnd, 6.0F, 3.0F,
				Ui.applyAlpha(Ui.adjustTowardsWhite(Ui.SLIDER, 0.8F), alpha * alpha * alpha));
		float knobX = x + (int) (102.0F * ratio + 0.5F);
		Ui.shadowRect(graphics, knobX + 5.0F, y + 5.0F, 14.0F, 14.0F, 10.0F, 0.8F * alpha);
		Ui.circle(graphics, knobX + 12.0F, y + 12.0F, 12.0F, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));
		if (hovered || this.activeSlider == row) {
			String valueText = Float.toString(setting.getNumber());
			int valueWidth = UiFont.width(this.mc, UiFont.LIGHT_14, valueText);
			int var11 = Math.max(0, 9 - (int) (102.0F * ratio));
			UiFont.text(graphics, this.mc, UiFont.LIGHT_14, valueText, trackX - valueWidth - 10.0F - var11, trackY - 5.0F,
					Ui.applyAlpha(Ui.DEEP_TEAL, 0.5F * alpha));
		}
	}

	private void drawInput(GuiGraphicsExtractor graphics, Row row, int top, float alpha) {
		int x = this.inputX();
		int y = top + 5;
		this.drawTextField(graphics, x, y, 114.0F, 27.0F, row.setting.getString(), "", this.activeInput == row, alpha);
	}

	/**
	 * Port of Sigma's TextField.draw: left-aligned deep-teal text, optional
	 * placeholder, blinking cursor, selection highlight and the bottom line whose
	 * opacity follows the focus animation.
	 */
	private void drawTextField(GuiGraphicsExtractor graphics, float x, float y, float width, float height, String value,
			String placeholder, boolean focused, float alpha) {
		String text = value == null ? "" : value;
		boolean empty = text.isEmpty();
		String display = empty ? (placeholder == null ? "" : placeholder) : text;
		int length = text.length();
		int safeCursor = UiMath.clampInt(this.cursor, 0, length);
		int safeSelection = UiMath.clampInt(this.selectionStart, 0, length);
		float textAlpha = (focused ? (empty ? 0.45F : 0.9F) : 0.2F) * alpha;
		float centerY = y + height / 2.0F;
		Ui.scissor(graphics, x, y, x + width, y + height);

		if (focused && safeCursor != safeSelection) {
			int from = Math.min(safeCursor, safeSelection);
			int to = Math.max(safeCursor, safeSelection);
			float fromX = x + 4.0F + UiFont.width(this.mc, UiFont.LIGHT_18, text.substring(0, from));
			float toX = x + 4.0F + UiFont.width(this.mc, UiFont.LIGHT_18, text.substring(0, to));
			Ui.rect(graphics, fromX, centerY - UiFont.LIGHT_18.lineHeight() / 2.0F, toX - fromX,
					UiFont.LIGHT_18.lineHeight(), Ui.applyAlpha(0xFFABD2FE, alpha));
		}
		UiFont.text(graphics, this.mc, UiFont.LIGHT_18, display, x + 4.0F, centerY,
				Ui.applyAlpha(Ui.DEEP_TEAL, textAlpha), UiFont.H.LEFT, UiFont.V.CENTER, false);
		if (focused) {
			float cursorX = x + 4.0F + UiFont.width(this.mc, UiFont.LIGHT_18, text.substring(0, safeCursor));
			boolean blink = (System.currentTimeMillis() % 1000L) < 500L;
			Ui.rect(graphics, cursorX, centerY - UiFont.LIGHT_18.lineHeight() / 2.0F + 2.0F, 1.0F,
					UiFont.LIGHT_18.lineHeight() - 3.0F,
					Ui.applyAlpha(Ui.DEEP_TEAL, (blink ? 0.8F : 0.1F) * alpha));
		}
		graphics.disableScissor();
		Ui.rect(graphics, x, y + height - 2.0F, width, 2.0F,
				Ui.applyAlpha(Ui.INPUT_LINE, (focused ? 1.0F : 0.5F) * alpha));
	}

	private int cursorAt(String text, float x, float mouseX) {
		int best = 0;
		float bestDistance = Float.MAX_VALUE;
		for (int i = 0; i <= text.length(); i++) {
			float position = x + UiFont.width(this.mc, UiFont.LIGHT_18, text.substring(0, i));
			float distance = Math.abs(mouseX - position);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = i;
			}
		}
		return best;
	}

	private void drawMode(GuiGraphicsExtractor graphics, Row row, int top, float alpha) {
		ModuleSetting setting = row.setting;
		int x = this.dropdownX();
		int y = top + 5;
		boolean open = this.openDropdown == row;
		float openPercent = open && this.dropdownAnimation != null ? this.dropdownAnimation.calcPercent() : 0.0F;
		if (openPercent > 0.0F) {
			Ui.rect(graphics, x, y, 123.0F, 27.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha * openPercent));
			float expanded = (27.0F * setting.modes.size() + 1.0F) * UiMath.easeOutCubic(openPercent);
			Ui.roundRect(graphics, x, y, 123.0F, 27.0F + expanded - 1.0F, 6.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.1F * alpha * openPercent));
			Ui.roundRect(graphics, x, y, 123.0F, 27.0F + expanded - 1.0F, 20.0F,
					Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, 0.2F * alpha * openPercent));
		}
		UiFont.text(graphics, this.mc, UiFont.LIGHT_18, setting.getString(), x + 10.0F, y + 14.5F,
				Ui.applyAlpha(DROPDOWN_TEXT, 0.7F * alpha), UiFont.H.LEFT, UiFont.V.CENTER, false);
		boolean over = Ui.inside(this.mouseX, this.mouseY, x, y, 123, 27)
				|| (open && Ui.inside(this.mouseX, this.mouseY, x, y, 123, 27 + 27 * setting.modes.size()));
		float pivotX = x + 109.0F;
		float pivotY = y + 15.0F;
		float angle = 90.0F * openPercent;
		graphics.pose().pushMatrix();
		graphics.pose().translate(pivotX, pivotY);
		graphics.pose().rotate((float) Math.toRadians(angle));
		graphics.pose().translate(-pivotX, -pivotY);
		UiFont.text(graphics, this.mc, UiFont.LIGHT_18, ">", pivotX - 6.0F, pivotY - 14.0F,
				Ui.applyAlpha(DROPDOWN_TEXT, 0.7F * alpha * (over ? 1.0F : 0.5F)));
		graphics.pose().popMatrix();
	}

	private void drawPicker(GuiGraphicsExtractor graphics, Row row, int top, float alpha) {
		ensurePickerCache();
		List<PickerEntry> items = this.pickerItems(row);
		int maxScroll = pickerMaxScroll(row, items);
		row.pickerScroll = UiMath.clampInt(row.pickerScroll, 0, maxScroll);
		int x = this.pickerX();
		int y = top + 5;
		int width = 175;
		int gridY = y + 40;
		boolean focused = this.activeSearch == row;
		String query = row.pickerQuery == null ? "" : row.pickerQuery;

		// Search box (TextField with placeholder and animated focus brightness).
		this.drawTextField(graphics, x, y, width, 32.0F, query, "Search...", focused, alpha);

		// 40 px item cells, four per row, exactly like Picker.Class7260(0).
		Ui.scissor(graphics, x, gridY, x + width, gridY + PICKER_VIEW_HEIGHT);
		int firstRow = Math.max(0, row.pickerScroll / PICKER_CELL);
		int lastRow = Math.min((items.size() + PICKER_COLUMNS - 1) / PICKER_COLUMNS - 1,
				(row.pickerScroll + PICKER_VIEW_HEIGHT) / PICKER_CELL);
		for (int r = firstRow; r <= lastRow; r++) {
			for (int c = 0; c < PICKER_COLUMNS; c++) {
				int index = r * PICKER_COLUMNS + c;
				if (index >= items.size()) {
					break;
				}
				int cellX = x + c * PICKER_CELL;
				int cellY = gridY + r * PICKER_CELL - row.pickerScroll;
				if (cellY + PICKER_CELL <= gridY || cellY >= gridY + PICKER_VIEW_HEIGHT) {
					continue;
				}
				PickerEntry entry = items.get(index);
				boolean selected = row.setting.isListSelected(entry.id);
				boolean hovered = !this.closing && Ui.inside(this.mouseX, this.mouseY, cellX, cellY, PICKER_CELL,
						PICKER_CELL);
				if (selected || hovered) {
					Ui.innerShadow(graphics, cellX, cellY, PICKER_CELL, PICKER_CELL, 14.0F,
							Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, (selected ? 0.8F : 0.3F) * alpha));
				}
				graphics.pose().pushMatrix();
				graphics.pose().translate(cellX + 5.0F, cellY + 5.0F);
				graphics.pose().scale(30.0F / 16.0F, 30.0F / 16.0F);
				graphics.fakeItem(entry.stack, 0, 0);
				graphics.pose().popMatrix();
			}
		}

		int contentHeight = ((items.size() + PICKER_COLUMNS - 1) / PICKER_COLUMNS) * PICKER_CELL;
		if (maxScroll > 0) {
			int barX = x + width - 16;
			int barY = gridY + 5;
			int barHeight = PICKER_VIEW_HEIGHT - 10;
			boolean overBar = !this.closing && Ui.inside(this.mouseX, this.mouseY, barX, barY, 11, barHeight);
			boolean recent = System.currentTimeMillis() < row.pickerScrollShownUntil;
			row.pickerScrollFade = UiMath.clamp(row.pickerScrollFade + (overBar || recent ? 0.05F : -0.05F),
					0.0F, 1.0F);
			Ui.scrollbar(graphics, barX, barY, 11, barHeight, row.pickerScrollFade, PICKER_VIEW_HEIGHT,
					contentHeight, row.pickerScroll, overBar);
		}
		graphics.disableScissor();
	}

	private static final class PickerEntry {
		private final Item item;
		private final ItemStack stack;
		private final String id;
		private final String searchName;

		private PickerEntry(Item item, ItemStack stack, String id, String searchName) {
			this.item = item;
			this.stack = stack;
			this.id = id;
			this.searchName = searchName;
		}
	}

	private void drawFontSwitch(GuiGraphicsExtractor graphics, Row row, int top, float alpha) {
		float x = this.viewX + 16.0F;
		float y = top;
		float width = 460.0F;
		float height = 500.0F;
		Ui.rect(graphics, x, y, width, height, Ui.applyAlpha(Ui.WHITE, alpha));

		UiFont.text(graphics, this.mc, UiFont.MEDIUM_20, "Import", x + 30.0F, y + 22.0F,
				Ui.applyAlpha(0xFF282D37, alpha));
		UiFont.text(graphics, this.mc, UiFont.MEDIUM_14, "Size", x + 30.0F, y + 80.0F,
				Ui.applyAlpha(0xFF282D37, alpha));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_14, "Fonts", x + 30.0F, y + 166.0F,
				Ui.applyAlpha(0xFF787D87, alpha));

		this.drawFontButton(graphics, x + width - 220.0F, y + 16.0F, 90.0F, 26.0F, "OpenFolder", alpha);
		this.drawFontButton(graphics, x + width - 120.0F, y + 16.0F, 90.0F, 26.0F, "Refresh", alpha);

		// Selected font row, coloured with the blue gradient from the original card.
		float rowX = x + 30.0F;
		float rowY = y + 190.0F;
		float rowWidth = width - 60.0F;
		float rowHeight = 42.0F;
		int slices = 8;
		float sliceWidth = rowWidth / slices;
		for (int i = 0; i < slices; i++) {
			float progress = i / (float) Math.max(1, slices - 1);
			int color = Ui.shiftTowardsOther(0xFF4080FF, 0xFF6CA0FF, progress);
			float left = rowX + sliceWidth * i;
			float right = i == slices - 1 ? rowX + rowWidth : left + sliceWidth + 1.0F;
			Ui.rect(graphics, left, rowY, right - left, rowHeight, Ui.applyAlpha(color, alpha));
		}
		UiFont.text(graphics, this.mc, UiFont.LIGHT_14, "系统字体", rowX + 15.0F, rowY + 14.0F,
				Ui.applyAlpha(0xD8FFFFFF, alpha));
		UiFont.text(graphics, this.mc, UiFont.MEDIUM_14, row.setting.getString(), rowX + 80.0F, rowY + 14.0F,
				Ui.applyAlpha(Ui.WHITE, alpha));

		float dividerY = y + height - 90.0F;
		Ui.rect(graphics, x + 30.0F, dividerY, width - 60.0F, 1.0F, Ui.applyAlpha(0xFFDCDDE6, alpha));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_20, "中国智造，惠及全球", x + 30.0F, y + height - 60.0F,
				Ui.applyAlpha(Ui.DEEP_TEAL, alpha));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_20, "The quick brown fox jumps over the lazy dog.", x + 30.0F,
				y + height - 35.0F, Ui.applyAlpha(Ui.DEEP_TEAL, alpha));
	}

	private void drawFontButton(GuiGraphicsExtractor graphics, float x, float y, float width, float height, String label,
			float alpha) {
		boolean hovered = Ui.inside(this.mouseX, this.mouseY, x, y, width, height);
		int color = hovered ? 0xFF286BF0 : 0xFF4080FF;
		Ui.roundRect(graphics, x, y, width, height, 5.0F, Ui.applyAlpha(color, alpha));
		UiFont.text(graphics, this.mc, UiFont.LIGHT_14, label, x + width / 2.0F, y + height / 2.0F,
				Ui.applyAlpha(Ui.WHITE, alpha), UiFont.H.CENTER, UiFont.V.CENTER, false);
	}

	private void drawColorPicker(GuiGraphicsExtractor graphics, Row row, int top, float alpha) {
		ModuleSetting setting = row.setting;
		int x = this.colorPickerX(row);
		int y = top;
		int blockX = x + 10;
		int blockY = y + 10;
		int blockW = 140;
		int blockH = 64;
		int current = setting.getColor();
		float[] hsb = Color.RGBtoHSB((current >> 16) & 0xFF, (current >> 8) & 0xFF, current & 0xFF, null);
		float hue = setting.rainbow ? (System.currentTimeMillis() % 4000L) / 4000.0F : hsb[0];
		float saturation = this.activeColorBlock == row ? this.colorSaturation(row) : hsb[1];
		float brightness = this.activeColorBlock == row ? this.colorBrightness(row) : hsb[2];
		if (this.activeColorHue == row) {
			hue = this.colorHue(row);
		}

		// Saturation/brightness square drawn as 140 vertical gradients.
		for (int i = 0; i < blockW; i++) {
			float sat = (i + 0.5F) / blockW;
			int topColor = 0xFF000000 | Color.HSBtoRGB(hue, sat, 1.0F);
			int bottomColor = 0xFF000000;
			graphics.fillGradient(blockX + i, blockY, blockX + i + 1, blockY + blockH, topColor, bottomColor);
		}
		int borderColor = Ui.applyAlpha(Ui.DEEP_TEAL, 0.25F * alpha);
		Ui.rect(graphics, blockX, blockY, blockW, 1.0F, borderColor);
		Ui.rect(graphics, blockX, blockY + blockH - 1.0F, blockW, 1.0F, borderColor);
		Ui.rect(graphics, blockX, blockY, 1.0F, blockH, borderColor);
		Ui.rect(graphics, blockX + blockW - 1.0F, blockY, 1.0F, blockH, borderColor);
		ColorPickerMarker.draw(graphics, blockX + Math.round(blockW * saturation),
				blockY + Math.round(blockH * (1.0F - brightness)),
				Color.HSBtoRGB(hue, saturation, brightness), alpha);

		// Hue bar (95 px), with its marker.
		int sliderX = x + 14;
		int sliderY = y + 89;
		int sliderW = 95;
		for (int i = 0; i < sliderW; i++) {
			int color = 0xFF000000 | Color.HSBtoRGB(i / (float) sliderW, 1.0F, 1.0F);
			Ui.rect(graphics, sliderX + i, sliderY, 1.0F, 8.0F, Ui.applyAlpha(color, alpha));
		}
		ColorPickerMarker.draw(graphics, sliderX + Math.round(sliderW * hue) + 1, sliderY + 4.0F,
				Color.HSBtoRGB(hue, 1.0F, 1.0F), alpha);

		// Rainbow/colour bubble.
		float bubbleCenterX = x + 120 + 12.5F;
		float bubbleCenterY = y + 82 + 12.5F;
		Ui.circle(graphics, bubbleCenterX, bubbleCenterY, 12.5F,
				Ui.applyAlpha(Ui.shiftTowardsOther(current, Ui.DEEP_TEAL, 0.8F), alpha));
		Ui.circle(graphics, bubbleCenterX, bubbleCenterY, 11.5F, Ui.applyAlpha(current, alpha));
		if (this.mouseInControl(top, x + 120, y + 82, 25, 25)) {
			Ui.circle(graphics, bubbleCenterX, bubbleCenterY, 11.5F, Ui.applyAlpha(Ui.DEEP_TEAL, 0.2F * alpha));
		}
	}

	private static final class ColorPickerMarker {
		private static void draw(GuiGraphicsExtractor graphics, float x, float y, int color, float alpha) {
			Ui.circle(graphics, x, y, 7.0F, Ui.applyAlpha(Ui.DEEP_TEAL, 0.1F * alpha));
			Ui.circle(graphics, x, y, 6.5F, Ui.applyAlpha(Ui.DEEP_TEAL, 0.14F * alpha));
			Ui.circle(graphics, x, y, 6.0F, Ui.applyAlpha(Ui.LIGHT_GREYISH_BLUE, alpha));
			Ui.circle(graphics, x, y, 4.0F, Ui.applyAlpha(Ui.shiftTowardsOther(color, Ui.DEEP_TEAL, 0.7F), alpha));
			Ui.circle(graphics, x, y, 3.5F, Ui.applyAlpha(color, alpha));
		}
	}

	private void drawDropdownPopup(GuiGraphicsExtractor graphics, float alpha) {
		if (this.openDropdown == null) {
			return;
		}
		Row row = this.openDropdown;
		float openPercent = this.dropdownAnimation == null ? 1.0F : this.dropdownAnimation.calcPercent();
		int x = this.dropdownX();
		int y = this.rowTop(row) + 5 + 27;
		for (int i = 0; i < row.setting.modes.size(); i++) {
			int optionY = y + i * 27;
			boolean hovered = Ui.inside(this.mouseX, this.mouseY, x, optionY, 123, 27);
			float var4 = hovered ? 1.0F : 0.3F;
			int background = Ui.shiftTowardsOther(Ui.LIGHT_GREYISH_BLUE, 0xFFEAEAEA, 1.0F - var4);
			Ui.rect(graphics, x, optionY, 123.0F, 27.0F, Ui.applyAlpha(background, alpha * openPercent));
			UiFont.text(graphics, this.mc, UiFont.LIGHT_18, row.setting.modes.get(i), x + 10.0F, optionY + 13.5F,
					Ui.applyAlpha(DROPDOWN_TEXT, alpha * openPercent), UiFont.H.LEFT, UiFont.V.CENTER, false);
		}
	}

	private float colorSaturation(Row row) {
		int blockX = this.colorPickerX(row) + 10;
		return UiMath.clamp((this.mouseX - blockX) / 140.0F, 0.0F, 1.0F);
	}

	private float colorBrightness(Row row) {
		int blockY = this.rowTop(row) + 10;
		return UiMath.clamp(1.0F - (this.mouseY - blockY) / 64.0F, 0.0F, 1.0F);
	}

	private float colorHue(Row row) {
		int sliderX = this.colorPickerX(row) + 14;
		return UiMath.clamp((this.mouseX - sliderX) / 95.0F, 0.0F, 1.0F);
	}

	private void updateColorFromBlock(Row row) {
		ModuleSetting setting = row.setting;
		int current = setting.getColor();
		float[] hsb = Color.RGBtoHSB((current >> 16) & 0xFF, (current >> 8) & 0xFF, current & 0xFF, null);
		float hue = setting.rainbow ? (System.currentTimeMillis() % 4000L) / 4000.0F : hsb[0];
		int color = Color.HSBtoRGB(hue, this.colorSaturation(row), this.colorBrightness(row));
		setting.setColor(color);
	}

	private void updateColorFromHue(Row row) {
		ModuleSetting setting = row.setting;
		int current = setting.getColor();
		float[] hsb = Color.RGBtoHSB((current >> 16) & 0xFF, (current >> 8) & 0xFF, current & 0xFF, null);
		int color = Color.HSBtoRGB(this.colorHue(row), hsb[1], hsb[2]);
		setting.setColor(color);
	}

	/** Returns true if the click was consumed by the overlay. */
	public boolean mouseClicked(MouseButtonEvent event) {
		if (this.closing) {
			return true;
		}
		float mx = Ui.toDesignX(this.mc, event.x());
		float my = Ui.toDesignY(this.mc, event.y());
		if (!Ui.inside(mx, my, this.x, this.y, this.width, this.height)) {
			this.activeInput = null;
			this.activeSearch = null;
			this.requestClose();
			return true;
		}
		if (!Ui.inside(mx, my, this.viewX, this.viewY, this.viewWidth, this.viewHeight)) {
			this.activeInput = null;
			this.activeSearch = null;
			this.openDropdown = null;
			return true;
		}
		this.activeInput = null;
		this.activeSearch = null;

		if (this.openDropdown != null) {
			Row dropdownRow = this.openDropdown;
			int dx = this.dropdownX();
			int baseY = this.rowTop(dropdownRow) + 5;
			if (Ui.inside(mx, my, dx, baseY + 27, 123, 27 * dropdownRow.setting.modes.size())) {
				int index = (int) ((my - (baseY + 27)) / 27);
				if (index >= 0 && index < dropdownRow.setting.modes.size()) {
					boolean submoduleMode = this.module.isMultiMode() && this.module.modeSetting() == dropdownRow.setting;
					dropdownRow.setting.setModeIndex(index);
					this.openDropdown = null;
					if (submoduleMode) {
						this.rebuildRows();
					}
					this.parent.onSettingsChanged();
				}
				return true;
			}
			if (Ui.inside(mx, my, dx, baseY, 123, 27)) {
				this.openDropdown = null;
				return true;
			}
			this.openDropdown = null;
			return true;
		}

		int contentY = (int) my;
		for (Row row : this.rows) {
			int top = this.rowTop(row);
			if (contentY < this.viewY || contentY >= this.viewY + this.viewHeight) {
				continue;
			}
			if (row.setting.type == ModuleSetting.Type.BOOLEAN
					&& Ui.inside(mx, my, this.checkboxX(), top + 6, 24, 24)) {
				boolean newValue = !row.setting.getBoolean();
				row.setting.setBoolean(newValue);
				if (row.checkAnim != null) {
					row.checkAnim.changeDirection(
							newValue ? UiAnim.Direction.BACKWARDS : UiAnim.Direction.FORWARDS);
				}
				this.parent.onSettingsChanged();
				return true;
			}
			if (row.setting.type == ModuleSetting.Type.NUMBER) {
				int sx = this.sliderX();
				if (Ui.inside(mx, my, sx, top + 6, 126, 24)) {
					this.activeSlider = row;
					this.activeInput = null;
					this.applySlider(row, mx);
					return true;
				}
			}
			if (row.setting.type == ModuleSetting.Type.INPUT
					&& Ui.inside(mx, my, this.inputX(), top + 5, 114, 27)) {
				this.activeInput = row;
				this.cursor = this.cursorAt(row.setting.getString(), this.inputX() + 4.0F, mx);
				this.selectionStart = this.cursor;
				return true;
			}
			if (row.setting.type == ModuleSetting.Type.MODE
					&& Ui.inside(mx, my, this.dropdownX(), top + 5, 123, 27)) {
				this.openDropdown = row;
				this.dropdownAnimation = new UiAnim(220, 220);
				return true;
			}
			if (row.setting.type == ModuleSetting.Type.BOOLEAN2) {
				int px = this.pickerX();
				int py = top + 5;
				if (Ui.inside(mx, my, px, py, 175, 32)) {
					this.activeSearch = row;
					String queryText = row.pickerQuery == null ? "" : row.pickerQuery;
					this.cursor = this.cursorAt(queryText, px + 4.0F, mx);
					this.selectionStart = this.cursor;
					return true;
				}
				int gridY = py + 40;
				if (Ui.inside(mx, my, px, gridY, 175, PICKER_VIEW_HEIGHT)) {
					List<PickerEntry> items = this.pickerItems(row);
					int col = (int) ((mx - px) / PICKER_CELL);
					int gridRow = (int) ((my - gridY + row.pickerScroll) / PICKER_CELL);
					int index = gridRow * PICKER_COLUMNS + col;
					if (col >= 0 && col < PICKER_COLUMNS && gridRow >= 0 && index < items.size()) {
						row.setting.toggleListOption(items.get(index).id);
						this.parent.onSettingsChanged();
					}
					return true;
				}
			}
			if (row.setting.type == ModuleSetting.Type.COLOR) {
				int x = this.colorPickerX(row);
				if (Ui.inside(mx, my, x + 10, top + 10, 140, 64)) {
					this.activeColorBlock = row;
					this.updateColorFromBlock(row);
					return true;
				}
				if (Ui.inside(mx, my, x + 14, top + 89, 95, 8)) {
					this.activeColorHue = row;
					this.updateColorFromHue(row);
					return true;
				}
				if (Ui.inside(mx, my, x + 120, top + 82, 25, 25)) {
					row.setting.rainbow = !row.setting.rainbow;
					this.parent.onSettingsChanged();
					return true;
				}
			}
		}
		this.activeInput = null;
		this.activeSearch = null;
		return true;
	}

	public void mouseReleased() {
		this.activeSlider = null;
		this.activeColorBlock = null;
		this.activeColorHue = null;
	}

	public void mouseDragged(MouseButtonEvent event) {
		if (this.closing) {
			return;
		}
		float mx = Ui.toDesignX(this.mc, event.x());
		this.mouseX = Math.round(mx);
		if (this.activeSlider != null) {
			this.applySlider(this.activeSlider, mx);
		}
		if (this.activeColorBlock != null) {
			this.updateColorFromBlock(this.activeColorBlock);
		}
		if (this.activeColorHue != null) {
			this.updateColorFromHue(this.activeColorHue);
		}
	}

	private void applySlider(Row row, float mouseX) {
		int trackStart = this.sliderX() + 12;
		float ratio = UiMath.clamp((mouseX - trackStart) / 102.0F, 0.0F, 1.0F);
		ModuleSetting setting = row.setting;
		// Slider.method13135 rounds to the setting's decimal precision rather than
		// to a raw step multiple, which avoids float tails such as 3.3000002.
		if (setting.step <= 0.0F) {
			return;
		}
		float steps = Math.abs(setting.max - setting.min) / setting.step;
		float value = setting.min + ratio * steps * setting.step;
		float scale = (float) Math.pow(10.0D, setting.getDecimals());
		value = Math.round(value * scale) / scale;
		value = UiMath.clamp(value, Math.min(setting.min, setting.max), Math.max(setting.min, setting.max));
		setting.setNumber(value);
	}

	public boolean mouseScrolled(double guiX, double guiY, double scrollY) {
		float mx = Ui.toDesignX(this.mc, guiX);
		float my = Ui.toDesignY(this.mc, guiY);
		if (!Ui.inside(mx, my, this.x, this.y, this.width, this.height)) {
			return false;
		}
		for (Row row : this.rows) {
			if (row.setting.type != ModuleSetting.Type.BOOLEAN2) {
				continue;
			}
			int top = this.rowTop(row);
			int px = this.pickerX();
			int gridY = top + 5 + 40;
			if (Ui.inside(mx, my, px, gridY, 175, PICKER_VIEW_HEIGHT)) {
				int maxScroll = pickerMaxScroll(row, this.pickerItems(row));
				if (maxScroll > 0) {
					row.pickerScroll = UiMath.clampInt(row.pickerScroll - (int) Math.round(scrollY * 35.0D), 0,
							maxScroll);
					row.pickerScrollShownUntil = System.currentTimeMillis() + 500L;
				}
				return true;
			}
		}
		int maxScroll = Math.max(0, this.contentHeight - this.viewHeight);
		if (maxScroll > 0) {
			this.scroll = UiMath.clampInt(this.scroll - (int) Math.round(scrollY * 35.0D), 0, maxScroll);
			this.scrollShownUntil = System.currentTimeMillis() + 500L;
		}
		return true;
	}

	public boolean keyPressed(KeyEvent event) {
		if (this.activeInput == null && this.activeSearch == null) {
			return false;
		}
		if (event.isEscape()) {
			this.activeInput = null;
			this.activeSearch = null;
			return false;
		}
		String text = this.activeText();
		if (text == null) {
			return false;
		}
		int length = text.length();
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
				this.mc.keyboardHandler.setClipboard(text.substring(from, to));
			}
			return true;
		}
		if (event.isPaste()) {
			String pasted = this.mc.keyboardHandler.getClipboard();
			if (pasted != null) {
				this.replaceSelection(text, pasted);
			}
			return true;
		}
		if (event.isCut()) {
			if (this.selectionStart != this.cursor) {
				int from = Math.min(this.selectionStart, this.cursor);
				int to = Math.max(this.selectionStart, this.cursor);
				this.mc.keyboardHandler.setClipboard(text.substring(from, to));
				this.replaceSelection(text, "");
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_BACKSPACE) {
			if (this.selectionStart != this.cursor) {
				this.replaceSelection(text, "");
			} else if (this.cursor > 0) {
				String next = text.substring(0, this.cursor - 1) + text.substring(this.cursor);
				this.setActiveText(next);
				this.cursor--;
				this.selectionStart = this.cursor;
			}
			return true;
		}
		if (event.input() == InputConstants.KEY_DELETE) {
			if (this.cursor < length) {
				String next = text.substring(0, this.cursor) + text.substring(this.cursor + 1);
				this.setActiveText(next);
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
			this.selectionStart = 0;
			return true;
		}
		if (event.input() == InputConstants.KEY_END) {
			this.cursor = length;
			this.selectionStart = length;
			return true;
		}
		if (event.isConfirmation()) {
			this.activeInput = null;
			this.activeSearch = null;
			return true;
		}
		if (event.hasControlDownWithQuirk()) {
			return true;
		}
		return true;
	}

	private String activeText() {
		if (this.activeInput != null) {
			return this.activeInput.setting.getString();
		}
		if (this.activeSearch != null) {
			return this.activeSearch.pickerQuery == null ? "" : this.activeSearch.pickerQuery;
		}
		return null;
	}

	private void setActiveText(String text) {
		if (this.activeInput != null) {
			this.activeInput.setting.setString(text);
		} else if (this.activeSearch != null) {
			this.activeSearch.pickerQuery = text;
			this.activeSearch.pickerItems = null;
			this.activeSearch.pickerScroll = 0;
			this.activeSearch.pickerScrollShownUntil = 0L;
		}
	}

	private void replaceSelection(String text, String replacement) {
		int from = Math.min(this.selectionStart, this.cursor);
		int to = Math.max(this.selectionStart, this.cursor);
		String next = text.substring(0, from) + replacement + text.substring(to);
		this.setActiveText(next);
		this.cursor = from + replacement.length();
		this.selectionStart = this.cursor;
	}

	public boolean charTyped(CharacterEvent event) {
		if (this.activeInput == null && this.activeSearch == null) {
			return false;
		}
		String typed = event.codepointAsString();
		if (typed.isEmpty()) {
			return false;
		}
		String text = this.activeText();
		if (text == null) {
			return false;
		}
		this.replaceSelection(text, typed);
		return true;
	}

	private static final class Layout {
		private final List<Row> rows = new ArrayList<>();
		private int cursor;
		private int maxBottom;
	}

	private static final class Row {
		private final ModuleSetting setting;
		private int y;
		private final int grow;
		private final int extent;
		private String pickerQuery = "";
		private List<PickerEntry> pickerItems;
		private int pickerScroll;
		private float pickerScrollFade;
		private long pickerScrollShownUntil;
		private final UiAnim checkAnim;

		private Row(ModuleSetting setting, int y, int grow, int extent) {
			this.setting = setting;
			this.y = y;
			this.grow = grow;
			this.extent = extent;
			if (setting.type == ModuleSetting.Type.BOOLEAN) {
				// Checked is BACKWARDS at 0, unchecked is FORWARDS at 1 (Checkbox.java).
				this.checkAnim = new UiAnim(70, 90,
						setting.getBoolean() ? UiAnim.Direction.BACKWARDS : UiAnim.Direction.FORWARDS);
				if (!setting.getBoolean()) {
					this.checkAnim.snapToState(1.0F);
				}
			} else {
				this.checkAnim = null;
			}
		}
	}
}
