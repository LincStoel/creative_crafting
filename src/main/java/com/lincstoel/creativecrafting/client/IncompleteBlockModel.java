package com.lincstoel.creativecrafting.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** The model of a block, with a hole in the corner that is on the right in inventories, and gears in it. */
final class IncompleteBlockModel extends BakedModelWrapper<BakedModel> {
    /** How far inventories usually turn blocks, which puts north on the right, where the hole's model has it. */
    private static final int USUAL_TURN = 225;

    private final ItemStack block;
    private final List<BakedModel> parts;

    private IncompleteBlockModel(ItemStack block, BakedModel model, List<BakedModel> parts) {
        super(model);
        this.block = block;
        this.parts = parts;
    }

    /** Null if there is no room for a hole, as with stairs or cogwheels. */
    @Nullable
    static BakedModel create(ItemStack block, BakedModel model) {
        float turn = USUAL_TURN - model.getTransforms().getTransform(ItemDisplayContext.GUI).rotation.y();
        int quarterTurns = Mth.positiveModulo(Math.round(turn / 90), 4);
        Matrix4f turned = new Matrix4f().translate(.5f, 0, .5f)
                .rotateY(quarterTurns * Mth.HALF_PI).translate(-.5f, 0, -.5f);
        List<BakedQuad> quads = new ArrayList<>();
        for (BakedModel pass : model.getRenderPasses(block, true))
            quads.addAll(quads(pass));
        HoleSpot spot = HoleSpot.find(quads, new Matrix4f(turned).invert());
        if (spot == null)
            return null;
        return new IncompleteBlockModel(block, model, List.of(
                part(IncompleteItemLooks.HOLE, new Matrix4f(turned).mul(spot.hole())),
                part(IncompleteItemLooks.GEARS, new Matrix4f(turned).mul(spot.gears()))));
    }

    private static BakedModel part(ModelResourceLocation id, Matrix4f transform) {
        BakedModel part = Minecraft.getInstance().getModelManager().getModel(id);
        return new Part(part, QuadTransformers.applying(new Transformation(transform)).process(quads(part)));
    }

    private static List<BakedQuad> quads(BakedModel model) {
        RandomSource random = RandomSource.create();
        List<BakedQuad> quads = new ArrayList<>();
        for (Direction side : Direction.values()) {
            random.setSeed(42);
            quads.addAll(model.getQuads(null, side, random, ModelData.EMPTY, null));
        }
        random.setSeed(42);
        quads.addAll(model.getQuads(null, null, random, ModelData.EMPTY, null));
        return quads;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
        BakedModel transformed = super.applyTransform(context, pose, leftHand);
        return transformed == originalModel ? this : new IncompleteBlockModel(block, transformed, parts);
    }

    /** The block's own passes are asked about the block, as some of them depend on which one it is. */
    @Override
    public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
        List<BakedModel> passes = new ArrayList<>();
        for (BakedModel pass : originalModel.getRenderPasses(block, fabulous))
            passes.add(new Pass(pass, block));
        passes.addAll(parts);
        return passes;
    }

    private static final class Pass extends BakedModelWrapper<BakedModel> {
        private final ItemStack block;

        private Pass(BakedModel model, ItemStack block) {
            super(model);
            this.block = block;
        }

        @Override
        public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            return originalModel.getRenderTypes(block, fabulous);
        }
    }

    private static final class Part extends BakedModelWrapper<BakedModel> {
        private final List<BakedQuad> quads;

        private Part(BakedModel model, List<BakedQuad> quads) {
            super(model);
            this.quads = quads;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? quads : List.of();
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                ModelData data, @Nullable RenderType renderType) {
            return getQuads(state, side, random);
        }
    }
}
