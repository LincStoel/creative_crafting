package com.lincstoel.creativecrafting.resonance;

import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.recipe.ItemCombining;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.NoteBlockEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;

/**
 * Applies {@link ItemResonanceRecipe}s, {@link BlockResonanceRecipe}s and {@link EntityResonanceRecipe}s to what is close to note blocks, bells and
 * steam whistles when they sound. Bells and whistles get here through mixins.
 */
public final class Resonance {
    /** How often steam whistles, which sound for as long as they are on, count as played again. */
    public static final int WHISTLE_INTERVAL = 20;

    private Resonance() {}

    public static void onNoteBlock(NoteBlockEvent.Play event) {
        // Mob heads and the like always sound the same, whatever the note.
        if (event.getLevel() instanceof ServerLevel level)
            play(level, event.getPos(), event.getState(), event.getInstrument().isTunable()
                    ? OptionalInt.of(event.getVanillaNoteId()) : OptionalInt.empty());
    }

    /** For bells, which have no pitch. */
    public static void onBell(ServerLevel level, BlockPos pos) {
        play(level, pos, level.getBlockState(pos), OptionalInt.empty());
    }

    /** The higher the whistle, the lower the pitch: by one for each half block that is on top of it. */
    public static void onWhistle(ServerLevel level, BlockPos pos, BlockState state, int pitch) {
        play(level, pos, state, OptionalInt.of(Math.max(0, Tone.MAX_NOTE - pitch)));
    }

    private static void play(ServerLevel level, BlockPos pos, BlockState source, OptionalInt note) {
        Vec3 center = pos.getCenter();
        // Both before anything changes, so that nothing is transformed twice.
        List<ItemEntity> items = !CreativeCraftingConfig.ITEM_RESONANCE.isEnabled() ? List.of()
                : near(level, center, ItemEntity.class, CreativeCraftingConfig.ITEM_RESONANCE_RANGE.get(),
                        item -> CreativeCraftingConfig.ITEM_RESONANCE.allows(item.getItem().getItemHolder()));
        List<Mob> mobs = !CreativeCraftingConfig.ENTITY_RESONANCE.isEnabled() ? List.of()
                : near(level, center, Mob.class, CreativeCraftingConfig.ENTITY_RESONANCE_RANGE.get(),
                        mob -> CreativeCraftingConfig.ENTITY_RESONANCE.allows(mob.getType().builtInRegistryHolder()));
        if (CreativeCraftingConfig.ITEM_RESONANCE.isEnabled()) {
            List<ItemResonanceRecipe> recipes = ItemResonanceRecipe.forSound(source, note, level, pos);
            ResonanceProcessing.play(level, pos, source, note, items, recipes);
            for (ItemResonanceRecipe recipe : recipes)
                ItemCombining.combineAll(level, items, recipe, CreativeCraftingConfig.ITEM_RESONANCE_REACH.get(),
                        item -> chime(level, item));
        }
        playToBlocks(level, pos, source, note);
        if (mobs.isEmpty())
            return;
        List<EntityResonanceRecipe> recipes = EntityResonanceRecipe.forSound(source, note, level, pos);
        for (Mob mob : mobs) {
            recipes.stream().filter(recipe -> recipe.accepts(mob)).findFirst().ifPresent(recipe -> {
                Vec3 middle = mob.getBoundingBox().getCenter();
                if (recipe.apply(level, mob, result -> {}))
                    chime(level, middle, .4);
            });
        }
    }

    /** Every one of them once. Not what makes the sound itself. */
    private static void playToBlocks(ServerLevel level, BlockPos pos, BlockState source, OptionalInt note) {
        if (!CreativeCraftingConfig.BLOCK_RESONANCE.isEnabled())
            return;
        List<BlockResonanceRecipe> recipes = BlockResonanceRecipe.forSound(source, note, level, pos);
        if (recipes.isEmpty())
            return;
        double range = CreativeCraftingConfig.BLOCK_RESONANCE_RANGE.get();
        for (BlockPos near : BlockPos.withinManhattan(pos, (int) range, (int) range, (int) range)) {
            if (near.equals(pos) || near.distSqr(pos) > range * range || !level.isLoaded(near))
                continue;
            BlockState state = level.getBlockState(near);
            if (state.isAir() || !CreativeCraftingConfig.BLOCK_RESONANCE.allows(state.getBlockHolder()))
                continue;
            BlockPos block = near.immutable();
            recipes.stream().filter(recipe -> state.is(recipe.blocks())).findFirst().ifPresent(recipe -> {
                if (recipe.apply(level, block, state, item -> {}))
                    chime(level, block.getCenter(), .4);
            });
        }
    }

    /** The closest first. Not what other mods have just protected. */
    private static <E extends Entity> List<E> near(ServerLevel level, Vec3 center, Class<E> type, double range,
            Predicate<E> allowed) {
        List<E> found = new ArrayList<>(level.getEntitiesOfClass(type, AABB.ofSize(center, range * 2, range * 2, range * 2),
                entity -> entity.isAlive() && !TransformationEvent.isDeclined(entity)
                        && entity.distanceToSqr(center) <= range * range && allowed.test(entity)));
        found.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(center)));
        return found;
    }

    static void chime(ServerLevel level, ItemEntity item) {
        chime(level, item.position().add(0, .25, 0), .15);
    }

    static void chime(ServerLevel level, Vec3 pos, double spread) {
        level.sendParticles(ParticleTypes.NOTE, pos.x, pos.y, pos.z, 6, spread, spread, spread, 1);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, 1);
    }
}
