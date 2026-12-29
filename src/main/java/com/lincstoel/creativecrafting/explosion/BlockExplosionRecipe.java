package com.lincstoel.creativecrafting.explosion;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.BlockChange;
import com.lincstoel.creativecrafting.recipe.BlockRecipe;
import com.lincstoel.creativecrafting.recipe.Conditions;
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
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;

/** A {@link BlockChange} with an optional {@link ExplosionSource}. */
public record BlockExplosionRecipe(BlockChange change, ExplosionSource source) implements BlockRecipe {
    /** The ones that ask for a source first. */
    private static final Comparator<RecipeHolder<BlockExplosionRecipe>> ORDER = Comparator
            .<RecipeHolder<BlockExplosionRecipe>, Boolean>comparing(recipe -> recipe.value().source().isAny())
            .thenComparing(Conditions.order())
            .thenComparing(RecipeHolder::id);

    /** The recipes that this explosion can do, in the order to try them. */
    static List<BlockExplosionRecipe> forExplosion(Explosion explosion, Level level) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.BLOCK_EXPLOSION
                        .<SingleRecipeInput, BlockExplosionRecipe>getType())
                .stream()
                .filter(recipe -> recipe.value().source().matches(explosion)
                        && Conditions.areMet(recipe.value(), level, BlockPos.containing(explosion.center())))
                .sorted(ORDER)
                .map(RecipeHolder::value)
                .toList();
    }

    private DataResult<BlockExplosionRecipe> validate() {
        return source.isEmptyList() ? DataResult.error(() -> "Recipe has an empty list of sources.")
                : DataResult.success(this);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AllCreativeCraftingRecipes.BLOCK_EXPLOSION.getSerializer();
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.BLOCK_EXPLOSION.getType();
    }

    public static final class Serializer implements RecipeSerializer<BlockExplosionRecipe> {
        private static final MapCodec<BlockExplosionRecipe> CODEC =
                RecordCodecBuilder.<BlockExplosionRecipe>mapCodec(instance -> instance.group(
                        BlockChange.CODEC.forGetter(BlockExplosionRecipe::change),
                        ExplosionSource.CODEC.forGetter(BlockExplosionRecipe::source)
                ).apply(instance, BlockExplosionRecipe::new)
        ).validate(BlockExplosionRecipe::validate);
        private static final StreamCodec<RegistryFriendlyByteBuf, BlockExplosionRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        BlockChange.STREAM_CODEC, BlockExplosionRecipe::change,
                        ExplosionSource.STREAM_CODEC, BlockExplosionRecipe::source,
                        BlockExplosionRecipe::new);

        @Override
        public MapCodec<BlockExplosionRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BlockExplosionRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
