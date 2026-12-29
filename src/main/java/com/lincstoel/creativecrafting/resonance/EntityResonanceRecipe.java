package com.lincstoel.creativecrafting.resonance;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.EntityChange;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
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

/** For mobs close to something that makes a {@link Tone}. */
public record EntityResonanceRecipe(EntityChange change, Tone tone) implements EntityRecipe {
    private static final Comparator<RecipeHolder<EntityResonanceRecipe>> ORDER = Comparator
            .<RecipeHolder<EntityResonanceRecipe>, Tone>comparing(recipe -> recipe.value().tone(), Tone.ORDER)
            .thenComparing(Conditions.order())
            .thenComparing(RecipeHolder::id);

    /** The recipes that this sound can do, in the order to try them. */
    static List<EntityResonanceRecipe> forSound(BlockState source, OptionalInt note, Level level, BlockPos pos) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.ENTITY_RESONANCE
                        .<SingleRecipeInput, EntityResonanceRecipe>getType())
                .stream()
                .filter(recipe -> recipe.value().tone().matches(source, note)
                        && Conditions.areMet(recipe.value(), level, pos))
                .sorted(ORDER)
                .map(RecipeHolder::value)
                .toList();
    }

    private DataResult<EntityResonanceRecipe> validate() {
        return tone.isEmptyList() ? DataResult.error(() -> "Recipe has an empty list of sources.")
                : DataResult.success(this);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AllCreativeCraftingRecipes.ENTITY_RESONANCE.getSerializer();
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.ENTITY_RESONANCE.getType();
    }

    public static final class Serializer implements RecipeSerializer<EntityResonanceRecipe> {
        private static final MapCodec<EntityResonanceRecipe> CODEC =
                RecordCodecBuilder.<EntityResonanceRecipe>mapCodec(instance -> instance.group(
                        EntityChange.CODEC.forGetter(EntityResonanceRecipe::change),
                        Tone.CODEC.forGetter(EntityResonanceRecipe::tone)
                ).apply(instance, EntityResonanceRecipe::new)
        ).validate(EntityResonanceRecipe::validate);
        private static final StreamCodec<RegistryFriendlyByteBuf, EntityResonanceRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        EntityChange.STREAM_CODEC, EntityResonanceRecipe::change,
                        Tone.STREAM_CODEC, EntityResonanceRecipe::tone,
                        EntityResonanceRecipe::new);

        @Override
        public MapCodec<EntityResonanceRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EntityResonanceRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
