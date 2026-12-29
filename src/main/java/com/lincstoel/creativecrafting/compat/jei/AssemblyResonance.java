package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.resonance.ItemResonanceRecipe;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import com.simibubi.create.foundation.item.ItemHelper;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** A step of Create's sequenced assembly page: what makes the sound, below the other ingredients that it needs. */
public final class AssemblyResonance extends SequencedAssemblySubCategory {
    private static final int SLOT = 19;
    private static final int COLUMNS = 2;
    private static final int WIDTH = COLUMNS * SLOT;
    private static final int SLOTS_Y = 15;
    private static final int ICON_Y = 56;
    private static final float ICON_SCALE = 1.5f;

    public AssemblyResonance() {
        super(WIDTH);
    }

    /** All but the first ingredient, which is the item that is assembled. */
    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SequencedRecipe<?> step, IFocusGroup focuses, int x) {
        NonNullList<Ingredient> others = NonNullList.create();
        others.addAll(((ItemResonanceRecipe) step.getRecipe()).otherIngredients());
        var inputs = ItemHelper.condenseIngredients(others);
        for (int i = 0; i < inputs.size(); i++) {
            int inRow = Math.min(COLUMNS, inputs.size() - i / COLUMNS * COLUMNS);
            int count = inputs.get(i).getSecond().intValue();
            builder.addSlot(RecipeIngredientRole.INPUT, x + (WIDTH - inRow * SLOT) / 2 + i % COLUMNS * SLOT + 1,
                            SLOTS_Y + i / COLUMNS * SLOT)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                    .addItemStacks(AllowedInputs.of(CreativeCraftingConfig.ITEM_RESONANCE, inputs.get(i).getFirst())
                            .stream().map(stack -> stack.copyWithCount(count)).toList());
        }
    }

    @Override
    public void draw(SequencedRecipe<?> step, GuiGraphics graphics, double mouseX, double mouseY, int index) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate((WIDTH - 16 * ICON_SCALE) / 2, ICON_Y, 0);
        pose.scale(ICON_SCALE, ICON_SCALE, 1);
        graphics.renderItem(new ItemStack(((ItemResonanceRecipe) step.getRecipe()).tone().shown()), 0, 0);
        pose.popPose();
    }
}
