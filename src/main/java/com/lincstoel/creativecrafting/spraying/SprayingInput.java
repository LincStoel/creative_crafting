package com.lincstoel.creativecrafting.spraying;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.material.Fluid;

/** An item in the air of a fan that blows through a fluid, given as its still form. */
public record SprayingInput(ItemStack item, Fluid fluid) implements RecipeInput {
    @Override
    public ItemStack getItem(int slot) {
        if (slot != 0)
            throw new IllegalArgumentException("No item for index " + slot);
        return item;
    }

    @Override
    public int size() {
        return 1;
    }
}
