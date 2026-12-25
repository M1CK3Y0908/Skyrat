package com.mentalfrostbyte.jello.migration;

import com.mentalfrostbyte.Client;
import com.mentalfrostbyte.jello.event.impl.game.render.EventRender2DOffset;
import com.mentalfrostbyte.jello.event.impl.game.world.EventTick;
import com.mentalfrostbyte.jello.event.impl.player.EventUpdate;
import com.mentalfrostbyte.jello.gui.combined.impl.LoadingScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import com.mojang.blaze3d.platform.FramerateLimitTracker.FramerateThrottleReason;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.VanillaTextureProvider2d;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import team.sdhq.eventBus.EventBus;

/**
 * Entry points injected into the official 26.4.1 client by tools/patcher.
 *
 * <p>This is the bootstrap for the visual-only Sigma client. The title hook
 * hands the vanilla title screen over to the retained Sigma main menu, the tick
 * hook drives the visual-only module registry and Right Shift ClickGui bind, and
 * the HUD hook dispatches the migrated HUD modules.</p>
 */
public final class SigmaHooks {
	private static final Logger LOGGER = LoggerFactory.getLogger("SigmaMigration");
	private static boolean titleScreenPending;
	private static boolean titleSeen;
	private static boolean tickSeen;
	private static boolean rightShiftWasDown;
	private static final Identifier LOADING_BACKGROUND = Identifier.fromNamespaceAndPath("minecraft",
			"com/mentalfrostbyte/gui/resources/loading/back_loading.png");
	private static final Identifier LOADING_LOGO = Identifier.fromNamespaceAndPath("minecraft",
			"com/mentalfrostbyte/gui/resources/sigma/logo.png");
	private static Field loadingProgressField;
	private static boolean loadingProgressFieldWarned;

	private SigmaHooks() {
	}

	public static void markTitleScreen() {
		titleScreenPending = true;
		if (!titleSeen) {
			titleSeen = true;
			LOGGER.info("[Sigma] TitleScreen hook reached; opening migrated main menu");
		}
	}

	/**
	 * Called before every ARETURN of the vanilla {@code Minecraft.createTitle()}.
	 * The patched client's title was "Minecraft* 26.4.1"; the SkyRat-branded
	 * title drops the modified-client marker and keeps the version and any
	 * singleplayer/multiplayer suffix assembled by the vanilla method.
	 */
	public static String rewriteWindowTitle(String title) {
		if (title == null) {
			return null;
		}
		if (title.startsWith("Minecraft*")) {
			return "SkyRat" + title.substring("Minecraft*".length());
		}
		if (title.startsWith("Minecraft")) {
			return "SkyRat" + title.substring("Minecraft".length());
		}
		return title;
	}

	/**
	 * Called on the result of vanilla {@code FramerateLimitTracker.getFramerateLimit()}.
	 *
	 * <p>26.4.1 deliberately caps every screen without a level at 60 FPS. The
	 * moved Jello main menu is still that kind of screen, so it was held at 60
	 * even on a high-refresh display whose vsync could present it faster. Keep
	 * the vanilla cap for every other out-of-level screen (and keep the iconified
	 * and AFK limits), but let the SkyRat main menu run at the display refresh
	 * rate that vsync follows.</p>
	 */
	public static int adjustMainMenuFramerateLimit(int limit, FramerateLimitTracker tracker) {
		if (limit != 60 || tracker == null
				|| tracker.getThrottleReason() != FramerateThrottleReason.OUT_OF_LEVEL_MENU) {
			return limit;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.gui == null
				|| !(minecraft.gui.screen() instanceof SigmaMenuHostScreen)) {
			return limit;
		}
		int refreshRate = currentDisplayRefreshRate(minecraft);
		return refreshRate > 0 ? refreshRate : limit;
	}

	private static int currentDisplayRefreshRate(Minecraft minecraft) {
		Window window = minecraft.getWindow();
		if (window == null) {
			return -1;
		}
		float refreshRate = 0.0F;
		if (RenderSystem.isOnRenderThread()) {
			VideoMode mode = window.getActiveVideoMode();
			if (mode != null) {
				refreshRate = mode.getRefreshRate();
			}
		}
		if (!Float.isFinite(refreshRate) || refreshRate <= 0.0F) {
			Monitor monitor = window.findBestMonitor();
			if (monitor != null && monitor.currentMode() != null) {
				refreshRate = monitor.currentMode().getRefreshRate();
			}
		}
		if (!Float.isFinite(refreshRate) || refreshRate <= 0.0F) {
			return -1;
		}
		// FramerateLimitTracker works in whole FPS. Rounding preserves the
		// display's nominal rate (59.94 Hz -> 60, 119.88 Hz -> 120) instead of
		// placing the software limiter just below the vsync cadence.
		return Math.max(1, Math.round(refreshRate));
	}

	public static void onClientTick(Minecraft minecraft) {
		if (!tickSeen) {
			tickSeen = true;
			LOGGER.info("[Sigma] 26.4 direct client hooks active");
		}
		// Bring up the visual-only module registry once the game is ticking.
		Client.getInstance().moduleManager.initializeModules();
		if (titleScreenPending) {
			Screen screen = minecraft.gui.screen();
			if (screen instanceof TitleScreen) {
				titleScreenPending = false;
				minecraft.gui.setScreen(new SigmaMenuHostScreen());
			}
		}
		handleClickGuiKey(minecraft);
		if (minecraft.player != null) {
			EventBus.call(new EventUpdate());
		}
		EventBus.call(new EventTick());
	}

	/**
	 * The old Sigma client bound Right Shift to the ClickGui through KeyManager.
	 * As in the old KeyboardListener, the bind is only active while no screen is
	 * open; the visual-only client polls the same key here and opens the retained
	 * ClickGui over the running game.
	 */
	private static void handleClickGuiKey(Minecraft minecraft) {
		boolean rightShiftDown = InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
		if (rightShiftDown && !rightShiftWasDown) {
			Screen current = minecraft.gui.screen();
			if (minecraft.player != null && current == null && minecraft.gui.overlay() == null) {
				minecraft.gui.setScreen(new SigmaClickGuiHostScreen(null));
			}
		}
		rightShiftWasDown = rightShiftDown;
	}

	public static void renderHud(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.player == null || graphics == null) {
			return;
		}
		Client.getInstance().moduleManager.initializeModules();
		if (minecraft.getWindow().getScreenWidth() <= 0 || minecraft.getWindow().getScreenHeight() <= 0) {
			return;
		}
		float scale = SigmaUi.screenScale(minecraft);
		SigmaRenderContext.enter(graphics);
		try {
			SigmaUi.pushScaled(graphics, scale);
			EventBus.call(new EventRender2DOffset());
			SigmaUi.popScaled(graphics);
		} finally {
			SigmaRenderContext.leave();
		}
	}

	/**
	 * Called from the injected start of {@code LoadingOverlay.registerTextures}.
	 * The loading overlay renders before the resource reload has finished, so its
	 * images must be loaded from the vanilla client pack through early texture
	 * providers, exactly like the vanilla Mojang logo.
	 */
	public static void registerLoadingTextures(TextureManager textureManager) {
		if (textureManager == null) {
			return;
		}
		VanillaTextureProvider2d provider = new VanillaTextureProvider2d();
		textureManager.registerProvider(LOADING_BACKGROUND, provider);
		textureManager.registerProvider(LOADING_LOGO, provider);
		textureManager.registerProvider(SigmaUi.CIRCLE_MASK, provider);
	}

	/**
	 * The old 1.16.4 client replaced {@code ResourceLoadProgressGui} with its own
	 * {@code LoadingScreen}. In 26.4 the LoadingOverlay keeps owning the reload
	 * state machine; this hook draws the retained Sigma visuals above the vanilla
	 * overlay until the overlay is removed. It is injected before the RETURN of
	 * {@code LoadingOverlay.extractRenderState}.
	 */
	public static void renderLoadingOverlay(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || graphics == null || !(minecraft.gui.overlay() instanceof LoadingOverlay)) {
			return;
		}
		float progress = loadingProgress(minecraft);
		SigmaRenderContext.enter(graphics);
		try {
			// The vanilla overlay has already submitted its Mojang logo, progress
			// bar and any screen behind it. Start a new stratum so the retained
			// Sigma screen is deterministically drawn on top.
			graphics.nextStratum();
			SigmaUi.pushScaled(graphics, SigmaUi.screenScale(minecraft));
			LoadingScreen.xd(1.0F, progress);
			SigmaUi.popScaled(graphics);
		} finally {
			SigmaRenderContext.leave();
		}
	}

	private static float loadingProgress(Minecraft minecraft) {
		try {
			if (loadingProgressField == null) {
				Field field = LoadingOverlay.class.getDeclaredField("currentProgress");
				field.setAccessible(true);
				loadingProgressField = field;
			}
			return loadingProgressField.getFloat(minecraft.gui.overlay());
		} catch (ReflectiveOperationException | RuntimeException exception) {
			if (!loadingProgressFieldWarned) {
				loadingProgressFieldWarned = true;
				LOGGER.warn("[Sigma] Could not read LoadingOverlay progress; progress bar stays empty", exception);
			}
			return 0.0F;
		}
	}
}
