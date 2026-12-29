package com.lincstoel.creativecrafting.crystallization;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.fluid.RecipeFluids;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Combines items that lie together in a fluid into seed crystals, and grows those into the results. */
public final class Crystallization {
    private static final int CHECK_INTERVAL = 10;
    private static final int DESPAWN_TICKS = 6000;

    /** Recipes that use the most items come first, so that they aren't cut short by others that use some of the same. */
    private static final Comparator<RecipeHolder<CrystallizationRecipe>> ORDER = Comparator
            .<RecipeHolder<CrystallizationRecipe>>comparingInt(recipe -> -recipe.value().getIngredients().size())
            .thenComparing(Conditions.order())
            .thenComparing(RecipeHolder::id);

    private Crystallization() {}

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof ItemEntity item && !item.level().isClientSide && item.isAlive()
                && isSettled(item) && item.tickCount % CHECK_INTERVAL == 0 && !TransformationEvent.isDeclined(item))
            combine(item);
    }

    /** Called every tick for seed crystals in the world. */
    static void grow(ItemEntity entity) {
        ItemStack seed = entity.getItem();
        SeedGrowth growth = seed.get(AllCreativeCraftingItems.SEED_GROWTH);
        if (growth == null || !CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION.isEnabled())
            return;
        Level level = entity.level();
        CrystallizationRecipe recipe = CrystallizationRecipe.byId(growth.recipe(), level).orElse(null);
        if (recipe == null || !recipe.fluids().contains(fluidAt(entity))
                || !Conditions.areMet(recipe, level, entity.blockPosition()))
            return;

        SeedGrowth grown = growth.grow(recipe.time());
        if (!grown.isDone()) {
            // Not sent to clients each time, as nothing in the world shows it. Whoever picks it up gets it.
            seed.set(AllCreativeCraftingItems.SEED_GROWTH, grown);
            // Recipes can take longer than items last, so it only starts to despawn once it stops growing.
            entity.lifespan = entity.getAge() + DESPAWN_TICKS;
            return;
        }
        RecipeApplier.applyRecipeOn(level, seed, recipe, false).forEach(result -> drop(entity, result));
        playSound(entity, SoundEvents.AMETHYST_CLUSTER_BREAK);
        entity.discard();
    }

    /** Whether it grows where it is. */
    static boolean isGrowing(ItemEntity entity) {
        SeedGrowth growth = entity.getItem().get(AllCreativeCraftingItems.SEED_GROWTH);
        return growth != null && CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION.isEnabled()
                && CrystallizationRecipe.byId(growth.recipe(), entity.level())
                .filter(recipe -> recipe.fluids().contains(fluidAt(entity))
                        && Conditions.areMet(recipe, entity.level(), entity.blockPosition()))
                .isPresent();
    }

    private static void combine(ItemEntity item) {
        Fluid fluid = fluidAt(item);
        if (fluid == Fluids.EMPTY || !isAllowed(item))
            return;
        // Most items aren't in any recipe, and don't have to look for others.
        List<RecipeHolder<CrystallizationRecipe>> recipes = CrystallizationRecipe.all(item.level()).stream()
                .filter(recipe -> recipe.value().hasIngredient(item.getItem())
                        && recipe.value().fluids().contains(fluid)
                        && Conditions.areMet(recipe.value(), item.level(), item.blockPosition()))
                .sorted(ORDER)
                .toList();
        if (recipes.isEmpty())
            return;
        // The ones that have been around the longest come first, so that they get used first.
        List<ItemEntity> nearby = item.level().getEntitiesOfClass(ItemEntity.class,
                        item.getBoundingBox().inflate(CreativeCraftingConfig.CRYSTALLIZATION_REACH.get()),
                        other -> other.isAlive() && isAllowed(other) && fluidAt(other) == fluid)
                .stream()
                .sorted(Comparator.comparingInt(other -> -other.tickCount))
                .toList();
        List<ItemEntity> settled = nearby.stream().filter(Crystallization::isSettled).toList();
        for (RecipeHolder<CrystallizationRecipe> recipe : recipes) {
            Outcome outcome = combine(item, settled, recipe);
            // Listeners can have removed it.
            if (outcome == Outcome.DONE || !item.isAlive())
                return;
            if (outcome == Outcome.CANCELLED)
                continue;
            // Don't use the items for a smaller recipe while the last ones for this one are still arriving.
            if (recipe.value().take(nearby.stream().map(ItemEntity::getItem).toList()).isPresent())
                return;
        }
    }

    private enum Outcome { DONE, MISSING_ITEMS, CANCELLED }

    /** Makes as many seeds as there are ingredients for, up to a stack. */
    private static Outcome combine(ItemEntity item, List<ItemEntity> settled,
            RecipeHolder<CrystallizationRecipe> recipe) {
        List<ItemEntity> nearby = settled.stream().filter(ItemEntity::isAlive).toList();
        List<ItemStack> stacks = nearby.stream().map(entity -> entity.getItem().copy()).toList();
        List<ItemStack> remainders = new ArrayList<>();
        int maxSeeds = AllCreativeCraftingItems.SEED_CRYSTAL.toStack().getMaxStackSize();
        int seeds = 0;
        while (seeds < maxSeeds) {
            int[] taken = recipe.value().take(stacks).orElse(null);
            if (taken == null)
                break;
            for (int i = 0; i < taken.length; i++) {
                ItemStack stack = stacks.get(i);
                if (taken[i] > 0 && stack.hasCraftingRemainingItem())
                    remainders.add(stack.getCraftingRemainingItem().copyWithCount(taken[i]));
                stack.shrink(taken[i]);
            }
            seeds++;
        }
        if (seeds == 0)
            return Outcome.MISSING_ITEMS;
        List<ItemStack> used = new ArrayList<>();
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack before = nearby.get(i).getItem();
            if (stacks.get(i).getCount() < before.getCount())
                used.add(before.copyWithCount(before.getCount() - stacks.get(i).getCount()));
        }
        if (!TransformationEvent.allowsItems((ServerLevel) item.level(),
                AllCreativeCraftingRecipes.AQUEOUS_CRYSTALLIZATION, recipe.value(), item.position(), used, item))
            return Outcome.CANCELLED;

        for (int i = 0; i < stacks.size(); i++) {
            ItemEntity entity = nearby.get(i);
            if (stacks.get(i).isEmpty())
                entity.discard();
            else if (stacks.get(i).getCount() != entity.getItem().getCount())
                entity.setItem(stacks.get(i));
        }
        drop(item, CrystallizationRecipe.seed(recipe, seeds));
        remainders.forEach(remainder -> drop(item, remainder));
        playSound(item, SoundEvents.AMETHYST_BLOCK_CHIME);
        return Outcome.DONE;
    }

    private static boolean isAllowed(ItemEntity item) {
        return CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION.allows(item.getItem().getItemHolder());
    }

    /** Items only combine once they have been around for a while, so that they can all get there. */
    private static boolean isSettled(ItemEntity item) {
        return item.tickCount >= CreativeCraftingConfig.COMBINE_TIME.get();
    }

    /** The still form of the fluid in the block it is in. Counts items that bob at the surface, just above the fluid. */
    private static Fluid fluidAt(ItemEntity item) {
        return RecipeFluids.still(item.level().getFluidState(item.blockPosition()).getType());
    }

    private static void drop(ItemEntity at, ItemStack stack) {
        ItemEntity dropped = new ItemEntity(at.level(), at.getX(), at.getY(), at.getZ(), stack, 0, 0, 0);
        dropped.setDefaultPickUpDelay();
        at.level().addFreshEntity(dropped);
    }

    private static void playSound(ItemEntity at, SoundEvent sound) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.BLOCKS, 1, 1);
    }
}
