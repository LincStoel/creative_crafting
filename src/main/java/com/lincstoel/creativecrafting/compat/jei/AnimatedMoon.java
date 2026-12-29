package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.transformation.MoonPhase;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The night sky with the moon in one of its phases. */
final class AnimatedMoon extends AnimatedKinetics {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/environment/moon_phases.png");
    /** Of each phase in the texture, which has four in a row. */
    private static final int PHASE_SIZE = 32;
    private static final int COLUMNS = 4;

    private static final int SKY_TOP = 0xFF05070F;
    private static final int SKY_BOTTOM = 0xFF141A33;
    private static final int STAR = 0xFFB8BED6;
    private static final int[][] STARS = {{4, 6}, {33, 4}, {37, 17}, {7, 31}, {30, 35}, {18, 2}, {2, 19}, {20, 37}};
    private static final int SIZE = 42;
    private static final int MOON_SIZE = 40;

    private final MoonPhase phase;

    AnimatedMoon(MoonPhase phase) {
        this.phase = phase;
    }

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        int left = xOffset + 11 - SIZE / 2;
        int top = yOffset - SIZE - 5;
        graphics.fillGradient(left, top, left + SIZE, top + SIZE, SKY_TOP, SKY_BOTTOM);
        for (int[] star : STARS)
            graphics.fill(left + star[0], top + star[1], left + star[0] + 1, top + star[1] + 1, STAR);
        graphics.flush();

        // The texture is black around the moon. As in the world, it is added to the sky.
        int inset = (SIZE - MOON_SIZE) / 2;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
        graphics.blit(TEXTURE, left + inset, top + inset, MOON_SIZE, MOON_SIZE,
                phase.ordinal() % COLUMNS * PHASE_SIZE, phase.ordinal() / COLUMNS * PHASE_SIZE, PHASE_SIZE, PHASE_SIZE,
                COLUMNS * PHASE_SIZE, 2 * PHASE_SIZE);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
