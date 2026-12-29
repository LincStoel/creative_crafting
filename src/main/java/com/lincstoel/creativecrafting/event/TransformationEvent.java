package com.lincstoel.creativecrafting.event;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Fired on the server right before one of the mod's recipes is done, when nothing has changed yet. Nothing happens if it
 * is cancelled: the items, block or mob stay as they are, or are blown up, struck and so on as usual.
 * <p>
 * Whatever keeps trying, such as an item that lies in the beam of a beacon, asks again after a second.
 */
public final class TransformationEvent extends Event implements ICancellableEvent {
    /** On items and mobs: the game time until which they aren't asked about again. */
    private static final String DECLINED_UNTIL = CreativeCrafting.MOD_ID + ":declined_until";
    public static final int DECLINED_TICKS = 20;

    private final ServerLevel level;
    private final ResourceLocation type;
    private final Recipe<?> recipe;
    private final Vec3 position;
    private final List<ItemStack> items;
    @Nullable
    private final Entity entity;
    @Nullable
    private final BlockState block;

    private TransformationEvent(ServerLevel level, ResourceLocation type, Recipe<?> recipe, Vec3 position,
            List<ItemStack> items, @Nullable Entity entity, @Nullable BlockState block) {
        this.level = level;
        this.type = type;
        this.recipe = recipe;
        this.position = position;
        this.items = items.stream().map(ItemStack::copy).toList();
        this.entity = entity;
        this.block = block;
    }

    /** For items. {@code entity} is one of them, if they lie in the world. */
    public static boolean allowsItems(ServerLevel level, IRecipeTypeInfo type, Recipe<?> recipe, Vec3 position,
            List<ItemStack> items, @Nullable ItemEntity entity) {
        return allows(new TransformationEvent(level, type.getId(), recipe, position, items, entity, null));
    }

    public static boolean allowsBlock(ServerLevel level, Recipe<?> recipe, BlockPos pos, BlockState block) {
        return allows(new TransformationEvent(level, typeOf(recipe), recipe, pos.getCenter(), List.of(), null, block));
    }

    public static boolean allowsMob(ServerLevel level, Recipe<?> recipe, Mob mob) {
        return allows(new TransformationEvent(level, typeOf(recipe), recipe, mob.position(), List.of(), mob, null));
    }

    private static ResourceLocation typeOf(Recipe<?> recipe) {
        return BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
    }

    private static boolean allows(TransformationEvent event) {
        boolean allowed = !NeoForge.EVENT_BUS.post(event).isCanceled();
        if (event.entity == null)
            return allowed;
        if (!allowed)
            event.entity.getPersistentData().putLong(DECLINED_UNTIL, event.level.getGameTime() + DECLINED_TICKS);
        // Listeners can have removed it.
        return allowed && event.entity.isAlive();
    }

    /** Whether this has been cancelled for it a moment ago. */
    public static boolean isDeclined(Entity entity) {
        return entity.getPersistentData().getLong(DECLINED_UNTIL) > entity.level().getGameTime();
    }

    public ServerLevel getLevel() {
        return level;
    }

    /** Such as {@code creative_crafting:item_lightning}. */
    public ResourceLocation getType() {
        return type;
    }

    public Recipe<?> getRecipe() {
        return recipe;
    }

    /** That of the sequenced assembly if this is one of its steps. Null if the recipe isn't from a data pack. */
    @Nullable
    public ResourceLocation getRecipeId() {
        for (RecipeHolder<?> holder : level.getRecipeManager().getRecipes()) {
            if (holder.value() == recipe || holder.value() instanceof SequencedAssemblyRecipe assembly
                    && assembly.getSequence().stream().anyMatch(step -> step.getRecipe() == recipe))
                return holder.id();
        }
        return null;
    }

    public Vec3 getPosition() {
        return position;
    }

    /** Copies of the items that go in. Empty for blocks and mobs. */
    public List<ItemStack> getItems() {
        return items;
    }

    /** The mob, or one of the items if they lie in the world. */
    @Nullable
    public Entity getEntity() {
        return entity;
    }

    /** Null unless it is a block that is transformed. */
    @Nullable
    public BlockState getBlockState() {
        return block;
    }

    /** Who threw the item or owns the mob, if they are online. */
    @Nullable
    public Player getPlayer() {
        Entity owner = entity instanceof ItemEntity item ? item.getOwner()
                : entity instanceof OwnableEntity owned ? owned.getOwner() : null;
        return owner instanceof Player player ? player : null;
    }
}
