package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.explosion.BlockExplosionRecipe;
import com.lincstoel.creativecrafting.explosion.EntityExplosionRecipe;
import com.lincstoel.creativecrafting.explosion.ExplosionSource;
import com.lincstoel.creativecrafting.explosion.ItemExplosionRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

/** Shows what has to explode. One page each for items, blocks and mobs. */
public abstract class ExplosionCategory<T extends Recipe<?>> extends SceneCategory<T> {
    public static final ResourceLocation ITEMS = CreativeCrafting.rl("item_explosion");
    public static final ResourceLocation BLOCKS = CreativeCrafting.rl("block_explosion");
    public static final ResourceLocation ENTITIES = CreativeCrafting.rl("entity_explosion");

    /** Shown for recipes that work with any explosion. */
    private static final List<EntityType<?>> EXAMPLES = List.of(EntityType.TNT, EntityType.CREEPER, EntityType.GHAST,
            EntityType.TNT_MINECART, EntityType.END_CRYSTAL);

    private final AnimatedEntity picture = new AnimatedEntity();

    private ExplosionCategory(Info<T> info) {
        super(info);
    }

    protected abstract ExplosionSource source(T recipe);

    protected abstract Component howTo(T recipe);

    private EntityType<?> shown(T recipe) {
        List<EntityType<?>> types = source(recipe).types();
        return cycle(types.isEmpty() ? EXAMPLES : types);
    }

    @Override
    protected void drawPicture(T recipe, GuiGraphics graphics) {
        picture.draw(graphics, shown(recipe), WIDTH / 2, PICTURE_BOTTOM);
    }

    @Override
    protected Component caption(T recipe) {
        return source(recipe).isAny() ? text("any") : text("source", shown(recipe).getDescription());
    }

    @Override
    protected List<Component> help(T recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(howTo(recipe));
        List<EntityType<?>> types = source(recipe).types();
        if (types.size() > 1) {
            lines.add(text("sources"));
            types.forEach(type -> lines.add(Component.literal("- ").append(type.getDescription())));
        }
        return lines;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.explosion." + key, args);
    }

    public static final class Items extends ExplosionCategory<ItemExplosionRecipe> {
        public Items(Info<ItemExplosionRecipe> info) {
            super(info);
        }

        @Override
        protected ExplosionSource source(ItemExplosionRecipe recipe) {
            return recipe.source();
        }

        @Override
        protected Component howTo(ItemExplosionRecipe recipe) {
            return text("items");
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, ItemExplosionRecipe recipe, IFocusGroup focuses) {
            SlotGrid.addInputs(builder, CreativeCraftingConfig.ITEM_EXPLOSION, recipe.getIngredients(), INPUT_X,
                    SLOTS_Y);
            SlotGrid.addOutputs(builder, recipe.getRollableResults(), OUTPUT_X, SLOTS_Y);
        }
    }

    public static final class Blocks extends ExplosionCategory<BlockExplosionRecipe> {
        public Blocks(Info<BlockExplosionRecipe> info) {
            super(info);
        }

        @Override
        protected ExplosionSource source(BlockExplosionRecipe recipe) {
            return recipe.source();
        }

        @Override
        protected Component howTo(BlockExplosionRecipe recipe) {
            return text(recipe.resultBlock().isPresent() ? "block_to_block" : "block_to_items");
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, BlockExplosionRecipe recipe, IFocusGroup focuses) {
            SlotGrid.addBlockRecipe(builder, CreativeCraftingConfig.BLOCK_EXPLOSION, recipe, INPUT_X, OUTPUT_X, SLOTS_Y);
        }
    }

    public static final class Entities extends ExplosionCategory<EntityExplosionRecipe> {
        private final MobSlots mobs = new MobSlots(CreativeCraftingConfig.ENTITY_EXPLOSION);

        public Entities(Info<EntityExplosionRecipe> info) {
            super(info);
        }

        @Override
        protected ExplosionSource source(EntityExplosionRecipe recipe) {
            return recipe.source();
        }

        @Override
        protected Component howTo(EntityExplosionRecipe recipe) {
            return text("entities");
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, EntityExplosionRecipe recipe, IFocusGroup focuses) {
            mobs.setRecipe(builder, recipe.change());
        }

        @Override
        protected void drawPicture(EntityExplosionRecipe recipe, GuiGraphics graphics) {
            super.drawPicture(recipe, graphics);
            mobs.draw(graphics, recipe.change());
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<EntityExplosionRecipe> recipe,
                IRecipeSlotsView slots, double mouseX, double mouseY) {
            super.getTooltip(tooltip, recipe, slots, mouseX, mouseY);
            mobs.addTooltip(tooltip, recipe.value().change(), mouseX, mouseY);
        }
    }
}
