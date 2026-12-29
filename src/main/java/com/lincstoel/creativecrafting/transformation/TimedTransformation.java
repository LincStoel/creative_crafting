package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/** Counts how long items have been where a {@link TimedTransformationRecipe} needs them. */
public final class TimedTransformation {
    private static final int INTERVAL = 10;
    /** What items that would despawn get on top. They get it again if they are still there by then. */
    private static final int EXTRA_LIFE = 200;

    private static final List<Kind> KINDS = List.of(
            new Kind(AllCreativeCraftingRecipes.LUNAR_TRANSFORMATION, new Saved("moonlit"),
                    LunarTransformationRecipe::isMoonOut),
            new Kind(AllCreativeCraftingRecipes.SOLAR_TRANSFORMATION, new Exposed(),
                    SolarTransformationRecipe::isSunOut),
            new Kind(AllCreativeCraftingRecipes.DRIPSTONE_TRANSFORMATION, new Saved("dripped_on"), level -> true));

    /** {@code possible} saves looking for recipes. */
    private record Kind(IRecipeTypeInfo type, Progress progress, Predicate<Level> possible) {
        /** One that works right now. */
        @Nullable
        TimedTransformationRecipe findRecipe(ItemEntity item) {
            Level level = item.level();
            return !possible.test(level) ? null : TransformationRecipe.findAll(type, item.getItem(), level).stream()
                    .filter(recipe -> recipe.isMetAt(level, item.blockPosition()))
                    .map(TimedTransformationRecipe.class::cast)
                    .findFirst().orElse(null);
        }
    }

    private interface Progress {
        int get(ItemEntity item);

        void set(ItemEntity item, int ticks, int time);
    }

    /** On the entity, so lost when it is picked up. With which item it was, as fans can turn them into others. */
    private record Saved(String name) implements Progress {
        private String key() {
            return CreativeCrafting.MOD_ID + ":" + name;
        }

        private static String idOf(ItemEntity item) {
            return BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString();
        }

        @Override
        public int get(ItemEntity item) {
            CompoundTag data = item.getPersistentData().getCompound(key());
            return data.getString("item").equals(idOf(item)) ? data.getInt("ticks") : 0;
        }

        @Override
        public void set(ItemEntity item, int ticks, int time) {
            CompoundTag data = new CompoundTag();
            data.putString("item", idOf(item));
            data.putInt("ticks", ticks);
            item.getPersistentData().put(key(), data);
        }
    }

    /** On the stack, where players can see it. */
    private record Exposed() implements Progress {
        @Override
        public int get(ItemEntity item) {
            Exposure exposure = Exposure.of(item.getItem());
            return exposure == null ? 0 : exposure.ticks();
        }

        @Override
        public void set(ItemEntity item, int ticks, int time) {
            // Clients only hear about it if it is another stack.
            ItemStack stack = item.getItem().copy();
            if (ticks == 0)
                stack.remove(AllCreativeCraftingItems.EXPOSURE);
            else
                stack.set(AllCreativeCraftingItems.EXPOSURE, new Exposure(ticks, time));
            item.setItem(stack);
        }
    }

    private TimedTransformation() {}

    /** Returns whether the item has been transformed, and has to go. */
    static boolean tick(ItemEntity item, ServerLevel level) {
        if (item.tickCount % INTERVAL != 0)
            return false;
        for (Kind kind : KINDS) {
            TimedTransformationRecipe recipe = kind.findRecipe(item);
            if (recipe == null)
                continue;
            int ticks = kind.progress.get(item) + INTERVAL;
            if (ticks >= recipe.time()) {
                if (ItemTransformation.transformInPlace(level, item, recipe))
                    return true;
                // It takes as long until other mods are asked again.
                ticks = 0;
            }
            kind.progress.set(item, ticks, recipe.time());
            if (level.random.nextInt(2) == 0)
                sparkle(level, item, recipe);
        }
        return false;
    }

    private static void sparkle(ServerLevel level, ItemEntity item, TimedTransformationRecipe recipe) {
        ParticleOptions particle = recipe instanceof SolarTransformationRecipe ? ParticleTypes.WAX_ON
                : recipe instanceof DripstoneTransformationRecipe
                ? DripstoneTransformationRecipe.drippingOn(level, item.blockPosition()) == Fluids.LAVA
                ? ParticleTypes.SMOKE : ParticleTypes.SPLASH : ParticleTypes.END_ROD;
        level.sendParticles(particle, item.getX(), item.getY() + .4, item.getZ(), 1, .15, .1, .15, 0);
    }

    /** Otherwise, new ones could be done early, or old ones start again. The sun's is on the stack, so that is checked. */
    public static boolean canMerge(ItemEntity item, ItemEntity other) {
        return KINDS.stream().allMatch(kind -> kind.progress.get(item) == kind.progress.get(other));
    }

    /** Keeps items while something is happening to them, as it can take longer than they last. */
    public static void onExpire(ItemExpireEvent event) {
        ItemEntity item = event.getEntity();
        if (KINDS.stream().anyMatch(kind -> kind.progress.get(item) > 0 && kind.findRecipe(item) != null))
            event.setExtraLife(Math.max(event.getExtraLife(), EXTRA_LIFE));
    }
}
