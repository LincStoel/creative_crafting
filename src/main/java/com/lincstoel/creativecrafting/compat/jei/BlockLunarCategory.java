package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.transformation.BlockLunarRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;

import java.util.ArrayList;
import java.util.List;

/** Shows the phase of the moon that a block has to be out under. */
public final class BlockLunarCategory extends SceneCategory<BlockLunarRecipe> {
    public static final ResourceLocation ID = CreativeCrafting.rl("block_lunar_transformation");

    public BlockLunarCategory(Info<BlockLunarRecipe> info) {
        super(info);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, BlockLunarRecipe recipe, IFocusGroup focuses) {
        SlotGrid.addBlockRecipe(builder, CreativeCraftingConfig.BLOCK_LUNAR_TRANSFORMATION, recipe, INPUT_X, OUTPUT_X,
                SLOTS_Y);
    }

    @Override
    protected void drawPicture(BlockLunarRecipe recipe, GuiGraphics graphics) {
        new AnimatedMoon(cycle(recipe.moonlight().phases())).draw(graphics, WIDTH / 2 - 11, PICTURE_BOTTOM + 1);
    }

    @Override
    protected Component caption(BlockLunarRecipe recipe) {
        return text("leave", cycle(recipe.moonlight().phases()).getName(),
                StringUtil.formatTickDuration(recipe.time(), 20));
    }

    @Override
    protected List<Component> help(BlockLunarRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(text("how"));
        lines.add(text(recipe.resultBlock().isPresent() ? "block_to_block" : "block_to_items"));
        lines.addAll(TransformationCategory.Lunar.list(recipe.moonlight().phases()));
        return lines;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.block_lunar_transformation." + key, args);
    }
}
