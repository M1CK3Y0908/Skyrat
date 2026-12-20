package com.mentalfrostbyte.jello.module.impl.gui.jello;

import com.mentalfrostbyte.jello.event.impl.game.render.EventRender2DOffset;
import com.mentalfrostbyte.jello.migration.SigmaRenderContext;
import com.mentalfrostbyte.jello.migration.SigmaTexture;
import com.mentalfrostbyte.jello.migration.SigmaUi;
import com.mentalfrostbyte.jello.module.Module;
import com.mentalfrostbyte.jello.module.data.ModuleCategory;
import com.mentalfrostbyte.jello.util.client.render.Resources;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.newdawn.slick.opengl.Texture;
import team.sdhq.eventBus.annotations.EventTarget;
import team.sdhq.eventBus.annotations.priority.HighestPriority;

/**
 * Retained Jello-mode Sigma watermark, now branded SkyRat and toggleable as a
 * normal visual module. The old client drew the same 170x104 low-opacity mark
 * over the HUD; its background words are kept and the large word is replaced
 * with a natural-width SkyRat using the original SF UI Display Regular 56px
 * size. Like the old renderer it sits at the top-left, or at the top-centre
 * while the F3 debug overlay is open.
 */
public class Watermark extends Module {
    public Watermark() {
        super(ModuleCategory.GUI, "Watermark", "Displays the SkyRat watermark");
    }

    @EventTarget
    @HighestPriority
    public void onRender(EventRender2DOffset event) {
        if (!this.isEnabled()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        GuiGraphicsExtractor graphics = SigmaRenderContext.graphicsOrNull();
        if (minecraft == null || minecraft.player == null || graphics == null) {
            return;
        }

        boolean highDpi = minecraft.getWindow().getWidth() > minecraft.getWindow().getScreenWidth()
                || minecraft.getWindow().getHeight() > minecraft.getWindow().getScreenHeight();
        Texture texture = highDpi ? Resources.jelloWatermark2xPNG : Resources.jelloWatermarkPNG;
        if (!(texture instanceof SigmaTexture migrated)) {
            return;
        }
        int width = Resources.jelloWatermarkPNG.getImageWidth();
        int height = Resources.jelloWatermarkPNG.getImageHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        int x = 0;
        if (minecraft.getDebugOverlay().showDebugScreen()) {
            x = SigmaUi.designWidth(minecraft) / 2 - width / 2;
        }
        SigmaUi.blit(graphics, migrated, x, 0.0F, width, height, 0xFFFFFFFF);
    }
}
