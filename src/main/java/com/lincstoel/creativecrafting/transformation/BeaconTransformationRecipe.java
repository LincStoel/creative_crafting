package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** For items that pass through the beam of a beacon. */
public final class BeaconTransformationRecipe extends TransformationRecipe {
    public BeaconTransformationRecipe(ProcessingRecipeParams params, boolean levitates) {
        super(AllCreativeCraftingRecipes.BEACON_TRANSFORMATION, params, levitates);
    }

    @Override
    public boolean worksAt(Level level, BlockPos pos) {
        return isInBeam(level, pos);
    }

    /** Whether there is an active beacon below, with nothing in between that blocks its beam. */
    static boolean isInBeam(Level level, BlockPos pos) {
        if (!level.isLoaded(pos))
            return false;
        int top = Math.min(pos.getY(), level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()));
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos(pos.getX(), top, pos.getZ());
        while (below.getY() > level.getMinBuildHeight()) {
            BlockState state = level.getBlockState(below.move(0, -1, 0));
            if (state.is(Blocks.BEACON))
                return level.getBlockEntity(below) instanceof BeaconBlockEntity beacon
                        && !beacon.getBeamSections().isEmpty();
            // The same blocks that stop the beam.
            if (state.getLightBlock(level, below) >= 15 && !state.is(Blocks.BEDROCK))
                return false;
        }
        return false;
    }

    public static final class Serializer implements RecipeSerializer<BeaconTransformationRecipe> {
        private static final MapCodec<BeaconTransformationRecipe> CODEC =
                RecordCodecBuilder.<BeaconTransformationRecipe>mapCodec(instance -> instance.group(
                        ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                        LEVITATE_CODEC.forGetter(TransformationRecipe::levitates)
                ).apply(instance, BeaconTransformationRecipe::new)
        ).validate(TransformationRecipe::validated);
        private static final StreamCodec<RegistryFriendlyByteBuf, BeaconTransformationRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                        ByteBufCodecs.BOOL, TransformationRecipe::levitates,
                        BeaconTransformationRecipe::new);

        @Override
        public MapCodec<BeaconTransformationRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BeaconTransformationRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
