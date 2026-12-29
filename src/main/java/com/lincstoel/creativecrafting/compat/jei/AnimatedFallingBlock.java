package com.lincstoel.creativecrafting.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** A block falling as far as it needs to, to scale if that fits on the page, seen from the same angle as Create's machines. */
final class AnimatedFallingBlock extends AnimatedKinetics {
    private static final int SCALE = 16;
    private static final int CYCLE = 45;
    /** When it lets go, and when it lands, in ticks into the cycle. */
    private static final int RELEASE = 10;
    private static final int LAND = 22;

    private static final int MAX_HEIGHT = 3;

    private Block block = Blocks.ANVIL;
    private int height = MAX_HEIGHT;

    void set(Block block, int height) {
        this.block = block;
        this.height = Math.min(height, MAX_HEIGHT);
    }

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(xOffset, yOffset, 200);
        pose.mulPose(Axis.XP.rotationDegrees(-15.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        blockElement(block.defaultBlockState())
                .atLocal(0, -currentHeight(), 0)
                .scale(SCALE)
                .render(graphics);
        pose.popPose();
    }

    /** In blocks above where it lands. */
    private float currentHeight() {
        float time = AnimationTickHolder.getRenderTime() % CYCLE;
        float progress = Mth.clamp((time - RELEASE) / (LAND - RELEASE), 0, 1);
        return height * (1 - progress * progress);
    }
}
