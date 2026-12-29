package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig.Section;
import com.lincstoel.creativecrafting.recipe.BlockRecipe;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.item.ItemHelper;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Up to three by three slots, centered around a point. */
final class SlotGrid {
    private static final int SLOT = 19;
    private static final int COLUMNS = 3;
    /** How much of a list tooltips show. Tags can have a lot. */
    static final int MAX_LISTED = 8;

    private SlotGrid() {}

    static void addInputs(IRecipeLayoutBuilder builder, Section<Item> config, NonNullList<Ingredient> ingredients,
            int centerX, int centerY) {
        var inputs = ItemHelper.condenseIngredients(ingredients);
        for (int i = 0; i < inputs.size(); i++) {
            int count = inputs.get(i).getSecond().intValue();
            builder.addSlot(RecipeIngredientRole.INPUT, x(centerX, i, inputs.size()), y(centerY, i, inputs.size()))
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                    .addItemStacks(AllowedInputs.of(config, inputs.get(i).getFirst()).stream()
                            .map(stack -> stack.copyWithCount(count)).toList());
        }
    }

    static void addOutputs(IRecipeLayoutBuilder builder, List<ProcessingOutput> outputs, int centerX, int centerY) {
        for (int i = 0; i < outputs.size(); i++) {
            ProcessingOutput output = outputs.get(i);
            builder.addSlot(RecipeIngredientRole.OUTPUT, x(centerX, i, outputs.size()), y(centerY, i, outputs.size()))
                    .setBackground(CreateRecipeCategory.getRenderedSlot(output), -1, -1)
                    .addItemStack(output.getStack())
                    .addRichTooltipCallback(CreateRecipeCategory.addStochasticTooltip(output));
        }
    }

    /** The block, and the one that replaces it or the items that it drops. */
    static void addBlockRecipe(IRecipeLayoutBuilder builder, Section<Block> config, BlockRecipe recipe, int inputX,
            int outputX, int centerY) {
        builder.addSlot(RecipeIngredientRole.INPUT, x(inputX, 0, 1), y(centerY, 0, 1))
                .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .addItemStacks(recipe.blocks().stream()
                        .filter(config::allows)
                        .map(block -> new ItemStack(block.value()))
                        .filter(stack -> !stack.isEmpty()).toList());
        recipe.resultBlock().ifPresent(block -> builder
                .addSlot(RecipeIngredientRole.OUTPUT, x(outputX, 0, 1), y(centerY, 0, 1))
                .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                .addItemStack(new ItemStack(block)));
        addOutputs(builder, recipe.results(), outputX, centerY);
    }

    /** The last line of a list that is too long. */
    static Component more(int count) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.pass_through_transformation.more", count);
    }

    /** Every row is centered, also a last one that isn't full. */
    static int x(int center, int index, int count) {
        int inRow = Math.min(COLUMNS, count - index / COLUMNS * COLUMNS);
        return center - inRow * SLOT / 2 + index % COLUMNS * SLOT + 1;
    }

    static int y(int center, int index, int count) {
        int rows = (count + COLUMNS - 1) / COLUMNS;
        return center - rows * SLOT / 2 + index / COLUMNS * SLOT + 1;
    }
}
