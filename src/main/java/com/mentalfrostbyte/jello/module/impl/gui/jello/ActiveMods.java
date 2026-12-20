package com.mentalfrostbyte.jello.module.impl.gui.jello;

import com.mentalfrostbyte.Client;
import com.mentalfrostbyte.jello.event.impl.game.render.EventRender2DOffset;
import com.mentalfrostbyte.jello.gui.base.animations.Animation;
import com.mentalfrostbyte.jello.migration.SigmaGl;
import com.mentalfrostbyte.jello.module.Module;
import com.mentalfrostbyte.jello.module.data.ModuleCategory;
import com.mentalfrostbyte.jello.module.settings.impl.BooleanSetting;
import com.mentalfrostbyte.jello.module.settings.impl.ModeSetting;
import com.mentalfrostbyte.jello.util.client.render.ResourceRegistry;
import com.mentalfrostbyte.jello.util.client.render.Resources;
import com.mentalfrostbyte.jello.util.client.render.theme.ClientColors;
import com.mentalfrostbyte.jello.util.game.render.RenderUtil;
import com.mentalfrostbyte.jello.util.game.render.RenderUtil2;
import com.mentalfrostbyte.jello.util.system.math.smoothing.QuadraticEasing;
import net.minecraft.client.Minecraft;
import org.newdawn.slick.TrueTypeFont;
import team.sdhq.eventBus.annotations.EventTarget;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

/**
 * Retained Jello "ActiveMods" array-list HUD. The old scoreboard-offset pass
 * and Sound setting were non-visual/audio concerns and are removed; the HUD
 * rendering, size modes and scale-in animation are the original code. Since
 * this migration only ships visual modules, the list contains every other
 * registered visual module (the old filter excluded the whole GUI category).
 */
public class ActiveMods extends Module {
    public HashMap<Module, Animation> animations = new HashMap<>();
    public TrueTypeFont font = ResourceRegistry.JelloLightFont20;
    private final List<Module> activeModules = new ArrayList<>();

    public ActiveMods() {
        super(ModuleCategory.GUI, "ActiveMods", "Renders active mods");
        this.registerSetting(new ModeSetting("Size", "The font size", 0, "Normal", "Small", "Tiny"));
        this.registerSetting(new BooleanSetting("Animations", "Scale in animation", true));
        this.getSettingMap().get("Size").addObserver(set -> this.setFontSize());
        this.setAvailableOnClassic(false);
    }

    @Override
    public void onEnable() {
        this.setFontSize();
    }

    private void setFontSize() {
        switch (getStringSettingValueByName("Size")) {
            case "Normal":
                this.font = ResourceRegistry.JelloLightFont20;
                break;
            case "Small":
                this.font = ResourceRegistry.JelloLightFont18;
                break;
            default:
                this.font = ResourceRegistry.JelloLightFont14;
        }
    }

    @Override
    public void initialize() {
        this.activeModules.clear();
        this.animations.clear();

        for (Module module : Client.getInstance().moduleManager.getModuleMap().values()) {
            if (module == this) {
                continue;
            }
            this.activeModules.add(module);
            this.animations.put(module, new Animation(150, 150, Animation.Direction.BACKWARDS));
            if (this.getBooleanValueFromSettingName("Animations")) {
                this.animations.get(module).changeDirection(!module.isEnabled()
                        ? Animation.Direction.BACKWARDS : Animation.Direction.FORWARDS);
            }
        }

        this.activeModules.sort(new ModuleNameLengthComparator());
    }

    @EventTarget
    public void onRender(EventRender2DOffset event) {
        if (!this.isEnabled() || mc.player == null) {
            return;
        }
        if (Minecraft.getInstance().getDebugOverlay().showDebugScreen() || mc.gui.hud.isHidden()) {
            return;
        }

        for (Module module : this.animations.keySet()) {
            if (this.getBooleanValueFromSettingName("Animations")) {
                this.animations.get(module).changeDirection(!module.isEnabled()
                        ? Animation.Direction.BACKWARDS : Animation.Direction.FORWARDS);
            }
        }

        int margin = 10;
        float scale = 1.0F;
        int screenWidth = Minecraft.getInstance().getWindow().getScreenWidth();
        int screenHeight = margin - 4;

        if (this.font == ResourceRegistry.JelloLightFont14) {
            margin -= 3;
        }

        int color = RenderUtil2.applyAlpha(-1, 0.95F);

        for (Module module : this.activeModules) {
            float animationScale = 1.0F;
            float transparency = 1.0F;

            if (!this.getBooleanValueFromSettingName("Animations")) {
                if (!module.isEnabled()) {
                    continue;
                }
            } else {
                Animation animation = this.animations.get(module);
                if (animation == null || animation.calcPercent() == 0.0F) {
                    continue;
                }
                transparency = animation.calcPercent();
                animationScale = 0.86F + 0.14F * transparency;
            }

            String moduleName = module.getFormattedName();
            SigmaGl.glPushMatrix();

            int xPos = screenWidth - margin - this.font.getWidth(moduleName) / 2;
            int yPos = screenHeight + 12;

            SigmaGl.glTranslatef((float) xPos, (float) yPos, 0.0F);
            SigmaGl.glScalef(animationScale, animationScale, 1.0F);
            SigmaGl.glTranslatef((float) (-xPos), (float) (-yPos), 0.0F);

            float scaleFactor = (float) Math.sqrt(Math.min(1.2F, (float) this.font.getWidth(moduleName) / 63.0F));
            RenderUtil.drawImage(
                    (float) screenWidth - (float) this.font.getWidth(moduleName) * 1.5F - (float) margin - 20.0F,
                    (float) (screenHeight - 20),
                    (float) this.font.getWidth(moduleName) * 3.0F,
                    this.font.getHeight() + scale + 40,
                    Resources.shadowPNG,
                    RenderUtil2.applyAlpha(ClientColors.LIGHT_GREYISH_BLUE.getColor(), 0.36F * transparency * scaleFactor)
            );
            RenderUtil.drawString(
                    this.font, (float) (screenWidth - margin - this.font.getWidth(moduleName)), (float) screenHeight, moduleName,
                    transparency != 1.0F ? RenderUtil2.applyAlpha(-1, transparency * 0.95F) : color
            );
            SigmaGl.glPopMatrix();
            screenHeight = (int) ((float) screenHeight + (this.font.getHeight() + scale)
                    * QuadraticEasing.easeInOutQuad(transparency, 0.0F, 1.0F, 1.0F));
        }
    }

    private static class ModuleNameLengthComparator implements Comparator<Module> {
        public int compare(Module module1, Module module2) {
            int length1 = ResourceRegistry.JelloLightFont20.getWidth(module1.getName());
            int length2 = ResourceRegistry.JelloLightFont20.getWidth(module2.getName());
            if (length1 <= length2) {
                return length1 != length2 ? 1 : 0;
            } else {
                return -1;
            }
        }
    }
}
