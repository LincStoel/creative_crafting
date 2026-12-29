package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.sandblasting.SandblastingType;
import com.lincstoel.creativecrafting.sandblasting.Sands;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.compat.jei.DoubleItemIcon;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.category.ProcessingViaFanCategory;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Create's page for washing, with the sands that the config allows in front of the fan, one after the other. */
public final class SandblastingCategory
        extends ProcessingViaFanCategory.MultiOutput<StandardProcessingRecipe<SingleRecipeInput>> {
    private static final int WIDTH = 178;
    private static final int HEIGHT = 72;
    private static final int MILLIS_PER_SAND = 1500;

    private final List<Block> sands;

    private SandblastingCategory(Info<StandardProcessingRecipe<SingleRecipeInput>> info, List<Block> sands) {
        super(info);
        this.sands = sands;
    }

    /** None if the config turns it off, or allows no sand at all. */
    static List<SandblastingCategory> forLoadedRecipes() {
        List<Block> sands = Sands.all();
        if (sands.isEmpty())
            return List.of();
        ItemStack fan = AllBlocks.ENCASED_FAN.asStack();
        fan.set(DataComponents.CUSTOM_NAME, text(".fan").withStyle(style -> style.withItalic(false)));
        List<Supplier<? extends ItemStack>> catalysts = new ArrayList<>();
        catalysts.add(() -> fan);
        for (Block sand : sands) {
            if (sand.asItem() != Items.AIR)
                catalysts.add(() -> new ItemStack(sand));
        }
        return List.of(new SandblastingCategory(new Info<>(RecipeType.createRecipeHolderType(SandblastingType.ID),
                text(""), new EmptyBackground(WIDTH, HEIGHT),
                new DoubleItemIcon(AllItems.PROPELLER::asStack, () -> new ItemStack(sands.getFirst())),
                () -> SandblastingType.recipes(Minecraft.getInstance().level).stream()
                        .filter(recipe -> AllowedInputs.allow(CreativeCraftingConfig.SANDBLASTING, recipe.value()))
                        .toList(), catalysts), sands));
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, StandardProcessingRecipe<SingleRecipeInput> recipe, IFocusGroup focuses) {
        AllowedInputs.setFanRecipe(builder, CreativeCraftingConfig.SANDBLASTING, recipe);
    }

    @Override
    protected void renderAttachedBlock(GuiGraphics graphics) {
        Block sand = sands.get((int) (Util.getMillis() / MILLIS_PER_SAND % sands.size()));
        GuiGameElement.of(sand.defaultBlockState())
                .scale(SCALE)
                .atLocal(0, 0, 2)
                .lighting(AnimatedKinetics.DEFAULT_LIGHTING)
                .render(graphics);
    }

    private static MutableComponent text(String key) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.sandblasting" + key);
    }
}
