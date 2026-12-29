package com.lincstoel.creativecrafting.lightning;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.CombiningRecipe;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.ItemsInput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;

/** For items that lightning strikes. */
public final class ItemLightningRecipe extends CombiningRecipe {
    private static final Comparator<RecipeHolder<ItemLightningRecipe>> ORDER = order((recipe, other) -> 0);

    public ItemLightningRecipe(ProcessingRecipeParams params) {
        super(AllCreativeCraftingRecipes.ITEM_LIGHTNING, params);
    }

    /** The ones that work at the position, in the order to try them. */
    static List<ItemLightningRecipe> all(Level level, BlockPos pos) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.ITEM_LIGHTNING.<ItemsInput, ItemLightningRecipe>getType())
                .stream().filter(recipe -> Conditions.areMet(recipe.value(), level, pos)).sorted(ORDER)
                .map(RecipeHolder::value).toList();
    }
}
