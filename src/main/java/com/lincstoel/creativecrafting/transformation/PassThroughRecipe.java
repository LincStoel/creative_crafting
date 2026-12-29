package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** For items that pass through a {@code block} that isn't solid, such as a portal: an id, tag or list. */
public final class PassThroughRecipe extends TransformationRecipe {
    private final HolderSet<Block> blocks;

    public PassThroughRecipe(ProcessingRecipeParams params, HolderSet<Block> blocks, boolean levitates) {
        super(AllCreativeCraftingRecipes.PASS_THROUGH_TRANSFORMATION, params, levitates);
        this.blocks = blocks;
    }

    public HolderSet<Block> blocks() {
        return blocks;
    }

    @Override
    public boolean worksAt(Level level, BlockPos pos) {
        return isIn(level, pos, blocks);
    }

    /** Whether the position is in one of the blocks, and things can be inside of it. */
    static boolean isIn(Level level, BlockPos pos, HolderSet<Block> blocks) {
        if (!level.isLoaded(pos))
            return false;
        BlockState state = level.getBlockState(pos);
        // Items go around corners of solid blocks, but the straight line between two ticks can cut them.
        return state.is(blocks) && !state.isCollisionShapeFullBlock(level, pos);
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        errors.addAll(validateBlocks(blocks));
        return errors;
    }

    static List<String> validateBlocks(HolderSet<Block> blocks) {
        List<String> errors = new ArrayList<>();
        // What is in a tag isn't known yet while recipes are loading.
        List<Holder<Block>> known = blocks.unwrap().right().orElse(null);
        if (known != null && known.isEmpty())
            errors.add("Recipe has no block.");
        if (known != null && known.stream().anyMatch(block -> block.value().defaultBlockState().isAir()))
            errors.add("Passing through air doesn't do anything.");
        return errors;
    }

    public static final class Serializer implements RecipeSerializer<PassThroughRecipe> {
        private static final MapCodec<PassThroughRecipe> CODEC =
                RecordCodecBuilder.<PassThroughRecipe>mapCodec(instance -> instance.group(
                        ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                        RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("block")
                                .forGetter(PassThroughRecipe::blocks),
                        LEVITATE_CODEC.forGetter(TransformationRecipe::levitates)
                ).apply(instance, PassThroughRecipe::new)
        ).validate(TransformationRecipe::validated);
        /** Sends what is in a tag rather than its name, so that clients don't depend on having the tag. */
        private static final StreamCodec<RegistryFriendlyByteBuf, PassThroughRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                        ByteBufCodecs.holderRegistry(Registries.BLOCK).apply(ByteBufCodecs.list())
                                .map(HolderSet::direct, blocks -> blocks.stream().toList()),
                        PassThroughRecipe::blocks,
                        ByteBufCodecs.BOOL, TransformationRecipe::levitates,
                        PassThroughRecipe::new);

        @Override
        public MapCodec<PassThroughRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PassThroughRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
