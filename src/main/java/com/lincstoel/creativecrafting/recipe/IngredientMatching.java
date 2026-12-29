package com.lincstoel.creativecrafting.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Finds the ingredients of a recipe among items that lie around in the world. */
public final class IngredientMatching {
    private static final int UNASSIGNED = -1;

    private IngredientMatching() {}

    /**
     * How many items to take from each of the stacks to have every ingredient once, or empty if they don't have it all.
     * Finds a way whenever there is one, even if some items fit several ingredients.
     */
    public static Optional<int[]> take(List<Ingredient> ingredients, List<ItemStack> stacks) {
        int[] taken = new int[stacks.size()];
        int[] sources = new int[ingredients.size()];
        Arrays.fill(sources, UNASSIGNED);
        for (int ingredient = 0; ingredient < sources.length; ingredient++) {
            if (!assign(ingredient, ingredients, stacks, taken, sources, new boolean[taken.length]))
                return Optional.empty();
        }
        return Optional.of(taken);
    }

    /** Takes the ingredient from a stack that has some left, or from one whose other ingredients can move elsewhere. */
    private static boolean assign(int ingredient, List<Ingredient> ingredients, List<ItemStack> stacks, int[] taken,
            int[] sources, boolean[] tried) {
        for (int i = 0; i < taken.length; i++) {
            if (tried[i] || !ingredients.get(ingredient).test(stacks.get(i)))
                continue;
            tried[i] = true;
            if (taken[i] < stacks.get(i).getCount()) {
                taken[i]++;
                sources[ingredient] = i;
                return true;
            }
            for (int other = 0; other < sources.length; other++) {
                if (sources[other] == i && assign(other, ingredients, stacks, taken, sources, tried)) {
                    sources[ingredient] = i;
                    return true;
                }
            }
        }
        return false;
    }
}
