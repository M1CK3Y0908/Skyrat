package com.skyrat.client.module;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * UI-side description of one SigmaClient setting. The catalog in
 * assets/skyrat/ui/module_catalog.json is generated from the Jello module
 * sources; this class keeps the current, editable value for the settings
 * panel. Gameplay modules that are not ported yet simply keep this value as
 * their UI state.
 */
public final class ModuleSetting {
	public enum Type {
		BOOLEAN, NUMBER, MODE, INPUT, COLOR, SUBOPTION, BOOLEAN2, FONT_SWITCH, TEXTBOX, SPEEDRAMP
	}

	public final Type type;
	public final String name;
	public final String description;
	public final Object defaultValue;
	public Object value;

	public final List<String> modes = new ArrayList<>();
	public float min;
	public float max;
	public float step;

	public boolean rainbow;
	public boolean listEnabled;
	public final List<String> listValues = new ArrayList<>();
	public final List<ModuleSetting> children = new ArrayList<>();

	private ModuleSetting(Type type, String name, String description, Object defaultValue) {
		this.type = type;
		this.name = name;
		this.description = description;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	private ModuleSetting(Type type, String name, String description, Object defaultValue, float min, float max, float step) {
		this(type, name, description, defaultValue);
		this.min = min;
		this.max = max;
		this.step = step;
	}

	private ModuleSetting(Type type, String name, String description, Object defaultValue, boolean rainbow, boolean listEnabled) {
		this(type, name, description, defaultValue);
		this.rainbow = rainbow;
		this.listEnabled = listEnabled;
	}

	public static ModuleSetting fromJson(JsonObject json) {
		Type type = Type.valueOf(json.get("type").getAsString());
		String name = json.get("name").getAsString();
		String description = optionalString(json, "description", "");
		switch (type) {
			case BOOLEAN -> {
				return new ModuleSetting(type, name, description, json.get("default").getAsBoolean());
			}
			case NUMBER -> {
				float def = json.get("default").getAsFloat();
				float min = optionalFloat(json, "min", 0.0F);
				float max = optionalFloat(json, "max", 1.0F);
				float step = optionalFloat(json, "step", 0.1F);
				return new ModuleSetting(type, name, description, def, min, max, step);
			}
			case MODE -> {
				String def = optionalString(json, "default", "");
				ModuleSetting setting = new ModuleSetting(type, name, description, def);
				if (json.has("modes")) {
					for (JsonElement element : json.getAsJsonArray("modes")) {
						if (!element.isJsonNull()) {
							setting.modes.add(element.getAsString());
						}
					}
				}
				if (setting.modes.isEmpty()) {
					setting.modes.add(def);
				}
				if (def.isEmpty() || !setting.modes.contains(def)) {
					setting.value = setting.modes.get(0);
				}
				return setting;
			}
			case INPUT -> {
				return new ModuleSetting(type, name, description, optionalString(json, "default", ""));
			}
			case COLOR -> {
				int def = json.has("default") ? json.get("default").getAsInt() : 0xFFFFFFFF;
				boolean rainbow = json.has("rainbow") && json.get("rainbow").getAsBoolean();
				return new ModuleSetting(type, name, description, def, rainbow, false);
			}
			case SUBOPTION -> {
				boolean def = json.has("default") && json.get("default").getAsBoolean();
				ModuleSetting setting = new ModuleSetting(type, name, description, def, false, false);
				if (json.has("settings")) {
					for (JsonElement element : json.getAsJsonArray("settings")) {
						if (element.isJsonObject()) {
							setting.children.add(fromJson(element.getAsJsonObject()));
						}
					}
				}
				return setting;
			}
			case BOOLEAN2 -> {
				boolean enabled = json.has("enabled") && json.get("enabled").getAsBoolean();
				ModuleSetting setting = new ModuleSetting(type, name, description, List.of(), false, enabled);
				if (json.has("values")) {
					for (JsonElement element : json.getAsJsonArray("values")) {
						if (!element.isJsonNull()) {
							setting.listValues.add(element.getAsString());
						}
					}
				}
				setting.value = new ArrayList<>(setting.listValues);
				return setting;
			}
			case FONT_SWITCH -> {
				return new ModuleSetting(type, name, description, optionalString(json, "default", ""));
			}
			case TEXTBOX, SPEEDRAMP -> {
				return new ModuleSetting(type, name, description, optionalString(json, "default", ""));
			}
			default -> throw new IllegalArgumentException("Unsupported setting type: " + type);
		}
	}

	private static String optionalString(JsonObject json, String key, String fallback) {
		return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsString() : fallback;
	}

	private static float optionalFloat(JsonObject json, String key, float fallback) {
		return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsFloat() : fallback;
	}

	public boolean getBoolean() {
		return value instanceof Boolean b && b;
	}

	public void setBoolean(boolean newValue) {
		value = newValue;
	}

	public float getNumber() {
		return value instanceof Number n ? n.floatValue() : 0.0F;
	}

	public void setNumber(float newValue) {
		value = newValue;
	}

	public String getString() {
		return value == null ? "" : value.toString();
	}

	public void setString(String newValue) {
		value = newValue == null ? "" : newValue;
	}

	public int getColor() {
		int color = this.value instanceof Number n ? n.intValue() : 0xFFFFFFFF;
		if (!this.rainbow) {
			return color;
		}
		// Sigma's ColorSetting.getCurrentValue(): rainbow mode derives a cycling
		// colour from the stored RGB's saturation and brightness.
		java.awt.Color awt = new java.awt.Color(color);
		float[] hsb = java.awt.Color.RGBtoHSB(awt.getRed(), awt.getGreen(), awt.getBlue(), null);
		return java.awt.Color.getHSBColor((System.currentTimeMillis() % 4000L) / 4000.0F, hsb[1], hsb[2]).getRGB();
	}

	public void setColor(int newValue) {
		value = newValue;
	}

	@SuppressWarnings("unchecked")
	public List<String> getList() {
		if (value instanceof List<?> list) {
			return (List<String>) list;
		}
		return List.of();
	}

	public boolean isListSelected(String option) {
		return getList().contains(option);
	}

	public void toggleListOption(String option) {
		List<String> selected = new ArrayList<>(getList());
		if (!selected.remove(option)) {
			selected.add(option);
		}
		value = selected;
	}

	public int getDecimals() {
		if (step == 1.0F || step <= 0.0F) {
			return 0;
		}
		String text = Float.toString(Math.abs(step));
		int dot = text.indexOf('.');
		return dot < 0 ? 0 : text.length() - dot - 1;
	}

	public String formatNumber(float number) {
		int decimals = getDecimals();
		return String.format(java.util.Locale.ROOT, "%." + decimals + "f", number);
	}

	public int getModeIndex() {
		return Math.max(0, modes.indexOf(getString()));
	}

	public void setModeIndex(int index) {
		if (index >= 0 && index < modes.size()) {
			value = modes.get(index);
		}
	}

	public void reset() {
		if (type == Type.BOOLEAN2) {
			value = new ArrayList<>(listValues);
		} else if (type == Type.SUBOPTION) {
			value = defaultValue;
			for (ModuleSetting child : children) {
				child.reset();
			}
		} else if (type == Type.MODE && defaultValue instanceof String s) {
			value = modes.contains(s) ? s : modes.get(0);
		} else {
			value = defaultValue;
		}
	}
}
