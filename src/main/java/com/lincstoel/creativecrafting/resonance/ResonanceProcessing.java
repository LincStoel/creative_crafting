package com.lincstoel.creativecrafting.resonance;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.ItemCombining;
import com.lincstoel.creativecrafting.recipe.ItemsInput;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;

/**
 * Does {@link ItemResonanceRecipe}s to items on depots and on belts, and ones that are steps of sequenced assemblies
 * also to items on the ground. Each sound does one step. Further ingredients have to lie on the ground next to the item.
 */
final class ResonanceProcessing {
    private final ServerLevel level;
    private final BlockState source;
    private final OptionalInt note;
    private final BlockPos pos;
    /** On the ground, where the sound reaches them. */
    private final List<ItemEntity> items;
    /** The ones for this sound that aren't steps, in the order to try them. */
    private final List<ItemResonanceRecipe> recipes;

    private ResonanceProcessing(ServerLevel level, BlockPos pos, BlockState source, OptionalInt note,
            List<ItemEntity> items, List<ItemResonanceRecipe> recipes) {
        this.level = level;
        this.source = source;
        this.note = note;
        this.pos = pos;
        this.items = items;
        this.recipes = recipes;
    }

    static void play(ServerLevel level, BlockPos pos, BlockState source, OptionalInt note, List<ItemEntity> items,
            List<ItemResonanceRecipe> recipes) {
        // Most sounds are just that, so this saves looking for belts and depots.
        if (recipes.isEmpty() && !isStep(level, source, note))
            return;
        var assembly = new ResonanceProcessing(level, pos, source, note, items, recipes);
        // Ones that are underway go first, so that what they need isn't used to start others.
        Predicate<ItemEntity> underway = item -> isUnderway(item.getItem());
        items.stream().filter(underway).forEach(assembly::advance);
        for (var handler : beltsAndDepots(level, pos.getCenter(), CreativeCraftingConfig.ITEM_RESONANCE_RANGE.get()))
            handler.handleProcessingOnAllItems(item -> assembly.advance(handler, item));
        items.stream().filter(underway.negate()).forEach(assembly::advance);
    }

    private static boolean isStep(ServerLevel level, BlockState source, OptionalInt note) {
        return level.getRecipeManager().getAllRecipesFor(
                        AllRecipeTypes.SEQUENCED_ASSEMBLY.<RecipeWrapper, SequencedAssemblyRecipe>getType()).stream()
                .flatMap(assembly -> assembly.value().getSequence().stream())
                .anyMatch(step -> step.getRecipe() instanceof ItemResonanceRecipe recipe
                        && recipe.tone().matches(source, note));
    }

    private static boolean isUnderway(ItemStack stack) {
        return stack.has(AllDataComponents.SEQUENCED_ASSEMBLY);
    }

    private static List<TransportedItemStackHandlerBehaviour> beltsAndDepots(ServerLevel level, Vec3 center,
            double range) {
        List<TransportedItemStackHandlerBehaviour> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(center.x - range);
                x <= SectionPos.blockToSectionCoord(center.x + range); x++) {
            for (int z = SectionPos.blockToSectionCoord(center.z - range);
                    z <= SectionPos.blockToSectionCoord(center.z + range); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null)
                    continue;
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    if (block.getBlockPos().getCenter().distanceToSqr(center) > range * range)
                        continue;
                    var handler = BlockEntityBehaviour.get(block, TransportedItemStackHandlerBehaviour.TYPE);
                    if (handler != null)
                        found.add(handler);
                }
            }
        }
        return found;
    }

    private void advance(ItemEntity item) {
        // Others can have used it up.
        if (!item.isAlive())
            return;
        Result result = advance(item.getItem(), item.getBoundingBox(), item);
        if (result == null)
            return;
        Vec3 pos = item.position();
        ItemCombining.setStack(item, result.left());
        for (ItemStack stack : result.made())
            ItemCombining.drop(level, pos, stack, made -> {
                // Stays where the next step can reach it.
                made.setDeltaMovement(Vec3.ZERO);
                Resonance.chime(level, made);
            });
    }

    private TransportedResult advance(TransportedItemStackHandlerBehaviour handler, TransportedItemStack item) {
        if (!CreativeCraftingConfig.ITEM_RESONANCE.allows(item.stack.getItemHolder()))
            return TransportedResult.doNothing();
        Vec3 pos = handler.getWorldPositionOf(item);
        AABB box = AABB.ofSize(pos, .25, .25, .25);
        Result result = advance(item.stack, box, null);
        if (result == null)
            result = combine(item.stack, box);
        if (result == null)
            return TransportedResult.doNothing();
        Resonance.chime(level, pos.add(0, .25, 0), .15);
        List<TransportedItemStack> made = result.made().stream().map(stack -> withStack(item, stack)).toList();
        return result.left().isEmpty() ? TransportedResult.convertTo(made)
                : TransportedResult.convertToAndLeaveHeld(made, withStack(item, result.left()));
    }

    private static TransportedItemStack withStack(TransportedItemStack item, ItemStack stack) {
        TransportedItemStack result = item.getSimilar();
        result.stack = stack;
        // Fans that have already seen it can have the next step.
        result.processedBy = null;
        return result;
    }

    /** What has been made, and what is left of the stack if there wasn't enough of the other ingredients. */
    private record Result(List<ItemStack> made, ItemStack left) {}

    /** Null if there is no step to do. {@code self} is the item itself, if it is on the ground. */
    @Nullable
    private Result advance(ItemStack stack, AABB box, @Nullable ItemEntity self) {
        List<RecipeHolder<ItemResonanceRecipe>> steps = new ArrayList<>(SequencedAssemblyRecipe.getRecipes(level, stack,
                AllCreativeCraftingRecipes.ITEM_RESONANCE.<ItemsInput, ItemResonanceRecipe>getType(),
                ItemResonanceRecipe.class, step -> step.value().tone().matches(source, note)
                && Conditions.areMet(step.value(), level, pos)));
        if (steps.isEmpty())
            return null;
        steps.sort(ItemResonanceRecipe.ORDER);
        List<ItemEntity> others = near(box, self);
        for (var step : steps) {
            ItemStack left = stack.copy();
            List<ItemStack> made = ItemCombining.advance(level, left, others, step.value(),
                    used -> isAllowed(step.value(), box, used, self));
            if (made != null)
                return new Result(made, left);
        }
        return null;
    }

    /** The same with a recipe on its own, for a stack that isn't on the ground. */
    @Nullable
    private Result combine(ItemStack stack, AABB box) {
        // Mostly, there are none, or not for this.
        List<ItemEntity> others = recipes.isEmpty() ? List.of() : near(box, null);
        for (ItemResonanceRecipe recipe : recipes) {
            ItemStack left = stack.copy();
            List<ItemStack> made = ItemCombining.combineWith(level, left, others, recipe,
                    used -> isAllowed(recipe, box, used, null));
            if (made != null)
                return new Result(made, left);
        }
        return null;
    }

    private boolean isAllowed(ItemResonanceRecipe recipe, AABB box, List<ItemStack> used, @Nullable ItemEntity item) {
        return TransformationEvent.allowsItems(level, AllCreativeCraftingRecipes.ITEM_RESONANCE, recipe,
                box.getCenter(), used, item);
    }

    /** What can be used with the item in the box, apart from {@code self}. */
    private List<ItemEntity> near(AABB box, @Nullable ItemEntity self) {
        AABB reach = box.inflate(CreativeCraftingConfig.ITEM_RESONANCE_REACH.get());
        return items.stream()
                .filter(item -> item != self && item.isAlive() && !isUnderway(item.getItem())
                        && item.getBoundingBox().intersects(reach))
                .toList();
    }
}
