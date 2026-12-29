package com.lincstoel.creativecrafting.lightning;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.recipe.ItemCombining;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Applies the recipes for lightning to the items and mobs that it hits, and to the block that it strikes. */
public final class LightningTransformation {
    /**
     * On results: the game time until which lightning doesn't hurt or transform them. Each one strikes for several ticks.
     * Items are safe from the fires that it starts for as long.
     */
    private static final String SAFE_UNTIL = CreativeCrafting.MOD_ID + ":strike_proof_until";
    /** How far lightning hits things, to the sides and down. */
    private static final double RADIUS = 3;
    private static final double RADIUS_UP = 9;

    private LightningTransformation() {}

    /** Called before the lightning does anything. Not for ones that are only for looks. */
    public static void onStrike(ServerLevel level, LightningBolt bolt) {
        transformItems(level, bolt.position());
        if (!CreativeCraftingConfig.BLOCK_LIGHTNING.isEnabled())
            return;
        // The same as in LightningBolt.getStrikePosition().
        BlockPos struck = BlockPos.containing(bolt.getX(), bolt.getY() - 1e-6, bolt.getZ());
        BlockState state = level.getBlockState(struck);
        // Rods pass it on to what they are attached to, as they do to clean copper.
        if (!transformBlock(level, struck) && state.getBlock() instanceof LightningRodBlock)
            transformBlock(level, struck.relative(state.getValue(LightningRodBlock.FACING).getOpposite()));
    }

    private static void transformItems(ServerLevel level, Vec3 pos) {
        if (!CreativeCraftingConfig.ITEM_LIGHTNING.isEnabled())
            return;
        AABB hit = new AABB(pos.x - RADIUS, pos.y - RADIUS, pos.z - RADIUS, pos.x + RADIUS, pos.y + RADIUS_UP,
                pos.z + RADIUS);
        List<ItemEntity> items = new ArrayList<>(level.getEntitiesOfClass(ItemEntity.class, hit,
                item -> item.isAlive() && !isSafe(item)
                        && CreativeCraftingConfig.ITEM_LIGHTNING.allows(item.getItem().getItemHolder())));
        if (items.isEmpty())
            return;
        items.sort(Comparator.comparingDouble(item -> item.distanceToSqr(pos)));
        for (ItemLightningRecipe recipe : ItemLightningRecipe.all(level, BlockPos.containing(pos)))
            ItemCombining.combineAll(level, items, recipe, CreativeCraftingConfig.ITEM_LIGHTNING_REACH.get(), item -> {
                protect(item, CreativeCraftingConfig.ITEM_LIGHTNING_STRIKE_PROOF_TIME.get());
                sparks(level, item.position().add(0, .25, 0), .15);
            });
    }

    private static boolean transformBlock(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !CreativeCraftingConfig.BLOCK_LIGHTNING.allows(state.getBlockHolder()))
            return false;
        var recipe = BlockLightningRecipe.find(state, level, pos);
        if (recipe.isEmpty() || !recipe.get().apply(level, pos, state, item ->
                protect(item, CreativeCraftingConfig.BLOCK_LIGHTNING_STRIKE_PROOF_TIME.get())))
            return false;
        sparks(level, pos.getCenter(), .4);
        return true;
    }

    /** Before lightning hurts it, or does what it does in vanilla, such as turn pigs into zombified piglins. */
    public static void onStruck(EntityStruckByLightningEvent event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level))
            return;
        if (isSafe(entity)) {
            event.setCanceled(true);
            return;
        }
        // Each one strikes for several ticks.
        if (!(entity instanceof Mob mob) || TransformationEvent.isDeclined(mob)
                || !CreativeCraftingConfig.ENTITY_LIGHTNING.allows(entity.getType().builtInRegistryHolder()))
            return;
        EntityLightningRecipe.find(mob, level).ifPresent(recipe -> {
            Vec3 middle = mob.getBoundingBox().getCenter();
            // Items can't get out of the fire.
            if (!recipe.apply(level, mob, result -> protect(result, result instanceof ItemEntity
                    ? CreativeCraftingConfig.ITEM_LIGHTNING_STRIKE_PROOF_TIME.get()
                    : CreativeCraftingConfig.ENTITY_LIGHTNING_STRIKE_PROOF_TIME.get())))
                return;
            sparks(level, middle, .4);
            event.setCanceled(true);
        });
    }

    /** Only for items, as mobs can get out of the fire. */
    public static void onInvulnerabilityCheck(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof ItemEntity item && !item.level().isClientSide
                && (event.getSource().is(DamageTypeTags.IS_FIRE) || event.getSource().is(DamageTypeTags.IS_LIGHTNING))
                && isSafe(item))
            event.setInvulnerable(true);
    }

    /** Only one of them keeps its data, so results wait until they aren't safe anymore. */
    public static boolean canMerge(ItemEntity item, ItemEntity other) {
        return safeUntil(item) == safeUntil(other);
    }

    private static boolean isSafe(Entity entity) {
        return safeUntil(entity) > 0;
    }

    /** 0 if lightning hurts it. */
    private static long safeUntil(Entity entity) {
        long time = entity.getPersistentData().getLong(SAFE_UNTIL);
        return time > entity.level().getGameTime() ? time : 0;
    }

    private static void protect(Entity entity, int ticks) {
        entity.getPersistentData().putLong(SAFE_UNTIL, entity.level().getGameTime() + ticks);
    }

    private static void sparks(ServerLevel level, Vec3 pos, double spread) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 20, spread, spread, spread, .2);
    }
}
