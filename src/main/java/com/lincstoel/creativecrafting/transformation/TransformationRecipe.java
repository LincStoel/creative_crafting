package com.lincstoel.creativecrafting.transformation;

import com.google.common.base.Joiner;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Turns an item into another one when it passes through something. Written like Create's pressing recipes, with exactly
 * one ingredient and, except for the void, one result. Some can say whether it should {@code levitate}, which it does by
 * default.
 */
public abstract class TransformationRecipe extends StandardProcessingRecipe<SingleRecipeInput> {
    protected static final MapCodec<Boolean> LEVITATE_CODEC = Codec.BOOL.optionalFieldOf("levitate", true);

    private final boolean levitates;

    protected TransformationRecipe(IRecipeTypeInfo type, ProcessingRecipeParams params, boolean levitates) {
        super(type, params);
        this.levitates = levitates;
    }

    /** All recipes for the item, whatever it has to pass through. None if the config doesn't allow any. */
    public static List<TransformationRecipe> findAll(IRecipeTypeInfo type, ItemStack stack, Level level) {
        if (!CreativeCraftingConfig.of(type).allows(stack.getItemHolder()))
            return List.of();
        return level.getRecipeManager().getRecipesFor(type.<SingleRecipeInput, TransformationRecipe>getType(),
                new SingleRecipeInput(stack), level).stream()
                .sorted(Conditions.order()).map(RecipeHolder::value).toList();
    }

    /** Whether what the item has to pass through is in this block. */
    public abstract boolean worksAt(Level level, BlockPos pos);

    /** That, and the recipe's {@link Conditions}. */
    public final boolean isMetAt(Level level, BlockPos pos) {
        return Conditions.areMet(this, level, pos) && worksAt(level, pos);
    }

    /** Otherwise, the result keeps going the way the item did. */
    public boolean levitates() {
        return levitates;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return !input.isEmpty() && ingredients.getFirst().test(input.item());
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

    protected static <R extends TransformationRecipe> DataResult<R> validated(R recipe) {
        List<String> errors = recipe.validate();
        return errors.isEmpty() ? DataResult.success(recipe) : DataResult.error(() ->
                recipe.getClass().getSimpleName() + " failed validation:\n" + Joiner.on('\n').join(errors));
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return 1;
    }
}
