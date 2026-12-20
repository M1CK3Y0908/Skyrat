package com.skyrat.client.config;

import java.util.ArrayList;
import java.util.List;

/**
 * The profile model behind the Jello Profiles popover. SkyRat keeps the
 * profiles in memory while the game is running; the Sigma source persists
 * module state, while this UI-only port stores the profile names and current
 * selection.
 */
public final class SkyRatProfiles {
	private static final SkyRatProfiles INSTANCE = new SkyRatProfiles();
	private final List<SkyRatProfile> profiles = new ArrayList<>();
	private SkyRatProfile currentConfig;

	private SkyRatProfiles() {
		SkyRatProfile defaultProfile = new SkyRatProfile("Default");
		this.profiles.add(defaultProfile);
		this.currentConfig = defaultProfile;
	}

	public static SkyRatProfiles get() {
		return INSTANCE;
	}

	public List<SkyRatProfile> getAllConfigs() {
		return new ArrayList<>(this.profiles);
	}

	public SkyRatProfile getCurrentConfig() {
		return this.currentConfig;
	}

	public void setCurrentConfig(SkyRatProfile profile) {
		if (profile != null && this.profiles.contains(profile)) {
			this.currentConfig = profile;
		}
	}

	public SkyRatProfile getConfigByCaseInsensitiveName(String name) {
		if (name == null) {
			return null;
		}
		for (SkyRatProfile profile : this.profiles) {
			if (profile.getName().equalsIgnoreCase(name)) {
				return profile;
			}
		}
		return null;
	}

	public SkyRatProfile saveConfig(SkyRatProfile profile) {
		if (profile == null) {
			return null;
		}
		if (!this.profiles.contains(profile) && this.getConfigByCaseInsensitiveName(profile.getName()) == null) {
			this.profiles.add(profile);
		}
		return profile;
	}

	public void removeConfig(SkyRatProfile profile) {
		if (profile == null) {
			return;
		}
		this.profiles.remove(profile);
		if (this.currentConfig == profile) {
			this.currentConfig = this.profiles.isEmpty() ? null : this.profiles.get(0);
		}
	}

	/** Blank / Duplicate's unique "New Profile N" / "<current> Copy N" names. */
	public String nextName(String base) {
		for (int index = 1; ; index++) {
			String candidate = base + " " + index;
			if (this.getConfigByCaseInsensitiveName(candidate) == null) {
				return candidate;
			}
		}
	}
}
