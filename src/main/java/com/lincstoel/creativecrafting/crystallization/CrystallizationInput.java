package com.lincstoel.creativecrafting.crystallization;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** Items that are close together in a fluid, given as its still form. */
public record CrystallizationInput(List<ItemStack> items, Fluid fluid) implements RecipeInput {
    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public int size() {
        return items.size();
    }
}
