package com.mentalfrostbyte.jello.migration;

import com.mentalfrostbyte.jello.gui.impl.jello.ingame.clickgui.ClickGuiScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 26.4 host for the retained Jello ClickGui. It mirrors the old GuiManager's
 * 20 Hz update/input forwarding while drawing the retained screen with the
 * migrated design-pixel renderer.
 */
public final class SigmaClickGuiHostScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("SigmaMigration");
    private static final int KEY_ESCAPE = InputConstants.KEY_ESCAPE;
    private static final int KEY_RIGHT_SHIFT = InputConstants.KEY_RSHIFT;

    private final Screen previousScreen;
    private ClickGuiScreen root;
    private int lastMouseX;
    private int lastMouseY;
    private int debugTicks;

    public SigmaClickGuiHostScreen(Screen previousScreen) {
        super(Component.literal("Click GUI"));
        this.previousScreen = previousScreen;
    }

    @Override
    protected void init() {
        super.init();
        this.root = new ClickGuiScreen();
        this.root.setOnClose(this::close);
    }

    private void close() {
        Screen restore = this.previousScreen;
        this.minecraft.gui.setScreen(restore);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        // The old ClickGui blurred the game behind its dim layer. 26.4's
        // screen-stratum blur reproduces that backdrop; the retained screen
        // then paints its own dark overlay and panels on top.
        graphics.blurBeforeThisStratum();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        if (this.root == null) {
            return;
        }
        int width = this.minecraft.getWindow().getScreenWidth();
        int height = this.minecraft.getWindow().getScreenHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float scale = SigmaUi.screenScale(this.minecraft);
        this.lastMouseX = Math.max(0, Math.min(width, Math.round(graphics.mouseX() / scale)));
        this.lastMouseY = Math.max(0, Math.min(height, Math.round(graphics.mouseY() / scale)));

        SigmaRenderContext.enter(graphics);
        try {
            SigmaUi.pushScaled(graphics, scale);
            this.root.draw(1.0F);
            SigmaUi.popScaled(graphics);
        } finally {
            SigmaRenderContext.leave();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.root != null) {
            this.root.updatePanelDimensions(this.lastMouseX, this.lastMouseY);
        }
        if (++this.debugTicks == 160 && Boolean.getBoolean("sigma.migration.screenshot")) {
            Screenshot.grab(this.minecraft, false);
        }
        if (this.debugTicks == 100 && Boolean.getBoolean("sigma.migration.clickguiRightClick") && this.root != null) {
            int clickX = 130;
            int clickY = 105;
            this.root.updatePanelDimensions(clickX, clickY);
            this.root.onClick(clickX, clickY, 1);
            this.root.onClick2(clickX, clickY, 1);
            LOGGER.info("[SigmaDebug] right-clicked first module row at ({},{})", clickX, clickY);
        }
        if (this.debugTicks == 130 && Boolean.getBoolean("sigma.migration.clickguiSettingClick") && this.root != null) {
            int clickX = 635;
            int clickY = 226;
            this.root.updatePanelDimensions(clickX, clickY);
            this.root.onClick(clickX, clickY, 0);
            this.root.onClick2(clickX, clickY, 0);
            LOGGER.info("[SigmaDebug] clicked ActiveMods Animations checkbox at ({},{})", clickX, clickY);
        }
        if (this.debugTicks == 200 && Boolean.getBoolean("sigma.migration.autoClose") && this.root != null) {
            LOGGER.info("[SigmaDebug] closing ClickGui through its key handler");
            this.root.keyPressed(KEY_RIGHT_SHIFT);
        }
    }

    @Override
    public void mouseMoved(double x, double y) {
        this.updatePointer(x, y);
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.root == null) {
            return super.mouseClicked(event, doubleClick);
        }
        int mouseX = Math.round(SigmaUi.toDesignX(this.minecraft, event.x()));
        int mouseY = Math.round(SigmaUi.toDesignY(this.minecraft, event.y()));
        this.setDesignPointer(mouseX, mouseY);
        this.root.updatePanelDimensions(mouseX, mouseY);
        this.root.onClick(mouseX, mouseY, event.button());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.root == null) {
            return super.mouseReleased(event);
        }
        int mouseX = Math.round(SigmaUi.toDesignX(this.minecraft, event.x()));
        int mouseY = Math.round(SigmaUi.toDesignY(this.minecraft, event.y()));
        this.setDesignPointer(mouseX, mouseY);
        this.root.updatePanelDimensions(mouseX, mouseY);
        this.root.onClick2(mouseX, mouseY, event.button());
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        this.updatePointer(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        this.updatePointer(x, y);
        if (this.root != null) {
            this.root.updatePanelDimensions(this.lastMouseX, this.lastMouseY);
            this.root.voidEvent3((float) scrollY);
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.input();
        if (this.root == null) {
            return super.keyPressed(event);
        }
        if (event.repeat() && (keyCode == KEY_ESCAPE || keyCode == KEY_RIGHT_SHIFT)) {
            return true;
        }
        this.root.keyPressed(keyCode);
        // The old GuiManager consumed all keyboard input while the ClickGui was
        // active, so movement/inventory keys cannot leak into the game behind it.
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.root != null) {
            this.root.charTyped((char) event.codepoint());
        }
        return true;
    }

    private void updatePointer(double guiX, double guiY) {
        int mouseX = Math.round(SigmaUi.toDesignX(this.minecraft, guiX));
        int mouseY = Math.round(SigmaUi.toDesignY(this.minecraft, guiY));
        this.setDesignPointer(mouseX, mouseY);
    }

    private void setDesignPointer(int mouseX, int mouseY) {
        int width = this.minecraft.getWindow().getScreenWidth();
        int height = this.minecraft.getWindow().getScreenHeight();
        this.lastMouseX = Math.max(0, Math.min(width, mouseX));
        this.lastMouseY = Math.max(0, Math.min(height, mouseY));
    }

    @Override
    public void removed() {
        this.root = null;
        super.removed();
    }
}
