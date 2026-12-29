package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.lightning.BlockLightningRecipe;
import com.lincstoel.creativecrafting.lightning.EntityLightningRecipe;
import com.lincstoel.creativecrafting.lightning.ItemLightningRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

/** Shows a lightning rod that is struck. One page each for items, blocks and mobs. */
public abstract class LightningCategory<T extends Recipe<?>> extends SceneCategory<T> {
    public static final ResourceLocation ITEMS = CreativeCrafting.rl("item_lightning");
    public static final ResourceLocation BLOCKS = CreativeCrafting.rl("block_lightning");
    public static final ResourceLocation ENTITIES = CreativeCrafting.rl("entity_lightning");

    private final AnimatedLightning picture = new AnimatedLightning();

    private LightningCategory(Info<T> info) {
        super(info);
    }

    @Override
    protected void drawPicture(T recipe, GuiGraphics graphics) {
        picture.draw(graphics, WIDTH / 2, PICTURE_BOTTOM);
    }

    @Override
    protected Component caption(T recipe) {
        return text("strike");
    }

    private static Component text(String key) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.lightning." + key);
    }

    public static final class Items extends LightningCategory<ItemLightningRecipe> {
        public Items(Info<ItemLightningRecipe> info) {
            super(info);
        }

        @Override
        protected List<Component> help(ItemLightningRecipe recipe) {
            return List.of(text("items"), text("rod"));
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, ItemLightningRecipe recipe, IFocusGroup focuses) {
            SlotGrid.addInputs(builder, CreativeCraftingConfig.ITEM_LIGHTNING, recipe.getIngredients(), INPUT_X,
                    SLOTS_Y);
            SlotGrid.addOutputs(builder, recipe.getRollableResults(), OUTPUT_X, SLOTS_Y);
        }
    }

    public static final class Blocks extends LightningCategory<BlockLightningRecipe> {
        public Blocks(Info<BlockLightningRecipe> info) {
            super(info);
        }

        @Override
        protected List<Component> help(BlockLightningRecipe recipe) {
            return List.of(text(recipe.resultBlock().isPresent() ? "block_to_block" : "block_to_items"),
                    text("block_rod"));
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, BlockLightningRecipe recipe, IFocusGroup focuses) {
            SlotGrid.addBlockRecipe(builder, CreativeCraftingConfig.BLOCK_LIGHTNING, recipe, INPUT_X, OUTPUT_X, SLOTS_Y);
        }
    }

    public static final class Entities extends LightningCategory<EntityLightningRecipe> {
        private final MobSlots mobs = new MobSlots(CreativeCraftingConfig.ENTITY_LIGHTNING);

        public Entities(Info<EntityLightningRecipe> info) {
            super(info);
        }

        @Override
        protected List<Component> help(EntityLightningRecipe recipe) {
            return List.of(text("entities"), text("rod"));
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, EntityLightningRecipe recipe, IFocusGroup focuses) {
            mobs.setRecipe(builder, recipe.change());
        }

        @Override
        protected void drawPicture(EntityLightningRecipe recipe, GuiGraphics graphics) {
            super.drawPicture(recipe, graphics);
            mobs.draw(graphics, recipe.change());
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<EntityLightningRecipe> recipe,
                IRecipeSlotsView slots, double mouseX, double mouseY) {
            super.getTooltip(tooltip, recipe, slots, mouseX, mouseY);
            mobs.addTooltip(tooltip, recipe.value().change(), mouseX, mouseY);
        }
    }
}
