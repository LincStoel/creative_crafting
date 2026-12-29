package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.sandblasting.Sands;
import com.lincstoel.creativecrafting.spraying.SprayingRecipe;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** Steps of Create's sequenced assembly page: a small fan with what it blows through in front. */
public abstract class AssemblyFan extends SequencedAssemblySubCategory {
    private static final int WIDTH = 28;
    private static final int SCALE = 14;

    private AssemblyFan() {
        super(WIDTH);
    }

    protected abstract GuiGameElement.GuiRenderBuilder catalyst(SequencedRecipe<?> step);

    @Override
    public void draw(SequencedRecipe<?> step, GuiGraphics graphics, double mouseX, double mouseY, int index) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(2, 62, 100);
        pose.mulPose(Axis.XP.rotationDegrees(-12.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        AnimatedKinetics.defaultBlockElement(AllPartialModels.ENCASED_FAN_INNER)
                .rotateBlock(180, 0, AnimatedKinetics.getCurrentAngle() * 16)
                .scale(SCALE)
                .render(graphics);
        AnimatedKinetics.defaultBlockElement(AllBlocks.ENCASED_FAN.getDefaultState())
                .rotateBlock(0, 180, 0)
                .scale(SCALE)
                .render(graphics);
        catalyst(step)
                .scale(SCALE)
                .atLocal(0, 0, 2)
                .lighting(AnimatedKinetics.DEFAULT_LIGHTING)
                .render(graphics);
        pose.popPose();
    }

    public static final class Sandblasting extends AssemblyFan {
        @Override
        protected GuiGameElement.GuiRenderBuilder catalyst(SequencedRecipe<?> step) {
            List<Block> sands = Sands.all();
            return GuiGameElement.of((sands.isEmpty() ? Blocks.SAND : SceneCategory.cycle(sands)).defaultBlockState());
        }
    }

    public static final class Spraying extends AssemblyFan {
        @Override
        protected GuiGameElement.GuiRenderBuilder catalyst(SequencedRecipe<?> step) {
            List<Fluid> fluids = ((SprayingRecipe) step.getRecipe()).fluids().toList();
            // Tags can turn out to be empty.
            return fluids.isEmpty() ? GuiGameElement.of(Blocks.AIR.defaultBlockState())
                    : GuiGameElement.of(SceneCategory.cycle(fluids));
        }
    }
}
