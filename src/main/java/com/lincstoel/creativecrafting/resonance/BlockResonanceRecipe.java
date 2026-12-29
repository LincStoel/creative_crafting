package com.lincstoel.creativecrafting.resonance;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.BlockChange;
import com.lincstoel.creativecrafting.recipe.BlockRecipe;
import com.lincstoel.creativecrafting.recipe.CodecSerializer;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;

/** For blocks next to something that makes a {@link Tone}. */
public record BlockResonanceRecipe(BlockChange change, Tone tone) implements BlockRecipe {
    public static final RecipeSerializer<BlockResonanceRecipe> SERIALIZER = new CodecSerializer<>(
            RecordCodecBuilder.<BlockResonanceRecipe>mapCodec(instance -> instance.group(
                    BlockChange.CODEC.forGetter(BlockResonanceRecipe::change),
                    Tone.CODEC.forGetter(BlockResonanceRecipe::tone)
            ).apply(instance, BlockResonanceRecipe::new))
                    .validate(BlockResonanceRecipe::validate),
            StreamCodec.composite(
                    BlockChange.STREAM_CODEC, BlockResonanceRecipe::change,
                    Tone.STREAM_CODEC, BlockResonanceRecipe::tone,
                    BlockResonanceRecipe::new));

    /** The recipes that this sound can do, in the order to try them. */
    static List<BlockResonanceRecipe> forSound(BlockState source, OptionalInt note, Level level, BlockPos pos) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.BLOCK_RESONANCE
                        .<SingleRecipeInput, BlockResonanceRecipe>getType())
                .stream()
                .filter(recipe -> recipe.value().tone().matches(source, note)
                        && Conditions.areMet(recipe.value(), level, pos))
                .sorted(Comparator.<RecipeHolder<BlockResonanceRecipe>, Tone>comparing(
                                recipe -> recipe.value().tone(), Tone.ORDER)
                        .thenComparing(Conditions.order())
                        .thenComparing(RecipeHolder::id))
                .map(RecipeHolder::value)
                .toList();
    }

    private DataResult<BlockResonanceRecipe> validate() {
        return tone.isEmptyList() ? DataResult.error(() -> "Recipe has an empty list of sources.")
                : DataResult.success(this);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.BLOCK_RESONANCE.getType();
    }
}
