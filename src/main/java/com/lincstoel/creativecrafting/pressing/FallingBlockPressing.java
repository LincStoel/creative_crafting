package com.lincstoel.creativecrafting.pressing;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lets anvils and other blocks that have fallen far enough apply {@link AnvilPressingRecipe}s to everything they land on: whole stacks
 * of items lying there, or on the depot or belt there. Falling blocks report landing through
 * {@link com.lincstoel.creativecrafting.mixin.FallingBlockEntityMixin}.
 */
public final class FallingBlockPressing {
    private FallingBlockPressing() {}

    /** Called when a falling block hits the ground, before it turns back into a block or item. */
    public static void onLand(FallingBlockEntity falling) {
        if (!(falling.level() instanceof ServerLevel level))
            return;
        // The fall distance doesn't include the last tick's movement yet.
        double fallen = falling.fallDistance + (falling.yo - falling.getY());

        BlockState block = falling.getBlockState();
        List<ItemStack> pressed = new ArrayList<>();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, falling.getBoundingBox()))
            press(item, block, fallen, level, pressed);
        var handler = BlockEntityBehaviour.get(level, falling.getOnPos(), TransportedItemStackHandlerBehaviour.TYPE);
        if (handler != null)
            handler.handleProcessingOnAllItems(item -> press(item, falling.getOnPos(), block, fallen, level, pressed));

        if (!pressed.isEmpty())
            playEffects(falling, level, pressed);
    }

    private static void press(ItemEntity item, BlockState block, double fallen, ServerLevel level, List<ItemStack> pressed) {
        ItemStack stack = item.getItem();
        AnvilPressingRecipe.find(stack, block, fallen, level, item.blockPosition()).ifPresent(recipe -> {
            if (!TransformationEvent.allowsItems(level, AllCreativeCraftingRecipes.ANVIL_PRESSING, recipe.value(),
                    item.position(), List.of(stack), item))
                return;
            pressed.add(stack.copy());
            RecipeApplier.applyRecipeOn(item, recipe.value(), true);
        });
    }

    private static TransportedResult press(TransportedItemStack item, BlockPos pos, BlockState block, double fallen, ServerLevel level,
            List<ItemStack> pressed) {
        Optional<RecipeHolder<AnvilPressingRecipe>> recipe = AnvilPressingRecipe.find(item.stack, block, fallen, level,
                pos);
        if (recipe.isEmpty() || !TransformationEvent.allowsItems(level, AllCreativeCraftingRecipes.ANVIL_PRESSING,
                recipe.get().value(), pos.getCenter(), List.of(item.stack), null))
            return TransportedResult.doNothing();
        pressed.add(item.stack.copy());
        return TransportedResult.convertTo(PressingRecipes.applyTo(item, item.stack, recipe.get().value(), level));
    }

    private static void playEffects(FallingBlockEntity falling, ServerLevel level, List<ItemStack> pressed) {
        AllSoundEvents.MECHANICAL_PRESS_ACTIVATION.playOnServer(level, falling.blockPosition());
        for (ItemStack stack : pressed) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack), falling.getX(), falling.getY() + .1,
                    falling.getZ(), 8, .35, 0, .35, .05);
        }
    }
}
