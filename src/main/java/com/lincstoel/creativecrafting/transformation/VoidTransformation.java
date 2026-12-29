package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Applies {@link VoidTransformationRecipe}s to items below the world, which has 64 blocks of void before things are
 * destroyed. The results shoot straight up to whoever threw the item, or else to where it came from, and
 * {@link ItemTransformation} floats them up from there.
 */
final class VoidTransformation {
    /** On items with a recipe: the height that they came from, and the dimension that is in. */
    private static final String ORIGIN = CreativeCrafting.MOD_ID + ":void_origin";
    /** On results while they shoot up: the height to get to, and whether to make a sound there. */
    private static final String RETURN = CreativeCrafting.MOD_ID + ":void_return";

    private static final double MAX_SPEED = 2;
    private static final double MIN_SPEED = .25;
    /** The part of what is left of the way to go each tick, to slow down at the end. */
    private static final double APPROACH = .2;
    /** From the middle to each result if there are several, so that they don't hide each other. */
    private static final double SPREAD = .3;

    private VoidTransformation() {}

    /** Returns whether the item has been transformed, and has to go. */
    static boolean tick(ItemEntity item, ServerLevel level) {
        List<VoidTransformationRecipe> recipes = TransformationRecipe
                .findAll(AllCreativeCraftingRecipes.VOID_TRANSFORMATION, item.getItem(), level).stream()
                .map(VoidTransformationRecipe.class::cast)
                .filter(recipe -> recipe.worksIn(level)).filter(recipe -> Conditions.areMet(recipe, level, item.blockPosition()))
                .toList();
        if (recipes.isEmpty())
            return false;
        double origin = origin(item, level);
        if (!recipes.getFirst().worksAt(level, item.blockPosition())
                || !TransformationEvent.allowsItems(level, AllCreativeCraftingRecipes.VOID_TRANSFORMATION,
                recipes.getFirst(), item.position(), List.of(item.getItem()), item))
            return false;

        double height = Math.max(level.getMinBuildHeight(),
                item.getOwner() instanceof Player player && player.level() == level
                        && player.getY() >= level.getMinBuildHeight() ? player.getY() : origin);
        List<ItemStack> results = RecipeApplier.applyRecipeOn(level, item.getItem(), recipes.getFirst(), true);
        for (int i = 0; i < results.size(); i++) {
            double angle = Mth.TWO_PI * i / results.size();
            double radius = results.size() > 1 ? SPREAD : 0;
            Vec3 pos = item.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            release(level, results.get(i), pos, height, i == 0);
        }
        return true;
    }

    /** Remembers it the first time. */
    private static double origin(ItemEntity item, ServerLevel level) {
        String dimension = level.dimension().location().toString();
        CompoundTag origin = item.getPersistentData().getCompound(ORIGIN);
        if (!origin.getString("dimension").equals(dimension)) {
            origin = new CompoundTag();
            origin.putString("dimension", dimension);
            origin.putDouble("y", item.yOld);
            item.getPersistentData().put(ORIGIN, origin);
        }
        return origin.getDouble("y");
    }

    private static void release(ServerLevel level, ItemStack stack, Vec3 pos, double height, boolean sound) {
        ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack, 0, MAX_SPEED, 0);
        item.setDefaultPickUpDelay();
        item.setNoGravity(true);
        // There can be lava on the way.
        item.setInvulnerable(true);
        item.setPortalCooldown();
        CompoundTag data = new CompoundTag();
        data.putDouble("y", height);
        data.putBoolean("sound", sound);
        item.getPersistentData().put(RETURN, data);
        level.addFreshEntity(item);
    }

    static boolean isReturning(ItemEntity item) {
        return item.getPersistentData().contains(RETURN, Tag.TAG_COMPOUND);
    }

    /** Returns whether the item is a result that is still shooting up. */
    static boolean tickReturn(ItemEntity item, ServerLevel level) {
        if (!isReturning(item))
            return false;
        // Portals on the way would take it to another dimension.
        item.setPortalCooldown();
        CompoundTag data = item.getPersistentData().getCompound(RETURN);
        double left = data.getDouble("y") - item.yOld;
        double speed = Mth.clamp(left * APPROACH, MIN_SPEED, MAX_SPEED);
        // Straight through any blocks, as the item can have drifted below some while it fell.
        item.setPos(item.xOld, item.yOld + speed, item.zOld);
        item.setDeltaMovement(0, speed, 0);
        // Clients would stop it at those blocks, so they have to hear about every tick.
        item.hasImpulse = true;
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, item.getX(), item.getY() + .25, item.getZ(), 2, .1, .3, .1, 0);
        if (speed < left || !level.noCollision(item))
            return true;

        item.getPersistentData().remove(RETURN);
        item.setInvulnerable(false);
        item.clearFire();
        ItemTransformation.floatUp(item);
        level.sendParticles(ParticleTypes.FLASH, item.getX(), item.getY(), item.getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, item.getX(), item.getY(), item.getZ(), 20, .1, .1, .1, .15);
        if (data.getBoolean("sound"))
            level.playSound(null, item.getX(), item.getY(), item.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE,
                    SoundSource.BLOCKS, .5f, 1.5f);
        return true;
    }
}
