package com.lincstoel.creativecrafting.recipe;

import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.sandblasting.SandblastingType;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Where a fan is processing an item right now, which Create doesn't tell its processing types. Set by
 * {@link com.lincstoel.creativecrafting.mixin.FanProcessingMixin} and
 * {@link com.lincstoel.creativecrafting.mixin.AirCurrentMixin}. {@code item} is null on belts and depots, where
 * {@code transported} is there instead once the item is done.
 */
public record FanPlace(BlockPos pos, @Nullable ItemEntity item, @Nullable TransportedItemStack transported) {
    private static final ThreadLocal<FanPlace> CURRENT = new ThreadLocal<>();

    public static <T> T during(FanPlace place, Supplier<T> action) {
        FanPlace before = CURRENT.get();
        CURRENT.set(place);
        try {
            return action.get();
        } finally {
            CURRENT.set(before);
        }
    }

    /** The same place, for an item on a belt or depot. */
    public static <T> T during(TransportedItemStack transported, Supplier<T> action) {
        FanPlace place = CURRENT.get();
        return place == null ? action.get() : during(new FanPlace(place.pos, null, transported), action);
    }

    /** Null if another mod asks without a fan. */
    @Nullable
    public static BlockPos currentPos() {
        FanPlace place = CURRENT.get();
        return place == null ? null : place.pos;
    }

    /** Whether other mods let the recipe be done to the stack. It starts over if they don't. */
    public static boolean allows(Level level, FanProcessingType fan, IRecipeTypeInfo type, Recipe<?> recipe,
            ItemStack stack) {
        FanPlace place = CURRENT.get();
        if (place == null || !(level instanceof ServerLevel server) || TransformationEvent.allowsItems(server, type,
                recipe, place.item == null ? place.pos.getCenter() : place.item.position(), List.of(stack), place.item))
            return true;
        place.startOver(fan, stack);
        return false;
    }

    /** Create never tries again otherwise, for as long as the same kind of fan blows at it. */
    private void startOver(FanProcessingType fan, ItemStack stack) {
        int usual = AllConfigs.server().kinetics.fanProcessingTime.get();
        if (fan instanceof SandblastingType)
            usual = SandblastingType.time(usual);
        // As in Create's FanProcessing.
        int time = Math.max(TransformationEvent.DECLINED_TICKS, usual * ((stack.getCount() - 1) / 16 + 1) + 1);
        if (item != null)
            item.getPersistentData().getCompound("CreateData").getCompound("Processing").putInt("Time", time);
        else if (transported != null)
            transported.processingTime = time;
    }
}
