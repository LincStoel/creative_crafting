package com.lincstoel.creativecrafting.compat.jei;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.level.block.Blocks;

/** A beacon with its beam going up to the top of the page, seen from the same angle as Create's machines. */
final class AnimatedBeacon extends AnimatedKinetics {
    private static final int SCALE = 20;
    /** From the offset to the middle of the beacon's top. */
    private static final int BEAM_X = 12;
    private static final int BEAM_BOTTOM = -14;
    private static final int TEXTURE_SIZE = 16;

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(xOffset, yOffset, 200);
        pose.mulPose(Axis.XP.rotationDegrees(-15.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        blockElement(Blocks.BEACON.defaultBlockState()).scale(SCALE).render(graphics);
        pose.popPose();

        int bottom = yOffset + BEAM_BOTTOM;
        float scroll = AnimationTickHolder.getRenderTime() * .4f % TEXTURE_SIZE;
        RenderSystem.enableBlend();
        drawBeam(graphics, xOffset + BEAM_X, bottom, 5, scroll, .3f);
        drawBeam(graphics, xOffset + BEAM_X, bottom, 3, scroll, 1);
        RenderSystem.disableBlend();
    }

    private static void drawBeam(GuiGraphics graphics, int middle, int bottom, int halfWidth, float scroll, float alpha) {
        graphics.setColor(1, 1, 1, alpha);
        // The texture repeats vertically.
        graphics.blit(BeaconRenderer.BEAM_LOCATION, middle - halfWidth, 0, halfWidth * 2, bottom, 0, scroll,
                TEXTURE_SIZE, bottom, TEXTURE_SIZE, TEXTURE_SIZE);
        graphics.setColor(1, 1, 1, 1);
    }
}
