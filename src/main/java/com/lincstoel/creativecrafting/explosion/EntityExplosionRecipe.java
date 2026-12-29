package com.lincstoel.creativecrafting.explosion;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.CodecSerializer;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.EntityChange;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;

/** An {@link EntityChange} with an optional {@link ExplosionSource}. */
public record EntityExplosionRecipe(EntityChange change, ExplosionSource source) implements EntityRecipe {
    public static final RecipeSerializer<EntityExplosionRecipe> SERIALIZER = new CodecSerializer<>(
            RecordCodecBuilder.<EntityExplosionRecipe>mapCodec(instance -> instance.group(
                    EntityChange.CODEC.forGetter(EntityExplosionRecipe::change),
                    ExplosionSource.CODEC.forGetter(EntityExplosionRecipe::source)
            ).apply(instance, EntityExplosionRecipe::new))
                    .validate(EntityExplosionRecipe::validate),
            StreamCodec.composite(
                    EntityChange.STREAM_CODEC, EntityExplosionRecipe::change,
                    ExplosionSource.STREAM_CODEC, EntityExplosionRecipe::source,
                    EntityExplosionRecipe::new));

    /** The recipes that this explosion can do, in the order to try them. */
    static List<EntityExplosionRecipe> forExplosion(Explosion explosion, Level level) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.ENTITY_EXPLOSION
                        .<SingleRecipeInput, EntityExplosionRecipe>getType())
                .stream()
                .filter(recipe -> recipe.value().source().matches(explosion)
                        && Conditions.areMet(recipe.value(), level, BlockPos.containing(explosion.center())))
                .sorted(Comparator.<RecipeHolder<EntityExplosionRecipe>, Boolean>comparing(
                                recipe -> recipe.value().source().isAny())
                        .thenComparing(Conditions.order())
                        .thenComparing(RecipeHolder::id))
                .map(RecipeHolder::value)
                .toList();
    }

    private DataResult<EntityExplosionRecipe> validate() {
        return source.isEmptyList() ? DataResult.error(() -> "Recipe has an empty list of sources.")
                : DataResult.success(this);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.ENTITY_EXPLOSION.getType();
    }
}
