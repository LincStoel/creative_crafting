package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.crystallization.CrystallizationRecipe;
import com.lincstoel.creativecrafting.fluid.RecipeFluids;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.DoubleItemIcon;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.Comparator;
import java.util.List;

/** Ingredients on the left, the seed crystal in its fluid, and results on the right. One page per fluid with recipes. */
public final class CrystallizationCategory extends CreateRecipeCategory<CrystallizationRecipe> {
    private static final int WIDTH = 177;
    private static final int HEIGHT = 82;
    private static final int TEXT_COLOR = 0xFF404040;

    /** The middle of the slots, which are centered around it. */
    private static final int SLOTS_Y = 33;
    private static final int INPUT_X = 32;
    private static final int OUTPUT_X = WIDTH - INPUT_X;

    private static final int POOL_SCALE = 28;
    private static final int POOL_X = 58;
    private static final int POOL_WIDTH = WIDTH - 2 * POOL_X;
    private static final int POOL_HEIGHT = 66;
    /** In front of the fluid. */
    private static final int SEED_X = WIDTH / 2 - 8;
    private static final int SEED_Y = 21;

    private final Fluid fluid;

    private CrystallizationCategory(Info<CrystallizationRecipe> info, Fluid fluid) {
        super(info);
        this.fluid = fluid;
    }

    public static ResourceLocation id(Fluid still) {
        return RecipeFluids.id("aqueous_crystallization", still);
    }

    /** JEI makes its pages anew whenever recipes change, so these follow the recipes that are loaded now. */
    static List<CrystallizationCategory> forLoadedRecipes() {
        List<RecipeHolder<CrystallizationRecipe>> recipes = CrystallizationRecipe.all(Minecraft.getInstance().level)
                .stream()
                .filter(recipe -> AllowedInputs.allow(CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION, recipe.value()))
                .toList();
        return recipes.stream()
                .flatMap(recipe -> recipe.value().fluids().still())
                .distinct()
                .filter(RecipeFluids::canBePlaced)
                .sorted(Comparator.comparing(BuiltInRegistries.FLUID::getKey))
                .map(fluid -> create(fluid,
                        recipes.stream().filter(recipe -> recipe.value().fluids().contains(fluid)).toList()))
                .toList();
    }

    private static CrystallizationCategory create(Fluid fluid, List<RecipeHolder<CrystallizationRecipe>> recipes) {
        return new CrystallizationCategory(new Info<>(RecipeType.createRecipeHolderType(id(fluid)),
                text("", stack(fluid).getHoverName()), new EmptyBackground(WIDTH, HEIGHT),
                new DoubleItemIcon(AllCreativeCraftingItems.SEED_CRYSTAL::toStack, () -> new ItemStack(fluid.getBucket())),
                () -> recipes, List.of()), fluid);
    }

    @Override
    public void registerCatalysts(IRecipeCatalystRegistration registration) {
        super.registerCatalysts(registration);
        registration.addRecipeCatalyst(NeoForgeTypes.FLUID_STACK, stack(fluid), type);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CrystallizationRecipe> recipe, IFocusGroup focuses) {
        super.setRecipe(builder, recipe, focuses);
        // Neither an input nor an output, but looking it up leads here.
        builder.addSlot(RecipeIngredientRole.CATALYST, SEED_X, SEED_Y)
                .addItemStack(CrystallizationRecipe.seed(recipe, 1));
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, CrystallizationRecipe recipe, IFocusGroup focuses) {
        SlotGrid.addInputs(builder, CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION, recipe.getIngredients(), INPUT_X, SLOTS_Y);
        SlotGrid.addOutputs(builder, recipe.getRollableResults(), OUTPUT_X, SLOTS_Y);
    }

    @Override
    protected void draw(CrystallizationRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
            double mouseY) {
        AllGuiTextures shadow = fluid.getFluidType().getLightLevel() > 0 ? AllGuiTextures.JEI_LIGHT
                : AllGuiTextures.JEI_SHADOW;
        shadow.render(graphics, WIDTH / 2 - shadow.getWidth() / 2, 45);

        var pose = graphics.pose();
        pose.pushPose();
        // Forward, so that its back doesn't end up behind the page.
        pose.translate(WIDTH / 2f, 30, POOL_SCALE);
        pose.mulPose(Axis.XP.rotationDegrees(-12.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        GuiGameElement.of(fluid)
                .scale(POOL_SCALE)
                .atLocal(-.5, .5, -.5)
                .lighting(AnimatedKinetics.DEFAULT_LIGHTING)
                .render(graphics);
        pose.popPose();

        Font font = Minecraft.getInstance().font;
        Component time = text(".time", StringUtil.formatTickDuration(recipe.time(), 20));
        graphics.drawString(font, time, (WIDTH - font.width(time)) / 2, HEIGHT - font.lineHeight - 1, TEXT_COLOR, false);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<CrystallizationRecipe> recipe, IRecipeSlotsView slots,
            double mouseX, double mouseY) {
        boolean overSeed = mouseX >= SEED_X && mouseX < SEED_X + 16 && mouseY >= SEED_Y && mouseY < SEED_Y + 16;
        if (mouseX >= POOL_X && mouseX < POOL_X + POOL_WIDTH && mouseY >= 0 && mouseY < POOL_HEIGHT && !overSeed) {
            tooltip.add(text(".drop", stack(fluid).getHoverName()));
            tooltip.add(text(".grow"));
        }
    }

    private static FluidStack stack(Fluid fluid) {
        return new FluidStack(fluid, FluidType.BUCKET_VOLUME);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.aqueous_crystallization" + key, args);
    }
}
