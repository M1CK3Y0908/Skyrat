package com.skyrat.client.module;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * A module entry in the Sigma-style catalog. The class carries UI state only:
 * enabled/disabled and the values of its settings. The KeyStrokes entry is the
 * one module whose enabled flag is also consumed by the ported HUD.
 */
public final class SkyRatModule {
	public final String name;
	public final String description;
	public final String category;
	public final String className;
	public final List<ModuleSetting> settings = new ArrayList<>();
	public final List<SkyRatModule> submodules = new ArrayList<>();
	private boolean enabled;

	private SkyRatModule(String name, String description, String category, String className) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.className = className;
	}

	public static SkyRatModule fromJson(JsonObject json) {
		String name = json.get("name").getAsString();
		String description = json.has("description") && !json.get("description").isJsonNull()
				? json.get("description").getAsString()
				: "";
		String category = json.has("category") && !json.get("category").isJsonNull()
				? json.get("category").getAsString()
				: "Misc";
		String className = json.has("class") && !json.get("class").isJsonNull()
				? json.get("class").getAsString()
				: name;

		SkyRatModule module = new SkyRatModule(name, description, category, className);
		if (json.has("settings")) {
			for (JsonElement element : json.getAsJsonArray("settings")) {
				if (element.isJsonObject()) {
					module.settings.add(ModuleSetting.fromJson(element.getAsJsonObject()));
				}
			}
		}
		if (json.has("submodules")) {
			JsonArray array = json.getAsJsonArray("submodules");
			for (JsonElement element : array) {
				if (element.isJsonObject()) {
					SkyRatModule submodule = fromJson(element.getAsJsonObject());
					submodule.enabled = module.enabled;
					module.submodules.add(submodule);
				}
			}
		}
		return module;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public void toggle() {
		this.enabled = !this.enabled;
	}

	public boolean isMultiMode() {
		return !submodules.isEmpty();
	}

	public ModuleSetting modeSetting() {
		if (!isMultiMode()) {
			return null;
		}
		for (ModuleSetting setting : settings) {
			if (setting.type == ModuleSetting.Type.MODE) {
				return setting;
			}
		}
		return null;
	}

	public SkyRatModule activeSubmodule() {
		if (!isMultiMode()) {
			return null;
		}
		ModuleSetting mode = modeSetting();
		String selected = mode == null ? "" : mode.getString();
		for (SkyRatModule submodule : submodules) {
			if (submodule.name.equals(selected)) {
				return submodule;
			}
		}
		return submodules.get(0);
	}

	/**
	 * Settings that should be visible in the settings panel for the current mode:
	 * parent settings (including the mode selector) followed by the active
	 * submodule's settings, like SettingPanel does.
	 */
	public List<ModuleSetting> visibleSettings() {
		List<ModuleSetting> visible = new ArrayList<>(settings);
		if (isMultiMode()) {
			SkyRatModule active = activeSubmodule();
			if (active != null) {
				visible.addAll(active.settings);
			}
		}
		return visible;
	}
}
