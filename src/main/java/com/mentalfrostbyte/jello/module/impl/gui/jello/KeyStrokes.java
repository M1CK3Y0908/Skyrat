package com.mentalfrostbyte.jello.module.impl.gui.jello;

import com.mentalfrostbyte.jello.event.impl.game.render.EventRender2DOffset;
import com.mentalfrostbyte.jello.event.impl.game.world.EventTick;
import com.mentalfrostbyte.jello.gui.base.animations.Animation;
import com.mentalfrostbyte.jello.module.Module;
import com.mentalfrostbyte.jello.module.data.ModuleCategory;
import com.mentalfrostbyte.jello.util.client.render.ResourceRegistry;
import com.mentalfrostbyte.jello.util.client.render.theme.ClientColors;
import com.mentalfrostbyte.jello.util.game.render.RenderUtil;
import com.mentalfrostbyte.jello.util.game.render.RenderUtil2;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import team.sdhq.eventBus.annotations.EventTarget;

import java.util.ArrayList;
import java.util.Iterator;

/**
 * Retained Sigma key-strokes HUD. The old 1.16.4 event-bus/keybinding code has
 * been adapted to 26.4 {@link KeyMapping}s and the visual-only client tick
 * event. The rendering code and layout are the original Sigma implementation.
 */
public class KeyStrokes extends Module {
    public int xBase = 10;
    public int yBase = 260;
    public ArrayList<KeyAnimationData> animations = new ArrayList<>();

    public KeyStrokes() {
        super(ModuleCategory.GUI, "KeyStrokes", "Shows what keybind you are pressing");
        this.setAvailableOnClassic(false);
    }

    @EventTarget
    public void onRender(EventRender2DOffset event) {
        if (this.isEnabled() && mc.player != null) {
            if (!Minecraft.getInstance().getDebugOverlay().showDebugScreen() && !mc.gui.hud.isHidden()) {
                this.yBase = event.getYOffset();

                for (Keystroke keystroke : Keystroke.values()) {
                    KeyPosition topLeftKey = keystroke.getTopLeftPosition();
                    KeyPosition bottomRightKey = keystroke.getBottomRightPosition();
                    String keyName = keystroke.bind.getTranslatedKeyMessage().getString();
                    if (keystroke.bind == mc.options.keyAttack) {
                        keyName = "L";
                    } else if (keystroke.bind == mc.options.keyUse) {
                        keyName = "R";
                    }

                    if (keystroke.getKeyBinding().isDown()) {
                        RenderUtil.drawRoundedRect(
                                (float) (this.xBase + topLeftKey.x),
                                (float) (this.yBase + topLeftKey.y),
                                (float) (this.xBase + topLeftKey.x + bottomRightKey.x),
                                (float) (this.yBase + topLeftKey.y + bottomRightKey.y),
                                RenderUtil2.applyAlpha(ClientColors.LIGHT_GREYISH_BLUE.getColor(), 0.5F)
                        );
                    } else {
                        RenderUtil.drawRoundedRect(
                                (float) (this.xBase + topLeftKey.x),
                                (float) (this.yBase + topLeftKey.y),
                                (float) (this.xBase + topLeftKey.x + bottomRightKey.x),
                                (float) (this.yBase + topLeftKey.y + bottomRightKey.y),
                                RenderUtil2.applyAlpha(ClientColors.DEEP_TEAL.getColor(), 0.5F)
                        );
                    }

                    RenderUtil.drawRoundedRect(
                            (float) (this.xBase + topLeftKey.x),
                            (float) (this.yBase + topLeftKey.y),
                            (float) bottomRightKey.x,
                            (float) bottomRightKey.y,
                            10.0F,
                            0.75F
                    );
                    RenderUtil.drawString(
                            ResourceRegistry.JelloLightFont18,
                            (float) (this.xBase + topLeftKey.x + (bottomRightKey.x - ResourceRegistry.JelloLightFont18.getWidth(keyName)) / 2),
                            (float) (this.yBase + topLeftKey.y + 12),
                            keyName,
                            ClientColors.LIGHT_GREYISH_BLUE.getColor()
                    );
                }

                Iterator<KeyAnimationData> iter = this.animations.iterator();

                while (iter.hasNext()) {
                    KeyAnimationData animationData = iter.next();
                    Keystroke keyStroke = animationData.keyStroke;
                    KeyPosition topLeftPosition = keyStroke.getTopLeftPosition();
                    KeyPosition bottomRightPosition = keyStroke.getBottomRightPosition();
                    RenderUtil.drawBlurredBackground(
                            this.xBase + topLeftPosition.x,
                            this.yBase + topLeftPosition.y,
                            this.xBase + topLeftPosition.x + bottomRightPosition.x,
                            this.yBase + topLeftPosition.y + bottomRightPosition.y
                    );
                    float maxAnimPercent = 0.7F;
                    int duplicates = 0;

                    for (KeyAnimationData animationData1 : this.animations) {
                        if (animationData1.keyStroke.equals(keyStroke)) {
                            duplicates++;
                        }
                    }

                    if (keyStroke.getKeyBinding().isDown() && animationData.animation.calcPercent() >= maxAnimPercent && duplicates < 2) {
                        animationData.animation.updateStartTime(maxAnimPercent);
                    }

                    float animPercent = animationData.animation.calcPercent();
                    float alpha = (1.0F - animPercent * (0.5F + animPercent * 0.5F)) * 0.8F;
                    int color = RenderUtil2.applyAlpha(-5658199, alpha);

                    RenderUtil.drawFilledArc(
                            (float) (this.xBase + topLeftPosition.x + bottomRightPosition.x / 2),
                            (float) (this.yBase + topLeftPosition.y + bottomRightPosition.y / 2),
                            (float) (bottomRightPosition.x - 4) * animPercent + 4.0F,
                            color
                    );
                    RenderUtil.restoreScissor();
                    if (animationData.animation.calcPercent() == 1.0F) {
                        iter.remove();
                    }
                }

                event.addOffset(160);
            }
        }
    }

    @EventTarget
    public void onTick(EventTick event) {
        if (!this.isEnabled() || mc.player == null || mc.gui.screen() != null) {
            // The old client only delivered key events while no screen was open.
            // Keep the held-state snapshot in sync so closing a screen does not
            // create phantom release animations.
            for (Keystroke keystroke : Keystroke.values()) {
                keystroke.wasDown = keystroke.getKeyBinding().isDown();
            }
            return;
        }
        for (Keystroke keystroke : Keystroke.values()) {
            boolean down = keystroke.getKeyBinding().isDown();
            if (keystroke.wasDown && !down) {
                this.animations.add(new KeyAnimationData(keystroke));
            }
            keystroke.wasDown = down;
        }
    }

    public enum Keystroke {
        Left(0.0F, 1.0F, mc.options.keyLeft),
        Right(2.0F, 1.0F, mc.options.keyRight),
        Forward(1.0F, 0.0F, mc.options.keyUp),
        Back(1.0F, 1.0F, mc.options.keyDown),
        Attack(0.0F, 2.0F, 74, mc.options.keyAttack),
        UseItem(1.02F, 2.0F, 73, mc.options.keyUse);

        public final float positionX;
        public final float positionY;
        public int width = 48;
        public int height = 48;
        public int padding = 3;
        public final KeyMapping bind;
        public boolean wasDown;

        Keystroke(float positionX, float positionY, KeyMapping bind) {
            this.positionX = positionX;
            this.positionY = positionY;
            this.bind = bind;
        }

        Keystroke(float positionX, float positionY, int width, KeyMapping bind) {
            this.positionX = positionX;
            this.positionY = positionY;
            this.bind = bind;
            this.width = width;
        }

        public KeyPosition getTopLeftPosition() {
            return new KeyPosition(
                    this, (int) (this.positionX * (float) (this.width + this.padding)), (int) (this.positionY * (float) (this.height + this.padding))
            );
        }

        public KeyPosition getBottomRightPosition() {
            return new KeyPosition(this, this.width, this.height);
        }

        public KeyMapping getKeyBinding() {
            return this.bind;
        }
    }

    public static class KeyAnimationData {
        public Keystroke keyStroke;
        public Animation animation;

        public KeyAnimationData(Keystroke keyStroke) {
            this.animation = new Animation(300, 0);
            this.keyStroke = keyStroke;
        }
    }

    public static class KeyPosition {
        public int x;
        public int y;
        public final Keystroke keystroke;

        public KeyPosition(Keystroke keystroke, int x, int y) {
            this.keystroke = keystroke;
            this.x = x;
            this.y = y;
        }
    }
}
