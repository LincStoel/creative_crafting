package com.lincstoel.creativecrafting.recipe;

import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Applies {@link CombiningRecipe}s to items in the world, and drops what recipes make. */
public final class ItemCombining {
    private ItemCombining() {}

    /**
     * Does the recipe as often as there are ingredients for, with ones that are within {@code reach} of each other. Tries
     * the items around each ingredient in the order of {@code items}. {@code prepare} gets results before they are added
     * to the world.
     */
    public static void combineAll(ServerLevel level, List<ItemEntity> items, CombiningRecipe recipe, double reach,
            Consumer<ItemEntity> prepare) {
        List<ItemEntity> ingredients = items.stream()
                .filter(item -> item.isAlive() && recipe.hasIngredient(item.getItem()))
                .toList();
        // What other mods don't want to be used.
        Set<ItemEntity> declined = new HashSet<>();
        for (ItemEntity middle : ingredients) {
            if (!middle.isAlive() || declined.contains(middle))
                continue;
            AABB box = middle.getBoundingBox().inflate(reach);
            List<ItemEntity> nearby = new ArrayList<>(ingredients);
            nearby.removeIf(item -> !item.isAlive() || declined.contains(item)
                    || !item.getBoundingBox().intersects(box));
            combine(level, nearby, declined, recipe, prepare);
        }
    }

    /** Results appear where the first ingredient was. */
    private static void combine(ServerLevel level, List<ItemEntity> items, Set<ItemEntity> declined,
            CombiningRecipe recipe, Consumer<ItemEntity> prepare) {
        while (true) {
            int[] taken = recipe.take(items.stream().map(ItemEntity::getItem).toList()).orElse(null);
            if (taken == null)
                return;
            int times = Integer.MAX_VALUE;
            List<ItemEntity> used = new ArrayList<>();
            for (int i = 0; i < taken.length; i++) {
                if (taken[i] == 0)
                    continue;
                times = Math.min(times, items.get(i).getItem().getCount() / taken[i]);
                used.add(items.get(i));
            }
            Vec3 pos = used.getFirst().position();
            if (!TransformationEvent.allowsItems(level, recipe.getTypeInfo(), recipe, pos, used(items, taken, times),
                    used.getFirst())) {
                declined.addAll(used);
                items.removeAll(used);
                continue;
            }
            List<ItemStack> drops = roll(recipe.getRollableResults(), times, level.random);
            for (int i = 0; i < taken.length; i++) {
                if (taken[i] == 0)
                    continue;
                ItemStack stack = items.get(i).getItem().copy();
                if (stack.hasCraftingRemainingItem())
                    add(drops, stack.getCraftingRemainingItem(), taken[i] * times);
                stack.shrink(taken[i] * times);
                setStack(items.get(i), stack);
            }
            items.removeIf(ItemEntity::isRemoved);
            for (ItemStack drop : drops)
                drop(level, pos, drop, prepare);
        }
    }

    /**
     * Does a step of a sequenced assembly to as much of the stack as there are other ingredients for, and takes those from
     * {@code others}. Leaves the rest in the stack. Returns what it makes, or null if something is missing or not
     * {@code allowed}, which gets everything that would be used.
     */
    @Nullable
    public static List<ItemStack> advance(ServerLevel level, ItemStack stack, List<ItemEntity> others,
            CombiningRecipe step, Predicate<List<ItemStack>> allowed) {
        // The first ingredient is the item itself. The same stack can have more of the others, if it is only the start.
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(stack.has(AllDataComponents.SEQUENCED_ASSEMBLY) ? ItemStack.EMPTY
                : stack.copyWithCount(stack.getCount() - 1));
        others.forEach(item -> stacks.add(item.getItem()));
        int[] taken = IngredientMatching.take(step.otherIngredients(), stacks).orElse(null);
        if (taken == null)
            return null;
        int times = stack.getCount() / (taken[0] + 1);
        for (int i = 1; i < taken.length; i++) {
            if (taken[i] > 0)
                times = Math.min(times, stacks.get(i).getCount() / taken[i]);
        }

        List<ItemStack> used = used(stacks, taken, times, 1);
        used.addFirst(stack.copyWithCount(times));
        if (!allowed.test(used))
            return null;
        List<ItemStack> made = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            // Create replaces the first result with the next stage of the assembly.
            for (ItemStack rolled : step.rollResults(level.random))
                add(made, rolled, rolled.getCount());
        }
        for (int i = 0; i < taken.length; i++) {
            ItemStack left = stacks.get(i).copy();
            if (taken[i] > 0 && left.hasCraftingRemainingItem())
                add(made, left.getCraftingRemainingItem(), taken[i] * times);
            if (i == 0 || taken[i] == 0)
                continue;
            left.shrink(taken[i] * times);
            setStack(others.get(i - 1), left);
        }
        stack.shrink((taken[0] + 1) * times);
        return made;
    }

    /**
     * Does the recipe as often as possible with a stack that doesn't lie on the ground, such as on a belt, and with
     * {@code others} that do. Otherwise like {@link #advance}.
     */
    @Nullable
    public static List<ItemStack> combineWith(ServerLevel level, ItemStack stack, List<ItemEntity> others,
            CombiningRecipe recipe, Predicate<List<ItemStack>> allowed) {
        List<ItemStack> made = null;
        while (true) {
            List<ItemStack> stacks = new ArrayList<>();
            stacks.add(stack);
            others.forEach(item -> stacks.add(item.getItem()));
            // Prefers the first stack, so this is done once none of it is used.
            int[] taken = recipe.take(stacks).orElse(null);
            if (taken == null || taken[0] == 0)
                return made;
            int times = Integer.MAX_VALUE;
            for (int i = 0; i < taken.length; i++) {
                if (taken[i] > 0)
                    times = Math.min(times, stacks.get(i).getCount() / taken[i]);
            }
            if (!allowed.test(used(stacks, taken, times, 0)))
                return made;
            // Can stay empty, if results have a chance.
            if (made == null)
                made = new ArrayList<>();
            for (ItemStack result : roll(recipe.getRollableResults(), times, level.random))
                add(made, result, result.getCount());
            for (int i = 0; i < taken.length; i++) {
                if (taken[i] == 0)
                    continue;
                ItemStack left = stacks.get(i).copy();
                if (left.hasCraftingRemainingItem())
                    add(made, left.getCraftingRemainingItem(), taken[i] * times);
                left.shrink(taken[i] * times);
                if (i == 0)
                    stack.setCount(left.getCount());
                else
                    setStack(others.get(i - 1), left);
            }
        }
    }

    private static List<ItemStack> used(List<ItemEntity> items, int[] taken, int times) {
        return used(items.stream().map(ItemEntity::getItem).toList(), taken, times, 0);
    }

    /** Copies of what is taken from the stacks, from {@code start} on. */
    private static List<ItemStack> used(List<ItemStack> stacks, int[] taken, int times, int start) {
        List<ItemStack> used = new ArrayList<>();
        for (int i = start; i < taken.length; i++) {
            if (taken[i] > 0)
                used.add(stacks.get(i).copyWithCount(taken[i] * times));
        }
        return used;
    }

    public static void setStack(ItemEntity item, ItemStack stack) {
        item.setItem(stack);
        if (stack.isEmpty())
            item.discard();
    }

    static List<ItemStack> roll(List<ProcessingOutput> outputs, int times, RandomSource random) {
        List<ItemStack> stacks = new ArrayList<>();
        for (ProcessingOutput output : outputs) {
            for (int i = 0; i < times; i++) {
                ItemStack rolled = output.rollOutput(random);
                add(stacks, rolled, rolled.getCount());
            }
        }
        return stacks;
    }

    /** Fills up the stacks that are there before adding more. */
    private static void add(List<ItemStack> stacks, ItemStack stack, int count) {
        if (stack.isEmpty())
            return;
        int left = count;
        for (ItemStack other : stacks) {
            if (!ItemStack.isSameItemSameComponents(other, stack))
                continue;
            int moved = Math.min(left, other.getMaxStackSize() - other.getCount());
            other.grow(moved);
            left -= moved;
        }
        while (left > 0) {
            int size = Math.min(left, stack.getMaxStackSize());
            stacks.add(stack.copyWithCount(size));
            left -= size;
        }
    }

    public static void drop(ServerLevel level, Vec3 pos, ItemStack stack, Consumer<ItemEntity> prepare) {
        // Hops up a bit, in a random direction.
        ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
        item.setDefaultPickUpDelay();
        prepare.accept(item);
        level.addFreshEntity(item);
    }
}
