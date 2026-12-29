package com.lincstoel.creativecrafting.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;

/** An end portal in its frame, seen from higher up than Create's machines, as it is flat. */
final class AnimatedEndPortal extends AnimatedKinetics {
    private static final int SCALE = 11;
    /** From the middle to the frame, in blocks. */
    private static final int RADIUS = 2;

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        // The middle of the picture.
        pose.translate(xOffset + 11, yOffset - 20, 200);
        pose.mulPose(Axis.XP.rotationDegrees(-35));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                boolean xEdge = Math.abs(x) == RADIUS;
                boolean zEdge = Math.abs(z) == RADIUS;
                if (xEdge && zEdge)
                    continue;
                pose.pushPose();
                pose.translate((x - .5f) * SCALE, 0, (z - .5f) * SCALE);
                if (xEdge || zEdge) {
                    Direction inward = Direction.getNearest(xEdge ? -x : 0, 0, zEdge ? -z : 0);
                    blockElement(Blocks.END_PORTAL_FRAME.defaultBlockState()
                            .setValue(EndPortalFrameBlock.FACING, inward)
                            .setValue(EndPortalFrameBlock.HAS_EYE, true)).scale(SCALE).render(graphics);
                } else
                    AnimatedBlock.renderEntity(graphics, Blocks.END_PORTAL.defaultBlockState(), SCALE);
                pose.popPose();
            }
        }
        pose.popPose();
    }
}
