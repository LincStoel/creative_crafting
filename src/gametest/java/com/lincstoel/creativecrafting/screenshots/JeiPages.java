package com.lincstoel.creativecrafting.screenshots;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.compat.jei.AnvilPressingCategory;
import com.lincstoel.creativecrafting.compat.jei.ExplosionCategory;
import com.lincstoel.creativecrafting.compat.jei.TransformationCategory;
import com.lincstoel.creativecrafting.compat.jei.CrystallizationCategory;
import com.lincstoel.creativecrafting.explosion.ItemExplosionRecipe;
import com.lincstoel.creativecrafting.sandblasting.SandblastingType;
import com.lincstoel.creativecrafting.spraying.SprayingTypes;
import com.lincstoel.creativecrafting.transformation.PassThroughRecipe;
import com.lincstoel.creativecrafting.transformation.VoidTransformationRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

import java.util.Comparator;
import java.util.List;

/** Opens JEI pages for {@link ScreenshotTour}. */
@JeiPlugin
public final class JeiPages implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return CreativeCrafting.rl("screenshots");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        JeiPages.runtime = runtime;
    }

    static void openAnvilPressing() {
        open(AnvilPressingCategory.ID);
    }

    static void openSandblasting() {
        open(SandblastingType.ID);
    }

    static void openSpraying(Fluid fluid) {
        open(SprayingTypes.id(fluid));
    }

    static void openCrystallization(Fluid fluid) {
        open(CrystallizationCategory.id(fluid));
    }

    static void openBeaconTransformation() {
        open(TransformationCategory.BEACON);
    }

    static void openPassThroughTransformation() {
        open(TransformationCategory.PASS_THROUGH);
    }

    static void openVoidTransformation() {
        open(TransformationCategory.VOID);
    }

    /** The one with the most results. */
    static void openLargestVoidTransformation() {
        var manager = runtime.getRecipeManager();
        var type = manager.getRecipeType(TransformationCategory.VOID, RecipeHolder.class).orElseThrow();
        var recipe = manager.createRecipeLookup(type).get()
                .max(Comparator.comparingInt(holder ->
                        ((VoidTransformationRecipe) holder.value()).getRollableResults().size()))
                .orElseThrow();
        runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(type), List.of(recipe), List.of());
    }

    /** The first one for this block. */
    static void openPassThroughTransformation(Block block) {
        var manager = runtime.getRecipeManager();
        var type = manager.getRecipeType(TransformationCategory.PASS_THROUGH, RecipeHolder.class).orElseThrow();
        var recipe = manager.createRecipeLookup(type).get()
                .filter(holder -> ((PassThroughRecipe) holder.value()).blocks()
                        .contains(block.builtInRegistryHolder()))
                .findFirst().orElseThrow();
        runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(type), List.of(recipe), List.of());
    }

    static void openItemExplosion() {
        open(ExplosionCategory.ITEMS);
    }

    /** The first one that needs one of several sources. */
    static void openItemExplosionWithSources() {
        var manager = runtime.getRecipeManager();
        var type = manager.getRecipeType(ExplosionCategory.ITEMS, RecipeHolder.class).orElseThrow();
        var recipe = manager.createRecipeLookup(type).get()
                .filter(holder -> ((ItemExplosionRecipe) holder.value()).source().types().size() > 1)
                .findFirst().orElseThrow();
        runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(type), List.of(recipe), List.of());
    }

    static void openBlockExplosion() {
        open(ExplosionCategory.BLOCKS);
    }

    static void openRecipe(ResourceLocation category, String recipePath) {
        openRecipe(category, CreativeCrafting.rl(recipePath));
    }

    private static void openRecipe(ResourceLocation category, ResourceLocation id) {
        var manager = runtime.getRecipeManager();
        var type = manager.getRecipeType(category, RecipeHolder.class).orElseThrow();
        var recipe = manager.createRecipeLookup(type).get().filter(holder -> holder.id().equals(id)).findFirst()
                .orElseThrow();
        runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(type), List.of(recipe), List.of());
    }

    static void open(ResourceLocation id) {
        runtime.getRecipesGui().showTypes(List.of(runtime.getRecipeManager().getRecipeType(id).orElseThrow()));
    }
}
