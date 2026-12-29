package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.pressing.AnvilPressingRecipe;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** Create's page for the mechanical press, with a falling anvil or other block in place of the press. */
public final class AnvilPressingCategory extends CreateRecipeCategory<AnvilPressingRecipe> {
    public static final ResourceLocation ID = CreativeCrafting.rl("anvil_pressing");
    static final int WIDTH = 177;
    static final int HEIGHT = 102;
    private static final int SLOT_Y = 68;

    private final AnimatedFallingBlock picture = new AnimatedFallingBlock();

    public AnvilPressingCategory(Info<AnvilPressingRecipe> info) {
        super(info);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, AnvilPressingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 27, SLOT_Y)
                .setBackground(getRenderedSlot(), -1, -1)
                .addItemStacks(AllowedInputs.of(CreativeCraftingConfig.ANVIL_PRESSING,
                        recipe.getIngredients().getFirst()));
        int x = 131;
        for (ProcessingOutput output : recipe.getRollableResults()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, x, SLOT_Y)
                    .setBackground(getRenderedSlot(output), -1, -1)
                    .addItemStack(output.getStack())
                    .addRichTooltipCallback(addStochasticTooltip(output));
            x += 19;
        }
        // The page is always there for anvils.
        if (!isForAnvils(recipe)) {
            recipe.fallingBlocks().stream().filter(block -> block.value().asItem() != Items.AIR).forEach(block ->
                    builder.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemLike(block.value()));
        }
    }

    private static boolean isForAnvils(AnvilPressingRecipe recipe) {
        return recipe.fallingBlocks().stream().allMatch(block -> block.is(BlockTags.ANVIL));
    }

    /** The one to show now. Tags can turn out to be empty. */
    private static Block shown(AnvilPressingRecipe recipe) {
        List<Block> blocks = recipe.fallingBlocks().stream().map(Holder::value).toList();
        return blocks.isEmpty() || isForAnvils(recipe) ? Blocks.ANVIL : SceneCategory.cycle(blocks);
    }

    @Override
    protected void draw(AnvilPressingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
            double mouseY) {
        AllGuiTextures.JEI_SHADOW.render(graphics, 61, 58);
        AllGuiTextures.JEI_LONG_ARROW.render(graphics, 52, SLOT_Y + 4);
        picture.set(shown(recipe), recipe.height());
        picture.draw(graphics, WIDTH / 2 - 11, 59);

        Component fall = isForAnvils(recipe) ? text("fall", recipe.height())
                : text("fall_block", shown(recipe).getName(), recipe.height());
        SceneCategory.drawCaption(graphics, fall, WIDTH, HEIGHT);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<AnvilPressingRecipe> recipe, IRecipeSlotsView slots,
            double mouseX, double mouseY) {
        // Anywhere but on the slots.
        if (mouseX >= 52 && mouseX < 124 && mouseY >= 0 && mouseY < SLOT_Y + 16) {
            tooltip.add(text("all_at_once"));
            HolderSet<Block> blocks = recipe.value().fallingBlocks();
            if (isForAnvils(recipe.value()) || blocks.size() < 2)
                return;
            tooltip.add(text("blocks"));
            blocks.stream().limit(SlotGrid.MAX_LISTED)
                    .forEach(block -> tooltip.add(Component.literal("- ").append(block.value().getName())));
            if (blocks.size() > SlotGrid.MAX_LISTED)
                tooltip.add(SlotGrid.more(blocks.size() - SlotGrid.MAX_LISTED));
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.anvil_pressing." + key, args);
    }
}
