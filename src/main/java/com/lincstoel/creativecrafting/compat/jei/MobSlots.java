package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCraftingConfig.Section;
import com.lincstoel.creativecrafting.recipe.EntityChange;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SpawnEggItem;

import java.util.List;

/** The mob that a recipe is for and the one it becomes, where other pages have slots, or items in slots. Looking up spawn eggs finds them. */
final class MobSlots {
    private static final int HALF_WIDTH = 20;

    private final Section<EntityType<?>> config;
    private final AnimatedEntity picture = new AnimatedEntity();

    MobSlots(Section<EntityType<?>> config) {
        this.config = config;
    }

    /** Whether there is a way to do the recipe. */
    static boolean allow(Section<EntityType<?>> config, EntityRecipe recipe) {
        return recipe.change().entities().stream().anyMatch(config::allows);
    }

    private List<EntityType<?>> inputs(EntityChange change) {
        return change.entities().stream().filter(config::allows).<EntityType<?>>map(Holder::value).toList();
    }

    void setRecipe(IRecipeLayoutBuilder builder, EntityChange change) {
        inputs(change).forEach(type -> addEgg(builder, RecipeIngredientRole.INPUT, type));
        change.resultEntity().ifPresent(type -> addEgg(builder, RecipeIngredientRole.OUTPUT, type));
        SlotGrid.addOutputs(builder, change.results(), SceneCategory.OUTPUT_X, SceneCategory.SLOTS_Y);
    }

    private static void addEgg(IRecipeLayoutBuilder builder, RecipeIngredientRole role, EntityType<?> type) {
        SpawnEggItem egg = SpawnEggItem.byId(type);
        if (egg != null)
            builder.addInvisibleIngredients(role).addItemLike(egg);
    }

    void draw(GuiGraphics graphics, EntityChange change) {
        picture.draw(graphics, SceneCategory.cycle(inputs(change)), SceneCategory.INPUT_X, SceneCategory.PICTURE_BOTTOM);
        change.resultEntity().ifPresent(type ->
                picture.draw(graphics, type, SceneCategory.OUTPUT_X, SceneCategory.PICTURE_BOTTOM));
    }

    void addTooltip(ITooltipBuilder tooltip, EntityChange change, double mouseX, double mouseY) {
        if (mouseY < 0 || mouseY > SceneCategory.PICTURE_BOTTOM)
            return;
        if (Math.abs(mouseX - SceneCategory.INPUT_X) < HALF_WIDTH) {
            List<EntityType<?>> inputs = inputs(change);
            inputs.stream().limit(SlotGrid.MAX_LISTED).forEach(type -> tooltip.add(type.getDescription()));
            if (inputs.size() > SlotGrid.MAX_LISTED)
                tooltip.add(SlotGrid.more(inputs.size() - SlotGrid.MAX_LISTED));
        } else if (Math.abs(mouseX - SceneCategory.OUTPUT_X) < HALF_WIDTH)
            change.resultEntity().ifPresent(type -> tooltip.add(type.getDescription()));
    }
}
