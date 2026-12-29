package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Uses the recipes in src/gametest/resources: smooth stone becomes a furnace if it is first pressed and then gets coal,
 * twice, or a clock if it first gets a gold ingot and is then pressed.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IncompleteItemTests {
    private static final String EMPTY = "empty";

    private IncompleteItemTests() {}

    @GameTest(template = EMPTY)
    public static void firstStepDecidesResult(GameTestHelper helper) {
        ItemStack furnace = press(helper, new ItemStack(Items.SMOOTH_STONE));
        expectIncomplete(helper, furnace, "furnace");
        ItemStack clock = deploy(helper, new ItemStack(Items.SMOOTH_STONE));
        expectIncomplete(helper, clock, "clock");

        // The same item, but at different steps of different recipes.
        clock = press(helper, clock);
        helper.assertTrue(clock.is(Items.CLOCK), "got " + clock);
        furnace = deploy(helper, press(helper, deploy(helper, furnace)));
        helper.assertTrue(furnace.is(Items.FURNACE), "got " + furnace);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void isNamedAfterResult(GameTestHelper helper) {
        ItemStack furnace = press(helper, new ItemStack(Items.SMOOTH_STONE));
        helper.assertTrue(furnace.getHoverName().getContents() instanceof TranslatableContents name
                && name.getKey().endsWith(".of") && name.getArgs()[0].equals(Items.FURNACE.getDescription()),
                "named " + furnace.getHoverName());
        // Without a recipe, or with one that is gone.
        ItemStack plain = AllCreativeCraftingItems.INCOMPLETE_ITEM.toStack();
        helper.assertTrue(plain.getHoverName().equals(plain.getItem().getDescription()), "named " + plain.getHoverName());
        plain.set(AllDataComponents.SEQUENCED_ASSEMBLY,
                new SequencedAssemblyRecipe.SequencedAssembly(CreativeCrafting.rl("missing"), 1, .5f));
        helper.assertTrue(plain.getHoverName().equals(plain.getItem().getDescription()), "named " + plain.getHoverName());
        helper.succeed();
    }

    private static void expectIncomplete(GameTestHelper helper, ItemStack stack, String recipe) {
        var assembly = stack.get(AllDataComponents.SEQUENCED_ASSEMBLY);
        helper.assertTrue(stack.is(AllCreativeCraftingItems.INCOMPLETE_ITEM) && assembly != null
                && assembly.id().getPath().endsWith("/" + recipe), "got " + stack + " in " + assembly);
    }

    private static ItemStack press(GameTestHelper helper, ItemStack stack) {
        return step(helper, stack, AllRecipeTypes.PRESSING.getType(), PressingRecipe.class);
    }

    private static ItemStack deploy(GameTestHelper helper, ItemStack stack) {
        return step(helper, stack, AllRecipeTypes.DEPLOYING.getType(), DeployerApplicationRecipe.class);
    }

    private static <R extends ProcessingRecipe<?, ?>> ItemStack step(GameTestHelper helper, ItemStack stack,
            RecipeType<R> type, Class<R> recipeClass) {
        var recipe = SequencedAssemblyRecipe.getRecipe(helper.getLevel(), stack, type, recipeClass);
        helper.assertTrue(recipe.isPresent(), "no step for " + stack);
        return RecipeApplier.applyRecipeOn(helper.getLevel(), stack, recipe.orElseThrow().value(), true).getFirst();
    }
}
