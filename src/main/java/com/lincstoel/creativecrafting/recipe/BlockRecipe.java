package com.lincstoel.creativecrafting.recipe;

import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** A recipe that does a {@link BlockChange} in the world. */
public interface BlockRecipe extends Recipe<SingleRecipeInput> {
    BlockChange change();

    /**
     * Returns whether it has been done, which other mods can prevent. {@code prepare} gets the items that come out:
     * results, and what was in the block.
     */
    default boolean apply(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemEntity> prepare) {
        if (!TransformationEvent.allowsBlock(level, this, pos, state))
            return false;
        change().apply(level, pos, state, prepare);
        return true;
    }

    default HolderSet<Block> blocks() {
        return change().blocks();
    }

    default Optional<Block> resultBlock() {
        return change().resultBlock();
    }

    default List<ProcessingOutput> results() {
        return change().results();
    }

    @Override
    default boolean matches(SingleRecipeInput input, Level level) {
        return input.item().getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().is(blocks());
    }

    @Override
    default ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    @Override
    default boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    default ItemStack getResultItem(HolderLookup.Provider registries) {
        return resultBlock().map(ItemStack::new).orElseGet(() -> results().getFirst().getStack());
    }

    /** Keeps it out of the recipe book. */
    @Override
    default boolean isSpecial() {
        return true;
    }
}
