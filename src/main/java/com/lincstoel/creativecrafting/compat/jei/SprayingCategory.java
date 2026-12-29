package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.spraying.SprayingRecipe;
import com.lincstoel.creativecrafting.spraying.SprayingTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.compat.jei.DoubleItemIcon;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.category.ProcessingViaFanCategory;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.Comparator;
import java.util.List;

/** Create's page for washing, with another fluid in front of the fan. There is one for each fluid that has recipes. */
public final class SprayingCategory extends ProcessingViaFanCategory.MultiOutput<SprayingRecipe> {
    private static final int WIDTH = 178;
    private static final int HEIGHT = 72;

    private final Fluid fluid;

    private SprayingCategory(Info<SprayingRecipe> info, Fluid fluid) {
        super(info);
        this.fluid = fluid;
    }

    /** JEI makes its pages anew whenever recipes change, so these follow the recipes that are loaded now. */
    static List<SprayingCategory> forLoadedRecipes() {
        List<RecipeHolder<SprayingRecipe>> recipes = SprayingRecipe.all(Minecraft.getInstance().level).stream()
                .filter(recipe -> AllowedInputs.allow(CreativeCraftingConfig.SPRAYING, recipe.value()))
                .toList();
        return recipes.stream()
                .flatMap(recipe -> recipe.value().fluids())
                .distinct()
                .filter(SprayingTypes::canSpray)
                .sorted(Comparator.comparing(BuiltInRegistries.FLUID::getKey))
                .map(fluid -> create(fluid,
                        recipes.stream().filter(recipe -> recipe.value().uses(fluid)).toList()))
                .toList();
    }

    private static SprayingCategory create(Fluid fluid, List<RecipeHolder<SprayingRecipe>> recipes) {
        Component name = stack(fluid).getHoverName();
        ItemStack fan = AllBlocks.ENCASED_FAN.asStack();
        fan.set(DataComponents.CUSTOM_NAME, text(".fan", name).withStyle(style -> style.withItalic(false)));
        return new SprayingCategory(new Info<>(RecipeType.createRecipeHolderType(SprayingTypes.id(fluid)),
                text("", name), new EmptyBackground(WIDTH, HEIGHT),
                new DoubleItemIcon(AllItems.PROPELLER::asStack, () -> new ItemStack(fluid.getBucket())),
                () -> recipes, List.of(() -> fan)), fluid);
    }

    @Override
    public void registerCatalysts(IRecipeCatalystRegistration registration) {
        super.registerCatalysts(registration);
        registration.addRecipeCatalyst(NeoForgeTypes.FLUID_STACK, stack(fluid), type);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SprayingRecipe recipe, IFocusGroup focuses) {
        AllowedInputs.setFanRecipe(builder, CreativeCraftingConfig.SPRAYING, recipe);
    }

    @Override
    protected AllGuiTextures getBlockShadow() {
        return fluid.getFluidType().getLightLevel() > 0 ? AllGuiTextures.JEI_LIGHT : super.getBlockShadow();
    }

    @Override
    protected void renderAttachedBlock(GuiGraphics graphics) {
        GuiGameElement.of(fluid)
                .scale(SCALE)
                .atLocal(0, 0, 2)
                .lighting(AnimatedKinetics.DEFAULT_LIGHTING)
                .render(graphics);
    }

    private static FluidStack stack(Fluid fluid) {
        return new FluidStack(fluid, FluidType.BUCKET_VOLUME);
    }

    private static MutableComponent text(String key, Component fluid) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.spraying" + key, fluid);
    }
}
