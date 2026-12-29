package com.lincstoel.creativecrafting.crystallization;

import com.google.common.base.Joiner;
import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.fluid.RecipeFluids;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.lincstoel.creativecrafting.recipe.IngredientMatching;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

import java.util.List;
import java.util.Optional;

/**
 * Written like Create's mixing recipes, plus the {@code fluid} that the ingredients have to be in: an id, tag or list.
 * Its {@code processing_time} is how long the seed crystal has to stay submerged, in ticks.
 */
public final class CrystallizationRecipe extends StandardProcessingRecipe<CrystallizationInput> {
    private static final int MAX_ITEMS = 9;

    private final RecipeFluids fluids;

    public CrystallizationRecipe(ProcessingRecipeParams params, RecipeFluids fluids) {
        super(AllCreativeCraftingRecipes.AQUEOUS_CRYSTALLIZATION, params);
        this.fluids = fluids;
    }

    /** None if crystallization is off. */
    public static List<RecipeHolder<CrystallizationRecipe>> all(Level level) {
        if (!CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION.isEnabled())
            return List.of();
        return level.getRecipeManager().getAllRecipesFor(AllCreativeCraftingRecipes.AQUEOUS_CRYSTALLIZATION
                .<CrystallizationInput, CrystallizationRecipe>getType());
    }

    /** Empty if data packs no longer have the recipe. */
    public static Optional<CrystallizationRecipe> byId(ResourceLocation id, Level level) {
        return level.getRecipeManager().byKey(id)
                .map(RecipeHolder::value)
                .filter(CrystallizationRecipe.class::isInstance)
                .map(CrystallizationRecipe.class::cast);
    }

    /** A new seed crystal that grows into the results of this recipe. */
    public static ItemStack seed(RecipeHolder<CrystallizationRecipe> recipe, int count) {
        ItemStack seed = AllCreativeCraftingItems.SEED_CRYSTAL.toStack(count);
        seed.set(AllCreativeCraftingItems.SEED_GROWTH, new SeedGrowth(recipe.id(), 0, recipe.value().time()));
        return seed;
    }

    public RecipeFluids fluids() {
        return fluids;
    }

    public int time() {
        return getProcessingDuration();
    }

    public boolean hasIngredient(ItemStack stack) {
        return ingredients.stream().anyMatch(ingredient -> ingredient.test(stack));
    }

    /** How many items to take from each of the stacks to make one seed crystal, or empty if they don't have it all. */
    public Optional<int[]> take(List<ItemStack> stacks) {
        return IngredientMatching.take(ingredients, stacks);
    }

    @Override
    public boolean matches(CrystallizationInput input, Level level) {
        return fluids.contains(input.fluid()) && take(input.items()).isPresent();
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (ingredients.isEmpty())
            errors.add("Recipe has no item input.");
        if (results.isEmpty())
            errors.add("Recipe has no item output.");
        if (time() <= 0)
            errors.add("Recipe needs a processing_time of at least 1 tick.");
        if (fluids.isEmptyList())
            errors.add("Recipe has no fluid.");
        for (Holder<Fluid> holder : fluids.known()) {
            if (!RecipeFluids.canBePlaced(RecipeFluids.still(holder.value())))
                errors.add("Items can't be submerged in " + holder.getRegisteredName()
                        + ", as it can't be placed in the world.");
        }
        return errors;
    }

    @Override
    protected int getMaxInputCount() {
        return MAX_ITEMS;
    }

    @Override
    protected int getMaxOutputCount() {
        return MAX_ITEMS;
    }

    @Override
    protected boolean canSpecifyDuration() {
        return true;
    }

    public static final class Serializer implements RecipeSerializer<CrystallizationRecipe> {
        private static final MapCodec<CrystallizationRecipe> CODEC =
                RecordCodecBuilder.<CrystallizationRecipe>mapCodec(instance -> instance.group(
                        ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                        RecipeFluids.CODEC.fieldOf("fluid").forGetter(CrystallizationRecipe::fluids)
                ).apply(instance, CrystallizationRecipe::new)
        ).validate(recipe -> {
            List<String> errors = recipe.validate();
            return errors.isEmpty() ? DataResult.success(recipe)
                    : DataResult.error(() -> "CrystallizationRecipe failed validation:\n" + Joiner.on('\n').join(errors));
        });
        private static final StreamCodec<RegistryFriendlyByteBuf, CrystallizationRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                        RecipeFluids.STREAM_CODEC, CrystallizationRecipe::fluids,
                        CrystallizationRecipe::new);

        @Override
        public MapCodec<CrystallizationRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CrystallizationRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
