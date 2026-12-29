package com.lincstoel.creativecrafting.explosion;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.CombiningRecipe;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.ItemsInput;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;

/** Has an optional {@link ExplosionSource}. */
public final class ItemExplosionRecipe extends CombiningRecipe {
    /** The ones that ask for a source before others with as many ingredients. */
    private static final Comparator<RecipeHolder<ItemExplosionRecipe>> ORDER =
            order(Comparator.comparing(recipe -> recipe.source().isAny()));

    private final ExplosionSource source;

    public ItemExplosionRecipe(ProcessingRecipeParams params, ExplosionSource source) {
        super(AllCreativeCraftingRecipes.ITEM_EXPLOSION, params);
        this.source = source;
    }

    /** The recipes that this explosion can do, in the order to try them. */
    static List<ItemExplosionRecipe> forExplosion(Explosion explosion, Level level) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.ITEM_EXPLOSION.<ItemsInput, ItemExplosionRecipe>getType())
                .stream()
                .filter(recipe -> recipe.value().source().matches(explosion)
                        && Conditions.areMet(recipe.value(), level, BlockPos.containing(explosion.center())))
                .sorted(ORDER)
                .map(RecipeHolder::value)
                .toList();
    }

    public ExplosionSource source() {
        return source;
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (source.isEmptyList())
            errors.add("Recipe has an empty list of sources.");
        return errors;
    }

    public static final class Serializer implements RecipeSerializer<ItemExplosionRecipe> {
        private static final MapCodec<ItemExplosionRecipe> CODEC =
                RecordCodecBuilder.<ItemExplosionRecipe>mapCodec(instance -> instance.group(
                        ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                        ExplosionSource.CODEC.forGetter(ItemExplosionRecipe::source)
                ).apply(instance, ItemExplosionRecipe::new)
        ).validate(CombiningRecipe::validated);
        private static final StreamCodec<RegistryFriendlyByteBuf, ItemExplosionRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                        ExplosionSource.STREAM_CODEC, ItemExplosionRecipe::source,
                        ItemExplosionRecipe::new);

        @Override
        public MapCodec<ItemExplosionRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ItemExplosionRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
