package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCraftingConfig.Section;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.Arrays;
import java.util.List;

/** Leaves out what the config doesn't allow. */
final class AllowedInputs {
    private static final int SLOT = 19;
    private static final int COLUMNS = 3;

    private AllowedInputs() {}

    static List<ItemStack> of(Section<Item> config, Ingredient ingredient) {
        return Arrays.stream(ingredient.getItems()).filter(stack -> config.allows(stack.getItemHolder())).toList();
    }

    /** Whether there is a way to do the recipe. */
    static boolean allow(Section<Item> config, Recipe<?> recipe) {
        return config.isEnabled()
                && recipe.getIngredients().stream().noneMatch(ingredient -> of(config, ingredient).isEmpty());
    }

    /** The same slots as on Create's pages for fans, which would show everything that is in a tag. */
    static void setFanRecipe(IRecipeLayoutBuilder builder, Section<Item> config, StandardProcessingRecipe<?> recipe) {
        List<ProcessingOutput> outputs = recipe.getRollableResults();
        int shift = 1 - Math.min(COLUMNS, outputs.size());
        builder.addSlot(RecipeIngredientRole.INPUT, 5 * shift + 21, 48)
                .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .addItemStacks(of(config, recipe.getIngredients().getFirst()));
        int down = outputs.size() > 9 ? 8 : 0;
        for (int i = 0; i < outputs.size(); i++) {
            ProcessingOutput output = outputs.get(i);
            builder.addSlot(RecipeIngredientRole.OUTPUT, 141 + i % COLUMNS * SLOT + 9 * shift,
                            48 - i / COLUMNS * SLOT + down)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(output), -1, -1)
                    .addItemStack(output.getStack())
                    .addRichTooltipCallback(CreateRecipeCategory.addStochasticTooltip(output));
        }
    }
}
