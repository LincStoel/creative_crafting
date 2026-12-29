package com.lincstoel.creativecrafting.compat.kubejs;

import com.lincstoel.creativecrafting.event.TransformationEvent;
import dev.latvian.mods.kubejs.core.LevelKJS;
import dev.latvian.mods.kubejs.level.KubeLevelEvent;
import dev.latvian.mods.kubejs.level.LevelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** What scripts see of a {@link TransformationEvent}. */
public final class TransformationKubeEvent implements KubeLevelEvent {
    private final TransformationEvent event;

    TransformationKubeEvent(TransformationEvent event) {
        this.event = event;
    }

    @Override
    public Level getLevel() {
        return event.getLevel();
    }

    /** Such as {@code creative_crafting:item_lightning}. */
    public ResourceLocation getType() {
        return event.getType();
    }

    public Recipe<?> getRecipe() {
        return event.getRecipe();
    }

    /** That of the sequenced assembly if this is one of its steps. */
    @Nullable
    public ResourceLocation getRecipeId() {
        return event.getRecipeId();
    }

    public double getX() {
        return event.getPosition().x;
    }

    public double getY() {
        return event.getPosition().y;
    }

    public double getZ() {
        return event.getPosition().z;
    }

    /** The one that is transformed, or the one that the items or mob are in. */
    public LevelBlock getBlock() {
        return ((LevelKJS) getLevel()).kjs$getBlock(BlockPos.containing(event.getPosition()));
    }

    /** Copies of the items that go in. Empty for blocks and mobs. */
    public List<ItemStack> getItems() {
        return event.getItems();
    }

    /** The mob, or one of the items if they lie in the world. */
    @Nullable
    public Entity getEntity() {
        return event.getEntity();
    }

    /** Who threw the item or owns the mob. */
    @Nullable
    public Player getPlayer() {
        return event.getPlayer();
    }

    /** The closest player within this many blocks, for things that nobody has thrown. */
    @Nullable
    public Player getNearestPlayer(double range) {
        return getLevel().getNearestPlayer(getX(), getY(), getZ(), range, false);
    }
}
