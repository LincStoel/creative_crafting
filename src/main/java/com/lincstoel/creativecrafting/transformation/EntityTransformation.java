package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Applies the recipes for mobs in beams of beacons, in blocks that aren't solid, and under the moon. */
public final class EntityTransformation {
    /** On mobs that a beam or block has made, until they have left it, so that they aren't transformed on the spot. */
    private static final String RESULT = CreativeCrafting.MOD_ID + ":result";
    /** On mobs that have been out under the moon: for how many ticks. */
    private static final String MOONLIT = CreativeCrafting.MOD_ID + ":moonlit";
    /** How often mobs that stand still are checked, and how often the moon is. */
    private static final int INTERVAL = 10;

    private EntityTransformation() {}

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level) || !mob.isAlive()
                || TransformationEvent.isDeclined(mob))
            return;
        boolean onInterval = mob.tickCount % INTERVAL == 0;
        if (onInterval && tickMoon(mob, level))
            return;
        // Portals teleport mobs in their next tick, also ones that something else has put there.
        if (onInterval || mob.tickCount <= 1 || mob.portalProcess != null || mob.xOld != mob.getX() || mob.yOld != mob.getY()
                || mob.zOld != mob.getZ())
            pass(mob, level);
    }

    /** Beams and blocks. */
    private static void pass(Mob mob, ServerLevel level) {
        List<EntityBeaconRecipe> beacon = EntityBeaconRecipe.findAll(mob, level);
        List<EntityPassThroughRecipe> passThrough = EntityPassThroughRecipe.findAll(mob, level);
        if (beacon.isEmpty() && passThrough.isEmpty())
            return;
        EntityRecipe recipe = BeaconTransformationRecipe.isInBeam(level, mob.blockPosition())
                ? findMet(beacon, level, mob.blockPosition()) : null;
        if (recipe == null)
            recipe = findTouched(mob, level, passThrough);
        CompoundTag data = mob.getPersistentData();
        if (recipe == null)
            data.remove(RESULT);
        else if (!data.contains(RESULT))
            transform(mob, level, recipe);
    }

    @Nullable
    private static <R extends EntityRecipe> R findMet(List<R> recipes, Level level, BlockPos pos) {
        return recipes.stream().filter(recipe -> Conditions.areMet(recipe, level, pos)).findFirst().orElse(null);
    }

    @Nullable
    private static EntityPassThroughRecipe findTouched(Mob mob, Level level, List<EntityPassThroughRecipe> recipes) {
        if (recipes.isEmpty())
            return null;
        AABB box = mob.getBoundingBox().deflate(1e-7);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.getMinPosition()),
                BlockPos.containing(box.getMaxPosition()))) {
            for (EntityPassThroughRecipe recipe : recipes) {
                if (PassThroughRecipe.isIn(level, pos, recipe.blocks()) && Conditions.areMet(recipe, level, pos))
                    return recipe;
            }
        }
        return null;
    }

    private static boolean tickMoon(Mob mob, ServerLevel level) {
        if (!LunarTransformationRecipe.isMoonOut(level))
            return false;
        List<EntityLunarRecipe> recipes = EntityLunarRecipe.findAll(mob, level);
        BlockPos pos = mob.blockPosition();
        if (recipes.isEmpty() || !level.canSeeSky(pos))
            return false;
        EntityLunarRecipe recipe = recipes.stream()
                .filter(candidate -> candidate.moonlight().isOut(level) && Conditions.areMet(candidate, level, pos))
                .findFirst().orElse(null);
        if (recipe == null)
            return false;
        CompoundTag data = mob.getPersistentData();
        int ticks = data.getInt(MOONLIT) + INTERVAL;
        if (ticks >= recipe.time()) {
            if (transform(mob, level, recipe))
                return true;
            ticks = 0;
        }
        data.putInt(MOONLIT, ticks);
        return false;
    }

    private static boolean transform(Mob mob, ServerLevel level, EntityRecipe recipe) {
        Vec3 middle = mob.getBoundingBox().getCenter();
        boolean done = recipe.apply(level, mob, result -> {
            // Portals leave it alone for as long as it is inside.
            result.setPortalCooldown();
            if (result instanceof Mob)
                result.getPersistentData().putBoolean(RESULT, true);
            else if (result instanceof ItemEntity item)
                ItemTransformation.markAsResult(item);
        });
        if (!done)
            return false;
        level.sendParticles(ParticleTypes.FLASH, middle.x, middle.y, middle.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, middle.x, middle.y, middle.z, 20, .3, .4, .3, .1);
        level.playSound(null, middle.x, middle.y, middle.z, recipe instanceof EntityBeaconRecipe
                ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1, 1.2f);
        return true;
    }
}
