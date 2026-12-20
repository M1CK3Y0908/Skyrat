package com.mentalfrostbyte.jello.gui.base.elements.impl.critical;

import com.google.gson.JsonObject;
import com.mentalfrostbyte.jello.gui.combined.CustomGuiScreen;
import net.minecraft.client.Minecraft;

/**
 * Root of the retained Sigma GUI hierarchy. In the migrated client this class is
 * hosted by an ordinary 26.4 screen, so it no longer needs to control the
 * Minecraft window or poll old key bindings.
 */
public abstract class Screen extends CustomGuiScreen {
	public Screen(String name) {
		super(null, name, 0, 0, Minecraft.getInstance().getWindow().getScreenWidth(),
				Minecraft.getInstance().getWindow().getScreenHeight());
	}

	public int getFPS() {
		return 30;
	}

	@Override
	public void loadConfig(JsonObject config) {
		super.loadConfig(config);
		this.setWidthA(Minecraft.getInstance().getWindow().getScreenWidth());
		this.setHeightA(Minecraft.getInstance().getWindow().getScreenHeight());
	}
}
