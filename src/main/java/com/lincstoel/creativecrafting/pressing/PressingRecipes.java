package com.lincstoel.creativecrafting.pressing;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** Pressing with things other than a mechanical press. */
public final class PressingRecipes {
    private PressingRecipes() {}

    /** The recipe a mechanical press would use, including pressing steps of sequenced assemblies. */
    public static Optional<RecipeHolder<PressingRecipe>> find(ItemStack stack, Level level) {
        Optional<RecipeHolder<PressingRecipe>> assembly = SequencedAssemblyRecipe.getRecipe(level, stack,
                AllRecipeTypes.PRESSING.getType(), PressingRecipe.class);
        return assembly.isPresent() ? assembly : AllRecipeTypes.PRESSING.find(new SingleRecipeInput(stack), level);
    }

    /** What pressing {@code pressed}, all or part of {@code item}, puts in its place on a belt or depot. */
    public static List<TransportedItemStack> applyTo(TransportedItemStack item, ItemStack pressed, Recipe<?> recipe,
            Level level) {
        item.clearFanProcessingData();
        return RecipeApplier.applyRecipeOn(level, pressed, recipe, true)
                .stream()
                .map(stack -> {
                    TransportedItemStack output = item.copy();
                    output.stack = stack;
                    output.angle = BeltHelper.isItemUpright(stack) ? 180 : level.random.nextInt(360);
                    return output;
                })
                .toList();
    }
}
