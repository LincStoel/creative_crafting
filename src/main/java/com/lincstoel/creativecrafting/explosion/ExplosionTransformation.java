package com.lincstoel.creativecrafting.explosion;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.recipe.ItemCombining;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.ExplosionEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Applies {@link ItemExplosionRecipe}s, {@link BlockExplosionRecipe}s and {@link EntityExplosionRecipe}s to what explosions hit. */
public final class ExplosionTransformation {
    /** On results: the game time until which explosions don't hurt them, so that they survive a pile of TNT going off. */
    private static final String SAFE_UNTIL = CreativeCrafting.MOD_ID + ":blast_proof_until";

    private ExplosionTransformation() {}

    /** Before the explosion hurts anything. Results aren't among what it hits, as that has been determined already. */
    public static void onDetonate(ExplosionEvent.Detonate event) {
        Explosion explosion = event.getExplosion();
        if (!(event.getLevel() instanceof ServerLevel level) || isWind(explosion))
            return;
        event.getAffectedEntities().removeIf(entity -> safeUntil(entity, level) > 0);
        transformMobs(level, explosion, event.getAffectedEntities());

        if (!CreativeCraftingConfig.ITEM_EXPLOSION.isEnabled())
            return;
        Vec3 center = explosion.center();
        List<ItemEntity> items = new ArrayList<>();
        event.getAffectedEntities().forEach(entity -> {
            if (entity instanceof ItemEntity item && item.isAlive() && !TransformationEvent.isDeclined(item)
                    && CreativeCraftingConfig.ITEM_EXPLOSION.allows(item.getItem().getItemHolder())
                    && isHit(item, explosion))
                items.add(item);
        });
        if (items.isEmpty())
            return;
        items.sort(Comparator.comparingDouble(item -> item.distanceToSqr(center)));
        for (ItemExplosionRecipe recipe : ItemExplosionRecipe.forExplosion(explosion, level))
            ItemCombining.combineAll(level, items, recipe, CreativeCraftingConfig.ITEM_EXPLOSION_REACH.get(),
                    item -> protect(item, CreativeCraftingConfig.ITEM_EXPLOSION_BLAST_PROOF_TIME.get()));
    }

    /** The ones that are transformed aren't hurt. */
    private static void transformMobs(ServerLevel level, Explosion explosion, List<Entity> affected) {
        if (!CreativeCraftingConfig.ENTITY_EXPLOSION.isEnabled())
            return;
        List<EntityExplosionRecipe> recipes = EntityExplosionRecipe.forExplosion(explosion, level);
        if (recipes.isEmpty())
            return;
        affected.removeIf(entity -> entity instanceof Mob mob && mob.isAlive() && !TransformationEvent.isDeclined(mob)
                && CreativeCraftingConfig.ENTITY_EXPLOSION.allows(mob.getType().builtInRegistryHolder())
                && isHit(mob, explosion)
                && recipes.stream().filter(recipe -> recipe.accepts(mob)).findFirst()
                .filter(recipe -> recipe.apply(level, mob, result ->
                        protect(result, CreativeCraftingConfig.ENTITY_EXPLOSION_BLAST_PROOF_TIME.get())))
                .isPresent());
    }

    /** 0 if explosions hurt it. */
    private static long safeUntil(Entity entity, Level level) {
        long time = entity.getPersistentData().getLong(SAFE_UNTIL);
        return time > level.getGameTime() ? time : 0;
    }

    /** Only one of them keeps its data, so results wait until they aren't safe anymore. */
    public static boolean canMerge(ItemEntity item, ItemEntity other) {
        return safeUntil(item, item.level()) == safeUntil(other, other.level());
    }

    /** Called right before the explosion breaks blocks. The ones that are transformed here are left alone after that. */
    public static void transformBlocks(ServerLevel level, Explosion explosion) {
        if (!CreativeCraftingConfig.BLOCK_EXPLOSION.isEnabled() || !explosion.interactsWithBlocks() || isWind(explosion) || explosion.getToBlow().isEmpty())
            return;
        List<BlockExplosionRecipe> recipes = BlockExplosionRecipe.forExplosion(explosion, level);
        if (recipes.isEmpty())
            return;
        // Explosions mostly hit many of the same blocks.
        Map<Block, Optional<BlockExplosionRecipe>> found = new HashMap<>();
        explosion.getToBlow().removeIf(pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.isAir())
                return false;
            BlockExplosionRecipe recipe = found.computeIfAbsent(state.getBlock(), block -> recipes.stream()
                    .filter(candidate -> CreativeCraftingConfig.BLOCK_EXPLOSION.allows(state.getBlockHolder())
                            && state.is(candidate.blocks()))
                    .findFirst()).orElse(null);
            if (recipe == null)
                return false;
            return recipe.apply(level, pos.immutable(), state, item ->
                    protect(item, CreativeCraftingConfig.BLOCK_EXPLOSION_BLAST_PROOF_TIME.get()));
        });
    }

    /** Wind charges push things around, but don't blow them up. */
    private static boolean isWind(Explosion explosion) {
        return explosion.getBlockInteraction() == BlockInteraction.TRIGGER_BLOCK;
    }

    /** Things behind walls aren't, although they are among the affected entities. */
    private static boolean isHit(Entity entity, Explosion explosion) {
        double reach = explosion.radius() * 2;
        return !entity.ignoreExplosion(explosion) && entity.distanceToSqr(explosion.center()) <= reach * reach
                && Explosion.getSeenPercent(explosion.center(), entity) > 0;
    }

    private static void protect(Entity entity, int ticks) {
        entity.getPersistentData().putLong(SAFE_UNTIL, entity.level().getGameTime() + ticks);
    }
}
