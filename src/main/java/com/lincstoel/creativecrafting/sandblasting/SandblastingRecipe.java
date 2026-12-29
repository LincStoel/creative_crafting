package com.lincstoel.creativecrafting.sandblasting;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.compat.jei.AssemblyFan;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** Written like Create's sandpaper recipes, but only for fans that blow through sand. Can be a step of sequenced assemblies. */
public final class SandblastingRecipe extends StandardProcessingRecipe<SingleRecipeInput>
        implements IAssemblyRecipe {
    public SandblastingRecipe(ProcessingRecipeParams params) {
        super(AllCreativeCraftingRecipes.SANDBLASTING, params);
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

    @Override
    public Component getDescriptionForAssembly() {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.assembly.sandblasting");
    }

    @Override
    public void addRequiredMachines(Set<ItemLike> machines) {
        machines.add(AllBlocks.ENCASED_FAN.get());
    }

    @Override
    public void addAssemblyIngredients(List<Ingredient> ingredients) {}

    /** Only called with JEI. */
    @Override
    public Supplier<Supplier<SequencedAssemblySubCategory>> getJEISubCategory() {
        return () -> AssemblyFan.Sandblasting::new;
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
