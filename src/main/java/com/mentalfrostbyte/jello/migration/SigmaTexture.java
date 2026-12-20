package com.mentalfrostbyte.jello.migration;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.resources.Identifier;
import org.newdawn.slick.opengl.Texture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A legacy Slick-style {@link Texture} view over a modern Minecraft resource.
 * The constructor takes the path under {@code assets/minecraft/}; rendering
 * uses the resource identifier directly and never touches fixed-function GL.
 */
public final class SigmaTexture implements Texture {
	private static final Logger LOGGER = LoggerFactory.getLogger("SigmaMigration");

	private final String assetPath;
	private final Identifier identifier;
	private int imageWidth = -1;
	private int imageHeight = -1;

	public SigmaTexture(String assetPath) {
		this.assetPath = normalize(assetPath);
		this.identifier = Identifier.fromNamespaceAndPath("minecraft", this.assetPath);
	}

	public SigmaTexture(Identifier identifier) {
		this.assetPath = identifier.getPath();
		this.identifier = identifier;
	}

	private static String normalize(String path) {
		String result = path == null ? "" : path.replace('\\', '/');
		while (result.startsWith("/")) {
			result = result.substring(1);
		}
		if (result.startsWith("assets/minecraft/")) {
			result = result.substring("assets/minecraft/".length());
		} else if (result.startsWith("minecraft/")) {
			result = result.substring("minecraft/".length());
		}
		return result;
	}

	public String assetPath() {
		return this.assetPath;
	}

	public Identifier identifier() {
		return this.identifier;
	}

	private void ensureDimensions() {
		if (this.imageWidth >= 0 && this.imageHeight >= 0) {
			return;
		}
		String classpath = "assets/minecraft/" + this.assetPath;
		try (InputStream input = SigmaTexture.class.getClassLoader().getResourceAsStream(classpath)) {
			if (input == null) {
				LOGGER.warn("[Sigma] Texture resource not found on classpath: {}", classpath);
				this.imageWidth = 1;
				this.imageHeight = 1;
				return;
			}
			BufferedImage image = ImageIO.read(input);
			if (image == null) {
				LOGGER.warn("[Sigma] Unsupported texture image: {}", classpath);
				this.imageWidth = 1;
				this.imageHeight = 1;
				return;
			}
			this.imageWidth = image.getWidth();
			this.imageHeight = image.getHeight();
		} catch (Exception exception) {
			LOGGER.warn("[Sigma] Failed to read legacy texture dimensions for {}", classpath, exception);
			this.imageWidth = 1;
			this.imageHeight = 1;
		}
	}

	@Override
	public void bind() {
		// Modern drawing helpers use identifiers and do not require texture binding.
	}

	@Override
	public int getImageWidth() {
		this.ensureDimensions();
		return this.imageWidth;
	}

	@Override
	public int getImageHeight() {
		this.ensureDimensions();
		return this.imageHeight;
	}

	@Override
	public int getTextureWidth() {
		return this.getImageWidth();
	}

	@Override
	public int getTextureHeight() {
		return this.getImageHeight();
	}

	@Override
	public int getWidth() {
		return this.getImageWidth();
	}

	@Override
	public int getHeight() {
		return this.getImageHeight();
	}

	@Override
	public int getTextureID() {
		return this.assetPath.hashCode();
	}

	@Override
	public String getTextureRef() {
		return this.assetPath;
	}

	@Override
	public String toString() {
		return "SigmaTexture[" + this.assetPath + "]";
	}
}
