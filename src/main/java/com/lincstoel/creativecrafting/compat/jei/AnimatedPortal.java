package com.lincstoel.creativecrafting.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The smallest upright portal, such as a nether portal, seen from the same angle as Create's machines. */
final class AnimatedPortal extends AnimatedKinetics {
    private static final int SCALE = 11;
    /** Of the frame, in blocks. */
    private static final int WIDTH = 4;
    private static final int HEIGHT = 5;

    private final BlockState frame;
    private final BlockState portal;

    AnimatedPortal(Block frame, Block portal) {
        this.frame = frame.defaultBlockState();
        this.portal = portal.defaultBlockState();
    }

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(xOffset, yOffset, 200);
        pose.mulPose(Axis.XP.rotationDegrees(-15.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        // The portal is translucent, so it comes after what is behind it.
        drawBlocks(graphics, frame, true);
        drawBlocks(graphics, portal, false);
        pose.popPose();
    }

    private void drawBlocks(GuiGraphics graphics, BlockState state, boolean onEdge) {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                boolean edge = x == 0 || x == WIDTH - 1 || y == 0 || y == HEIGHT - 1;
                if (edge == onEdge)
                    blockElement(state).atLocal(x - (WIDTH - 1) / 2.0, -y, 0).scale(SCALE).render(graphics);
            }
        }
    }
}
