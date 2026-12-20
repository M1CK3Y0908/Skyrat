package com.skyrat.client.config;

/** One in-memory profile shown in Sigma's Profiles popover. */
public final class SkyRatProfile {
	private String name;

	public SkyRatProfile(String name) {
		this.name = name;
	}

	public String getName() {
		return this.name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public SkyRatProfile copyWithName(String name) {
		return new SkyRatProfile(name);
	}
}
