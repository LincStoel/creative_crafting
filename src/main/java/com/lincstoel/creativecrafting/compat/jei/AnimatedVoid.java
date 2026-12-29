package com.lincstoel.creativecrafting.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** A hole in the bottom of the world, seen from as high up as {@link AnimatedEndPortal}. */
final class AnimatedVoid extends AnimatedKinetics {
    private static final int SCALE = 15;

    private final Block ground;

    AnimatedVoid(Block ground) {
        this.ground = ground;
    }

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        // The middle of the picture.
        pose.translate(xOffset + 11, yOffset - 20, 200);
        pose.mulPose(Axis.XP.rotationDegrees(-35));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean hole = x == 0 && z == 0;
                pose.pushPose();
                pose.translate((x - .5f) * SCALE, hole ? SCALE * .6f : 0, (z - .5f) * SCALE);
                blockElement((hole ? Blocks.BLACK_CONCRETE : ground).defaultBlockState()).scale(SCALE).render(graphics);
                pose.popPose();
            }
        }
        pose.popPose();
    }
}
