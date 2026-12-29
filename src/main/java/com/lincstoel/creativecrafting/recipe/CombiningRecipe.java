package com.lincstoel.creativecrafting.recipe;

import com.google.common.base.Joiner;
import com.mojang.serialization.DataResult;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Turns up to 9 items that lie close together into up to 9 others. Written like Create's mixing recipes. */
public abstract class CombiningRecipe extends StandardProcessingRecipe<ItemsInput> {
    private static final int MAX_ITEMS = 9;

    protected CombiningRecipe(IRecipeTypeInfo type, ProcessingRecipeParams params) {
        super(type, params);
    }

    /** The most ingredients first, so that they aren't cut short by others. Ones that are otherwise equal go by id. */
    protected static <R extends CombiningRecipe> Comparator<RecipeHolder<R>> order(Comparator<R> thenBy) {
        return Comparator.<RecipeHolder<R>>comparingInt(recipe -> -recipe.value().getIngredients().size())
                .thenComparing(RecipeHolder::value, thenBy)
                .thenComparing(Conditions.order())
                .thenComparing(RecipeHolder::id);
    }

    boolean hasIngredient(ItemStack stack) {
        return ingredients.stream().anyMatch(ingredient -> ingredient.test(stack));
    }

    /** Without the first, which is the item that is assembled if this is a step of a sequenced assembly. */
    protected List<Ingredient> otherIngredients() {
        return ingredients.subList(1, ingredients.size());
    }

    /** How many items to take from each of the stacks to do this once, or empty if they don't have it all. */
    Optional<int[]> take(List<ItemStack> stacks) {
        return IngredientMatching.take(ingredients, stacks);
    }

    @Override
    public boolean matches(ItemsInput input, Level level) {
        return take(input.items()).isPresent();
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (ingredients.isEmpty())
            errors.add("Recipe has no item input.");
        if (results.isEmpty())
            errors.add("Recipe has no item output.");
        return errors;
    }

    protected static <R extends CombiningRecipe> DataResult<R> validated(R recipe) {
        List<String> errors = recipe.validate();
        return errors.isEmpty() ? DataResult.success(recipe) : DataResult.error(() ->
                recipe.getClass().getSimpleName() + " failed validation:\n" + Joiner.on('\n').join(errors));
    }

    @Override
    protected int getMaxInputCount() {
        return MAX_ITEMS;
    }

    @Override
    protected int getMaxOutputCount() {
        return MAX_ITEMS;
    }
}
