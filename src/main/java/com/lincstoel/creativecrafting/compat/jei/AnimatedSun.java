package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.transformation.Exposure;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The sky with the sun, and a bar below it that fills up like the one of an item that lies there. */
final class AnimatedSun extends AnimatedKinetics {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/environment/sun.png");
    private static final int TEXTURE_SIZE = 32;
    private static final int SKY_TOP = 0xFF5A8FE0;
    private static final int SKY_BOTTOM = 0xFFA9CBF5;
    private static final int SIZE = 42;
    private static final int SUN_SIZE = 40;
    private static final int BAR_CYCLE = 80;

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        int left = xOffset + 11 - SIZE / 2;
        int top = yOffset - SIZE - 5;
        graphics.fillGradient(left, top, left + SIZE, top + SIZE, SKY_TOP, SKY_BOTTOM);
        graphics.flush();

        // The texture is black around the sun. As in the world, it is added to the sky.
        int inset = (SIZE - SUN_SIZE) / 2;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
        graphics.blit(TEXTURE, left + inset, top + inset - 3, SUN_SIZE, SUN_SIZE, 0, 0, TEXTURE_SIZE, TEXTURE_SIZE,
                TEXTURE_SIZE, TEXTURE_SIZE);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();

        Exposure exposure = new Exposure(AnimationTickHolder.getTicks() % BAR_CYCLE, BAR_CYCLE);
        int barLeft = left + (SIZE - Exposure.BAR_WIDTH) / 2;
        int barTop = top + SIZE - 6;
        graphics.fill(barLeft, barTop, barLeft + Exposure.BAR_WIDTH, barTop + 2, 0xFF000000);
        graphics.fill(barLeft, barTop, barLeft + exposure.barWidth(), barTop + 1, 0xFF000000 | exposure.barColor());
    }
}
