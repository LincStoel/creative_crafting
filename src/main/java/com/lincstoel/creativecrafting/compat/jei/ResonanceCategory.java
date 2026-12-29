package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.resonance.BlockResonanceRecipe;
import com.lincstoel.creativecrafting.resonance.EntityResonanceRecipe;
import com.lincstoel.creativecrafting.resonance.ItemResonanceRecipe;
import com.lincstoel.creativecrafting.resonance.Tone;
import com.simibubi.create.AllBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/** Shows what has to sound, and at which pitch. One page each for items, blocks and mobs. */
public abstract class ResonanceCategory<T extends Recipe<?>> extends SceneCategory<T> {
    public static final ResourceLocation ITEMS = CreativeCrafting.rl("item_resonance");
    public static final ResourceLocation ENTITIES = CreativeCrafting.rl("entity_resonance");
    public static final ResourceLocation BLOCKS = CreativeCrafting.rl("block_resonance");
    private static final int ICON_SCALE = 2;
    private static final int ICON_SIZE = 16 * ICON_SCALE;

    private ResonanceCategory(Info<T> info) {
        super(info);
    }

    protected abstract Tone tone(T recipe);

    protected abstract List<Component> howTo(T recipe);

    @Override
    protected void drawPicture(T recipe, GuiGraphics graphics) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(WIDTH / 2f - ICON_SIZE / 2f, PICTURE_BOTTOM - ICON_SIZE - 4, 0);
        pose.scale(ICON_SCALE, ICON_SCALE, 1);
        graphics.renderItem(new ItemStack(tone(recipe).shown()), 0, 0);
        pose.popPose();
    }

    @Override
    protected Component caption(T recipe) {
        return tone(recipe).description();
    }

    @Override
    protected List<Component> help(T recipe) {
        Tone tone = tone(recipe);
        List<Component> lines = new ArrayList<>();
        lines.addAll(howTo(recipe));
        lines.add(text("sources"));
        List<Block> blocks = tone.blocksOrExamples();
        blocks.stream().limit(SlotGrid.MAX_LISTED)
                .forEach(block -> lines.add(Component.literal("- ").append(block.getName())));
        if (blocks.size() > SlotGrid.MAX_LISTED)
            lines.add(SlotGrid.more(blocks.size() - SlotGrid.MAX_LISTED));
        tone.note().ifPresent(note -> {
            if (blocks.contains(net.minecraft.world.level.block.Blocks.NOTE_BLOCK))
                lines.add(text("tune_note_block", note));
            if (blocks.contains(AllBlocks.STEAM_WHISTLE.get()))
                lines.add(text("tune_whistle", Tone.MAX_NOTE - note));
        });
        return lines;
    }

    /** What makes the sound is in the picture, but looking it up leads here. */
    protected void addSources(IRecipeLayoutBuilder builder, Tone tone) {
        tone.blocksOrExamples().stream().filter(block -> block.asItem() != net.minecraft.world.item.Items.AIR)
                .forEach(block -> builder.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemLike(block));
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.resonance." + key, args);
    }

    public static final class Items extends ResonanceCategory<ItemResonanceRecipe> {
        public Items(Info<ItemResonanceRecipe> info) {
            super(info);
        }

        @Override
        protected Tone tone(ItemResonanceRecipe recipe) {
            return recipe.tone();
        }

        @Override
        protected List<Component> howTo(ItemResonanceRecipe recipe) {
            return List.of(text("items"), text("depots"));
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, ItemResonanceRecipe recipe, IFocusGroup focuses) {
            SlotGrid.addInputs(builder, CreativeCraftingConfig.ITEM_RESONANCE, recipe.getIngredients(), INPUT_X,
                    SLOTS_Y);
            SlotGrid.addOutputs(builder, recipe.getRollableResults(), OUTPUT_X, SLOTS_Y);
            addSources(builder, recipe.tone());
        }
    }

    public static final class Entities extends ResonanceCategory<EntityResonanceRecipe> {
        private final MobSlots mobs = new MobSlots(CreativeCraftingConfig.ENTITY_RESONANCE);

        public Entities(Info<EntityResonanceRecipe> info) {
            super(info);
        }

        @Override
        protected Tone tone(EntityResonanceRecipe recipe) {
            return recipe.tone();
        }

        @Override
        protected List<Component> howTo(EntityResonanceRecipe recipe) {
            return List.of(text("entities"));
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, EntityResonanceRecipe recipe, IFocusGroup focuses) {
            mobs.setRecipe(builder, recipe.change());
            addSources(builder, recipe.tone());
        }

        @Override
        protected void drawPicture(EntityResonanceRecipe recipe, GuiGraphics graphics) {
            super.drawPicture(recipe, graphics);
            mobs.draw(graphics, recipe.change());
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<EntityResonanceRecipe> recipe,
                IRecipeSlotsView slots, double mouseX, double mouseY) {
            super.getTooltip(tooltip, recipe, slots, mouseX, mouseY);
            mobs.addTooltip(tooltip, recipe.value().change(), mouseX, mouseY);
        }
    }

    public static final class Blocks extends ResonanceCategory<BlockResonanceRecipe> {
        public Blocks(Info<BlockResonanceRecipe> info) {
            super(info);
        }

        @Override
        protected Tone tone(BlockResonanceRecipe recipe) {
            return recipe.tone();
        }

        @Override
        protected List<Component> howTo(BlockResonanceRecipe recipe) {
            return List.of(text("blocks"),
                    text(recipe.resultBlock().isPresent() ? "block_to_block" : "block_to_items"));
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, BlockResonanceRecipe recipe, IFocusGroup focuses) {
            SlotGrid.addBlockRecipe(builder, CreativeCraftingConfig.BLOCK_RESONANCE, recipe, INPUT_X, OUTPUT_X, SLOTS_Y);
            addSources(builder, recipe.tone());
        }
    }
}
