package com.mentalfrostbyte.jello.gui.impl.jello.ingame.clickgui;

import com.mentalfrostbyte.Client;
import com.mentalfrostbyte.jello.gui.base.animations.Animation;
import com.mentalfrostbyte.jello.gui.base.elements.impl.critical.Screen;
import com.mentalfrostbyte.jello.gui.combined.CustomGuiScreen;
import com.mentalfrostbyte.jello.gui.impl.jello.ingame.clickgui.groups.PanelGroup;
import com.mentalfrostbyte.jello.gui.impl.jello.ingame.clickgui.groups.SettingGroup;
import com.mentalfrostbyte.jello.module.Module;
import com.mentalfrostbyte.jello.module.data.ModuleCategory;
import com.mentalfrostbyte.jello.module.impl.gui.jello.BrainFreeze;
import com.mentalfrostbyte.jello.util.client.render.theme.ClientColors;
import com.mentalfrostbyte.jello.util.game.render.RenderUtil;
import com.mentalfrostbyte.jello.util.game.render.RenderUtil2;
import com.mentalfrostbyte.jello.util.system.math.MathHelper;
import com.mentalfrostbyte.jello.util.system.math.smoothing.EasingFunctions;
import com.mentalfrostbyte.jello.util.system.math.smoothing.QuadraticEasing;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;

/**
 * Retained Jello ClickGui screen, migrated from the 1.16.4 Sigma source. The
 * panels/module list/animations are the original implementation. Non-visual
 * parts of the old screen (music playback, IRC, config/profile persistence,
 * notifications and Audio/YouTube managers) were intentionally removed; the
 * screen is hosted by {@code SigmaClickGuiHostScreen} on 26.4.
 */
public class ClickGuiScreen extends Screen {
    private Animation animationProgress;
    private boolean animationStarted;
    private boolean animationCompleted;
    private static final int KEY_ESCAPE = InputConstants.KEY_ESCAPE;
    private static final int KEY_RIGHT_SHIFT = InputConstants.KEY_RSHIFT;

    private final Map<ModuleCategory, PanelGroup> categoryPanels = new HashMap<>();
    public BrainFreezeOverlay brainFreeze;
    public SettingGroup settingGroup;
    private Runnable onClose;

    public ClickGuiScreen() {
        super("JelloScreen");
        // Each host instance gets a fresh opening animation; the old static
        // state could leak when the host was replaced without running the close
        // animation.
        this.animationCompleted = true;
        this.animationStarted = false;
        this.addToList(this.brainFreeze = new BrainFreezeOverlay(this, "brainFreeze"));
        int x = 30;
        int y = 30;

        for (Module module : Client.getInstance().moduleManager.getModuleMap().values()) {
            if (!this.categoryPanels.containsKey(module.getCategoryBasedOnMode())) {
                PanelGroup clickGUIPanels = new PanelGroup(this, module.getCategoryBasedOnMode().name(), x, y,
                        module.getCategoryBasedOnMode());
                this.categoryPanels.put(module.getCategoryBasedOnMode(), clickGUIPanels);
                this.addToList(clickGUIPanels);

                x += clickGUIPanels.getWidthA() + 10;
                if (this.categoryPanels.size() == 4) {
                    x = 30;
                    y += clickGUIPanels.getHeightA() - 20;
                }

                clickGUIPanels.method13507(var2 -> this.runThisOnDimensionUpdate(() -> {
                    this.addToList(this.settingGroup = new SettingGroup(this, "settings", 0, 0, this.widthA,
                            this.heightA, var2));
                    this.settingGroup.setReAddChildren(true);
                }));
            }
        }

        this.animationProgress = new Animation(450, 125);
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    @Override
    public void updatePanelDimensions(int newHeight, int newWidth) {
        super.updatePanelDimensions(newHeight, newWidth);

        BrainFreeze brainFreezeModule = Client.getInstance().moduleManager.getModuleByClass(BrainFreeze.class);
        this.brainFreeze.setSelfVisible(brainFreezeModule != null && brainFreezeModule.isEnabled());

        if (this.animationProgress.getDirection() == Animation.Direction.BACKWARDS && this.settingGroup != null
                && !this.settingGroup.field20671) {
            this.settingGroup.field20671 = true;
        }

        if (this.settingGroup != null && this.settingGroup.field20671
                && this.settingGroup.animation1.calcPercent() == 0.0F) {
            this.runThisOnDimensionUpdate(() -> {
                this.removeChildren(this.settingGroup);
                this.settingGroup = null;
            });
        }

        if (animationCompleted) {
            Animation.Direction direction = animationProgress.getDirection();
            animationProgress.changeDirection(!animationStarted ? Animation.Direction.FORWARDS : Animation.Direction.BACKWARDS);
            float percent = animationProgress.calcPercent();

            if (animationProgress.getDirection() == Animation.Direction.BACKWARDS) {
                if (percent <= 0.0F) {
                    animationStarted = false;
                    this.handleAnimationCompletion(false);
                }
            } else if (percent >= 1.0F && direction == Animation.Direction.FORWARDS) {
                animationStarted = true;
                this.handleAnimationCompletion(true);
            }
        }
    }

    @Override
    public int getFPS() {
        return Minecraft.getInstance().getFps();
    }

    private void handleAnimationCompletion(boolean started) {
        animationCompleted = false;
        if (!started) {
            if (this.onClose != null) {
                this.onClose.run();
            } else {
                Minecraft.getInstance().gui.setScreen(null);
            }
        }
    }

    @Override
    public boolean onClick(int mouseX, int mouseY, int mouseButton) {
        if (mouseButton <= 1) {
            return super.onClick(mouseX, mouseY, mouseButton);
        } else {
            this.keyPressed(mouseButton);
            return false;
        }
    }

    @Override
    public void keyPressed(int keyCode) {
        super.keyPressed(keyCode);
        if (keyCode == KEY_ESCAPE || (keyCode == KEY_RIGHT_SHIFT && this.settingGroup == null && !this.method13227())) {
            if (animationCompleted) {
                animationStarted = !animationStarted;
            }
            animationCompleted = true;
        }
    }

    public float method13317(float var1, float var2) {
        return animationProgress.getDirection() != Animation.Direction.BACKWARDS
                ? (float) (Math.pow(2.0, -10.0F * var1) * Math.sin((double) (var1 - var2 / 4.0F) * (Math.PI * 2) / (double) var2) + 1.0)
                : QuadraticEasing.easeOutQuad(var1, 0.0F, 1.0F, 1.0F);
    }

    @Override
    public void draw(float partialTicks) {
        float alphaFactor = animationCompleted && !animationStarted
                ? this.method13317(animationProgress.calcPercent(), 0.8F) * 0.5F + 0.5F
                : (!animationCompleted ? 1.0F : this.method13317(animationProgress.calcPercent(), 1.0F));
        float fadeAmount = 1.0F;
        if (this.settingGroup != null) {
            float var8 = EasingFunctions.easeOutBack(this.settingGroup.animation.calcPercent(), 0.0F, 1.0F, 1.0F);
            if (this.settingGroup.animation.getDirection() == Animation.Direction.BACKWARDS) {
                var8 = MathHelper.calculateBackwardTransition(this.settingGroup.animation.calcPercent(), 0.0F, 1.0F, 1.0F);
            }
            fadeAmount -= this.settingGroup.animation.calcPercent() * 0.1F;
            alphaFactor *= 1.0F + var8 * 0.2F;
        }
        float alpha = 0.2F * partialTicks * alphaFactor;
        RenderUtil.drawRoundedRect(
                (float) this.xA,
                (float) this.yA,
                (float) (this.xA + this.widthA),
                (float) (this.yA + this.heightA),
                RenderUtil2.applyAlpha(ClientColors.DEEP_TEAL.getColor(), alpha)
        );

        for (CustomGuiScreen child : this.getChildren()) {
            float x = (float) (child.getXA() + child.getWidthA() / 2 - this.widthA / 2) * (1.0F - alphaFactor) * 0.5F;
            float y = (float) (child.getYA() + child.getHeightA() / 2 - this.heightA / 2) * (1.0F - alphaFactor) * 0.5F;
            child.draw((int) x, (int) y);
            child.method13279(1.5F - alphaFactor * 0.5F, 1.5F - alphaFactor * 0.5F);
        }

        super.draw(partialTicks * Math.min(1.0F, alphaFactor) * fadeAmount);
    }
}
