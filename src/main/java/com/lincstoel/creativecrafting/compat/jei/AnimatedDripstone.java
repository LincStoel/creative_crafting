package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.client.FluidColors;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** A stalactite that hangs from a block, with drops falling off it. */
final class AnimatedDripstone extends AnimatedKinetics {
    private static final int SCALE = 18;
    private static final int CYCLE = 30;
    private static final int LAVA = 0xFFFF7B1C;
    /** From the offset to the middle of the tip. */
    private static final int DROP_X = 11;
    private static final int DROP_TOP = -20;
    private static final int DROP_BOTTOM = -3;

    private final Fluid fluid;

    AnimatedDripstone(Fluid fluid) {
        this.fluid = fluid;
    }

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(xOffset, yOffset, 200);
        pose.mulPose(Axis.XP.rotationDegrees(-15.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        blockElement(Blocks.DRIPSTONE_BLOCK.defaultBlockState()).atLocal(0, -2, 0).scale(SCALE).render(graphics);
        blockElement(Blocks.POINTED_DRIPSTONE.defaultBlockState()
                .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN)
                .setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP))
                .atLocal(0, -1, 0).scale(SCALE).render(graphics);
        pose.popPose();

        // Speeds up as it falls.
        float progress = AnimationTickHolder.getRenderTime() % CYCLE / CYCLE;
        int y = yOffset + Math.round(DROP_TOP + (DROP_BOTTOM - DROP_TOP) * progress * progress);
        int color = fluid == Fluids.LAVA ? LAVA : 0xFF000000 | FluidColors.light(fluid);
        pose.pushPose();
        pose.translate(0, 0, 300);
        graphics.fill(xOffset + DROP_X - 1, y - 3, xOffset + DROP_X + 1, y, color);
        pose.popPose();
    }
}
