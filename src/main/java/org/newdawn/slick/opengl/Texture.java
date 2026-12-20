package org.newdawn.slick.opengl;

/**
 * Compatibility surface for the subset of Slick's Texture API that survives in
 * the Sigma visual code. Textures are backed by ordinary Minecraft resource
 * identifiers in the migrated client; {@link #bind()} is therefore inert.
 */
public interface Texture {
	void bind();

	int getImageWidth();

	int getImageHeight();

	int getTextureWidth();

	int getTextureHeight();

	int getWidth();

	int getHeight();

	int getTextureID();

	String getTextureRef();
}
