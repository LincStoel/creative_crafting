package com.lincstoel.creativecrafting.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.gui.UIRenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Any block, seen from the same angle as Create's machines. */
final class AnimatedBlock extends AnimatedKinetics {
    private static final int SCALE = 24;
    /** Above the world, so that no blocks there hide any sides. */
    private static final BlockPos NOWHERE = new BlockPos(0, 10000, 0);

    private final BlockState state;

    AnimatedBlock(BlockState state) {
        this.state = state;
    }

    @Override
    public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(xOffset, yOffset, 200);
        pose.mulPose(Axis.XP.rotationDegrees(-15.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        blockElement(state).scale(SCALE).render(graphics);
        renderEntity(graphics, state, SCALE);
        pose.popPose();
    }

    /** Draws blocks that have no model, such as end gateways, the way their block entities look in the world. */
    static void renderEntity(GuiGraphics graphics, BlockState state, int scale) {
        if (state.getRenderShape() == RenderShape.MODEL || !(state.getBlock() instanceof EntityBlock block))
            return;
        BlockEntity entity = block.newBlockEntity(NOWHERE, state);
        if (entity == null)
            return;
        Minecraft minecraft = Minecraft.getInstance();
        entity.setLevel(minecraft.level);
        BlockEntityRenderer<BlockEntity> renderer = minecraft.getBlockEntityRenderDispatcher().getRenderer(entity);
        if (renderer == null)
            return;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.scale(scale, scale, scale);
        UIRenderHelper.flipForGuiRender(pose);
        renderer.render(entity, 0, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        graphics.flush();
        pose.popPose();
    }
}
