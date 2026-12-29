package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.BlockChange;
import com.lincstoel.creativecrafting.recipe.BlockRecipe;
import com.lincstoel.creativecrafting.recipe.CodecSerializer;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.List;

/** For blocks that are out at night. Its {@code processing_time} is how long it takes on average. */
public record BlockLunarRecipe(BlockChange change, Moonlight moonlight) implements BlockRecipe {
    public static final RecipeSerializer<BlockLunarRecipe> SERIALIZER = new CodecSerializer<>(
            RecordCodecBuilder.<BlockLunarRecipe>mapCodec(instance -> instance.group(
                    BlockChange.CODEC.forGetter(BlockLunarRecipe::change),
                    Moonlight.CODEC.forGetter(BlockLunarRecipe::moonlight)
            ).apply(instance, BlockLunarRecipe::new)),
            StreamCodec.composite(
                    BlockChange.STREAM_CODEC, BlockLunarRecipe::change,
                    Moonlight.STREAM_CODEC, BlockLunarRecipe::moonlight,
                    BlockLunarRecipe::new));

    /** The ones for the moon as it is now, in the order to try them. */
    static List<BlockLunarRecipe> all(Level level) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.BLOCK_LUNAR_TRANSFORMATION
                        .<SingleRecipeInput, BlockLunarRecipe>getType())
                .stream()
                .filter(recipe -> recipe.value().moonlight().isOut(level))
                .sorted(Conditions.<BlockLunarRecipe>order().thenComparing(RecipeHolder::id))
                .map(RecipeHolder::value)
                .toList();
    }

    public int time() {
        return moonlight.timeOr(CreativeCraftingConfig.BLOCK_LUNAR_DEFAULT_TIME);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.BLOCK_LUNAR_TRANSFORMATION.getType();
    }
}
