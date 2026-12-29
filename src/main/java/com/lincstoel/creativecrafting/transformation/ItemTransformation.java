package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.lincstoel.creativecrafting.mixin.EntityAccessor;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Applies {@link TransformationRecipe}s to items that pass through the beam of a beacon or a block that isn't solid, or
 * have been where a {@link TimedTransformationRecipe} needs them. The results fly on. If they levitate, they float up like Create's refined radiance, stay at the top for a bit, and drop.
 * Items launched by weighted ejectors aren't entities while they fly, and get here through {@link com.lincstoel.creativecrafting.mixin.EjectorBlockEntityMixin}.
 */
public final class ItemTransformation {
    /**
     * On results, so that they aren't transformed again as they float up and fall back down: which item they are. Fans
     * and falling anvils turn them into others without replacing the entity, and those can be transformed.
     */
    private static final String RESULT = CreativeCrafting.MOD_ID + ":result";
    /** On results while they levitate: counts the ticks they have been floating, from {@link #startOfRise}. */
    private static final String FLOATING = CreativeCrafting.MOD_ID + ":floating";
    /** On results that levitate: how many ticks they stay at the top. */
    private static final String HOVER_TIME = CreativeCrafting.MOD_ID + ":hover_time";
    /** On results that stay at the top, as there is only the void to drop into. */
    private static final String STAYS_UP = CreativeCrafting.MOD_ID + ":stays_up";
    /** The part of its speed that an item loses to drag each tick. */
    private static final double DRAG = .02;
    /** Results stop rising when they are slower than this. */
    private static final double ZENITH_SPEED = .01;
    /** When {@link #FLOATING} says that a result has to be at the top. Ones with less far to go start closer to it. */
    private static final int MAX_RISE_TICKS = 170;
    /** What results get on top of the time it takes them to slow down, before they have to be at the top. */
    private static final int SPARE_RISE_TICKS = 10;

    /** How often items that lie still are checked, as beams and blocks can also come to them. */
    private static final int CHECK_INTERVAL = 10;
    /** Keeps results from starting partly inside of the blocks next to what they pass through. */
    private static final double HALF_ITEM_WIDTH = .125;
    private static final double ITEM_HEIGHT = .25;

    /** In the order to try them. */
    private static final List<IRecipeTypeInfo> TYPES = List.of(AllCreativeCraftingRecipes.BEACON_TRANSFORMATION,
            AllCreativeCraftingRecipes.PASS_THROUGH_TRANSFORMATION);

    /** What happens where an item is transformed. */
    private record Effect(ParticleOptions particles, SoundEvent sound) {}

    private static final Effect BEAM_EFFECT = new Effect(ParticleTypes.END_ROD, SoundEvents.BEACON_POWER_SELECT);
    private static final Effect PORTAL_EFFECT =
            new Effect(ParticleTypes.REVERSE_PORTAL, SoundEvents.RESPAWN_ANCHOR_CHARGE);
    private static final Effect BLOCK_EFFECT = new Effect(ParticleTypes.END_ROD, SoundEvents.AMETHYST_BLOCK_CHIME);
    /** It is only a drop. */
    private static final Effect DRIP_EFFECT =
            new Effect(ParticleTypes.CLOUD, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON);

    /** A recipe that applies, and where. */
    private record Hit(TransformationRecipe recipe, Vec3 pos) {}

    /** How far results float up, and for how long they stay there. */
    private record Levitation(int height, int hoverTime) {
        static Levitation of(TransformationRecipe recipe) {
            if (recipe instanceof BeaconTransformationRecipe)
                return new Levitation(CreativeCraftingConfig.BEACON_LEVITATION_HEIGHT.get(),
                        CreativeCraftingConfig.BEACON_HOVER_TIME.get());
            if (recipe instanceof LunarTransformationRecipe)
                return new Levitation(CreativeCraftingConfig.LUNAR_LEVITATION_HEIGHT.get(),
                        CreativeCraftingConfig.LUNAR_HOVER_TIME.get());
            if (recipe instanceof SolarTransformationRecipe)
                return new Levitation(CreativeCraftingConfig.SOLAR_LEVITATION_HEIGHT.get(),
                        CreativeCraftingConfig.SOLAR_HOVER_TIME.get());
            return new Levitation(CreativeCraftingConfig.PASS_THROUGH_LEVITATION_HEIGHT.get(),
                    CreativeCraftingConfig.PASS_THROUGH_HOVER_TIME.get());
        }
    }

    private ItemTransformation() {}

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(item.level() instanceof ServerLevel level)
                || !item.isAlive())
            return;
        if (VoidTransformation.tickReturn(item, level))
            return;
        CompoundTag data = item.getPersistentData();
        if (data.contains(FLOATING))
            tickFloating(item, level);
        if (isResult(item))
            return;
        // Even if it turns back into what it was.
        data.remove(RESULT);
        if (TimedTransformation.tick(item, level)) {
            item.discard();
            return;
        }
        if (TransformationEvent.isDeclined(item))
            return;
        Vec3 from = new Vec3(item.xOld, item.yOld, item.zOld);
        if (item.tickCount % CHECK_INTERVAL != 0 && item.tickCount > 1 && from.equals(item.position()))
            return;
        if (transform(level, item.getItem(), from, item.position(), item.getDeltaMovement(), item)
                || !TransformationEvent.isDeclined(item) && touch(item, level)
                || !TransformationEvent.isDeclined(item) && VoidTransformation.tick(item, level))
            item.discard();
    }

    private static boolean isResult(ItemEntity item) {
        CompoundTag data = item.getPersistentData();
        return data.contains(RESULT) && data.getString(RESULT).equals(idOf(item));
    }

    /** It is left alone until it is something else. */
    static void markAsResult(ItemEntity item) {
        item.getPersistentData().putString(RESULT, idOf(item));
    }

    private static String idOf(ItemEntity item) {
        return BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString();
    }

    /** Only one of them keeps its data, so what that says has to be true for both. */
    public static boolean canMerge(ItemEntity item, ItemEntity other) {
        return isResult(item) == isResult(other)
                && item.getPersistentData().contains(FLOATING) == other.getPersistentData().contains(FLOATING)
                && !VoidTransformation.isReturning(item) && !VoidTransformation.isReturning(other);
    }

    /**
     * Blocks affect items as soon as they touch them, before their middle is inside: portals teleport them in their next
     * tick, and cobwebs stop them.
     */
    private static boolean touch(ItemEntity item, ServerLevel level) {
        List<TransformationRecipe> recipes = TransformationRecipe.findAll(
                AllCreativeCraftingRecipes.PASS_THROUGH_TRANSFORMATION, item.getItem(), level);
        if (recipes.isEmpty())
            return false;
        AABB box = item.getBoundingBox().deflate(1e-7);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.getMinPosition()),
                BlockPos.containing(box.getMaxPosition()))) {
            TransformationRecipe recipe = findAt(level, recipes, pos);
            if (recipe != null) {
                return transform(level, item.getItem(), new Hit(recipe, clampInto(pos, item.position())),
                        item.getDeltaMovement(), item);
            }
        }
        return false;
    }

    /**
     * Puts the results in the world if there is something between these points that transforms the stack.
     * {@code item} is null if it isn't an entity yet.
     */
    public static boolean transform(ServerLevel level, ItemStack stack, Vec3 from, Vec3 to, Vec3 velocity,
            @Nullable ItemEntity item) {
        for (IRecipeTypeInfo type : TYPES) {
            // Most items don't have a recipe, which is quicker to find out than what they pass through.
            List<TransformationRecipe> recipes = TransformationRecipe.findAll(type, stack, level);
            if (recipes.isEmpty())
                continue;
            Hit hit = findOnPath(level, recipes, from, to);
            if (hit != null) {
                return transform(level, stack, hit, velocity, item);
            }
        }
        return false;
    }

    /** Puts the results in the world. The item has to go after that. Returns false if other mods prevent it. */
    static boolean transformInPlace(ServerLevel level, ItemEntity item, TransformationRecipe recipe) {
        return transform(level, item.getItem(), new Hit(recipe, item.position()), item.getDeltaMovement(), item);
    }

    private static boolean transform(ServerLevel level, ItemStack stack, Hit hit, Vec3 velocity,
            @Nullable ItemEntity item) {
        Vec3 pos = hit.pos();
        if (!TransformationEvent.allowsItems(level, hit.recipe().getTypeInfo(), hit.recipe(), pos, List.of(stack), item))
            return false;
        boolean inPortal = level.getBlockState(BlockPos.containing(pos)).getBlock() instanceof Portal;
        for (ItemStack result : RecipeApplier.applyRecipeOn(level, stack, hit.recipe(), true))
            release(level, result, pos, velocity, hit.recipe(), inPortal);
        Effect effect = hit.recipe() instanceof BeaconTransformationRecipe ? BEAM_EFFECT
                : hit.recipe() instanceof DripstoneTransformationRecipe ? DRIP_EFFECT
                : inPortal ? PORTAL_EFFECT : BLOCK_EFFECT;
        if (effect != DRIP_EFFECT)
            level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(effect.particles(), pos.x, pos.y, pos.z, 20, .1, .1, .1, .15);
        level.playSound(null, pos.x, pos.y, pos.z, effect.sound(), SoundSource.BLOCKS, .5f, 1.5f);
        return true;
    }

    /** Keeps the horizontal velocity. The vertical one too, unless it levitates: those all float up at the same speed. */
    private static void release(ServerLevel level, ItemStack stack, Vec3 pos, Vec3 velocity,
            TransformationRecipe recipe, boolean inPortal) {
        boolean levitates = recipe.levitates();
        Levitation levitation = Levitation.of(recipe);
        ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack,
                velocity.x, levitates ? riseSpeed(levitation.height()) : velocity.y, velocity.z);
        item.setDefaultPickUpDelay();
        item.setNoGravity(levitates);
        // The portal leaves it alone, and renews this for as long as it is inside.
        if (inPortal)
            item.setPortalCooldown();
        markAsResult(item);
        if (levitates) {
            item.getPersistentData().putInt(FLOATING, startOfRise(levitation.height()));
            item.getPersistentData().putInt(HOVER_TIME, levitation.hoverTime());
        }
        level.addFreshEntity(item);
    }

    /** With which drag stops an item after this many blocks. For 12, it is that of refined radiance. */
    private static double riseSpeed(int height) {
        return ZENITH_SPEED + height * DRAG;
    }

    /** Leaves a little more time than it takes to slow down. For results that can't, such as in water. */
    private static int startOfRise(int height) {
        double ticks = Math.log(ZENITH_SPEED / riseSpeed(height)) / Math.log(1 - DRAG);
        return MAX_RISE_TICKS - SPARE_RISE_TICKS - (int) Math.ceil(ticks);
    }

    /** For results that are above the void. */
    static void floatUp(ItemEntity item) {
        int height = CreativeCraftingConfig.VOID_LEVITATION_HEIGHT.get();
        item.setNoGravity(true);
        item.setDeltaMovement(0, riseSpeed(height), 0);
        markAsResult(item);
        item.getPersistentData().putInt(FLOATING, startOfRise(height));
        item.getPersistentData().putBoolean(STAYS_UP, true);
    }

    private static void tickFloating(ItemEntity item, ServerLevel level) {
        CompoundTag data = item.getPersistentData();
        int ticks = data.getInt(FLOATING) + 1;
        if (ticks < MAX_RISE_TICKS)
            keepFromSticking(item);
        // It has slowed down, or hit a ceiling.
        if (ticks < MAX_RISE_TICKS && item.getDeltaMovement().y < ZENITH_SPEED)
            ticks = MAX_RISE_TICKS;
        if (ticks == MAX_RISE_TICKS)
            item.setDeltaMovement(item.getDeltaMovement().multiply(1, 0, 1));
        if (data.getBoolean(STAYS_UP))
            ticks = Math.min(ticks, MAX_RISE_TICKS + 1);
        else if (ticks >= MAX_RISE_TICKS + data.getInt(HOVER_TIME)) {
            item.setNoGravity(false);
            data.remove(FLOATING);
            return;
        }
        data.putInt(FLOATING, ticks);
        if (level.random.nextInt(4) == 0)
            level.sendParticles(ParticleTypes.END_ROD, item.getX(), item.getY() + .25, item.getZ(), 1, .2, .1, .2, 0);
    }

    /** Cobwebs and the like would stop it in its next tick, often right where it was transformed. */
    private static void keepFromSticking(ItemEntity item) {
        EntityAccessor entity = (EntityAccessor) item;
        if (entity.creative_crafting$getStuckSpeedMultiplier().equals(Vec3.ZERO))
            return;
        entity.creative_crafting$setStuckSpeedMultiplier(Vec3.ZERO);
        // Clients still stop it, so they have to hear about every tick.
        item.hasImpulse = true;
    }

    /** Where something moving between these points gets closest to the middle of the first block that transforms it, if any. */
    @Nullable
    private static Hit findOnPath(Level level, List<TransformationRecipe> recipes, Vec3 from, Vec3 to) {
        if (from.equals(to)) {
            BlockPos pos = BlockPos.containing(to);
            TransformationRecipe recipe = findAt(level, recipes, pos);
            return recipe == null ? null : new Hit(recipe, clampInto(pos, to));
        }
        return BlockGetter.traverseBlocks(from, to, level, (l, pos) -> {
            TransformationRecipe recipe = findAt(l, recipes, pos);
            return recipe == null ? null : new Hit(recipe, closestToMiddle(from, to, pos));
        }, l -> null);
    }

    @Nullable
    private static TransformationRecipe findAt(Level level, List<TransformationRecipe> recipes, BlockPos pos) {
        for (TransformationRecipe recipe : recipes) {
            if (recipe.isMetAt(level, pos))
                return recipe;
        }
        return null;
    }

    private static Vec3 closestToMiddle(Vec3 from, Vec3 to, BlockPos block) {
        Vec3 middle = block.getBottomCenter();
        Vec3 path = to.subtract(from);
        double lengthSqr = path.horizontalDistanceSqr();
        double progress = lengthSqr < 1e-7 ? 1
                : Mth.clamp(((middle.x - from.x) * path.x + (middle.z - from.z) * path.z) / lengthSqr, 0, 1);
        return clampInto(block, from.add(path.scale(progress)));
    }

    /** The closest position at which an item is completely inside of the block. */
    private static Vec3 clampInto(BlockPos block, Vec3 pos) {
        return new Vec3(Mth.clamp(pos.x, block.getX() + HALF_ITEM_WIDTH, block.getX() + 1 - HALF_ITEM_WIDTH),
                Mth.clamp(pos.y, block.getY(), block.getY() + 1 - ITEM_HEIGHT),
                Mth.clamp(pos.z, block.getZ() + HALF_ITEM_WIDTH, block.getZ() + 1 - HALF_ITEM_WIDTH));
    }
}
