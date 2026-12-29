package com.lincstoel.creativecrafting.lightning;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.BlockChange;
import com.lincstoel.creativecrafting.recipe.BlockRecipe;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** For the block that lightning strikes. */
public record BlockLightningRecipe(BlockChange change) implements BlockRecipe {
    static Optional<BlockLightningRecipe> find(BlockState state, Level level, BlockPos pos) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.BLOCK_LIGHTNING
                        .<SingleRecipeInput, BlockLightningRecipe>getType())
                .stream()
                .filter(recipe -> state.is(recipe.value().blocks()) && Conditions.areMet(recipe.value(), level, pos))
                .min(Conditions.<BlockLightningRecipe>order().thenComparing(RecipeHolder::id))
                .map(RecipeHolder::value);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AllCreativeCraftingRecipes.BLOCK_LIGHTNING.getSerializer();
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.BLOCK_LIGHTNING.getType();
    }

    public static final class Serializer implements RecipeSerializer<BlockLightningRecipe> {
        private static final MapCodec<BlockLightningRecipe> CODEC =
                BlockChange.CODEC.xmap(BlockLightningRecipe::new, BlockLightningRecipe::change);
        private static final StreamCodec<RegistryFriendlyByteBuf, BlockLightningRecipe> STREAM_CODEC =
                BlockChange.STREAM_CODEC.map(BlockLightningRecipe::new, BlockLightningRecipe::change);

        @Override
        public MapCodec<BlockLightningRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BlockLightningRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
