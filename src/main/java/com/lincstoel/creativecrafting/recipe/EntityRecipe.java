package com.lincstoel.creativecrafting.recipe;

import com.lincstoel.creativecrafting.CreativeCraftingConfig.Section;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;

/** A recipe that does an {@link EntityChange} in the world. Has nothing to do with items. */
public interface EntityRecipe extends Recipe<SingleRecipeInput> {
    EntityChange change();

    /**
     * Returns whether it has been done, which other mods can prevent. {@code prepare} gets the new mob, and items
     * before they are added to the world.
     */
    default boolean apply(ServerLevel level, Mob mob, Consumer<Entity> prepare) {
        return TransformationEvent.allowsMob(level, this, mob) && change().apply(level, mob, prepare);
    }

    /** The recipes of a type that take the mob, in the order to try them. None if the config doesn't allow it. */
    static <R extends EntityRecipe> List<R> findAll(IRecipeTypeInfo type, Section<EntityType<?>> config, Mob mob,
            Level level) {
        List<RecipeHolder<R>> recipes = level.getRecipeManager().getAllRecipesFor(type.<SingleRecipeInput, R>getType());
        // Mobs are checked all the time, and there are mostly no recipes at all.
        if (recipes.isEmpty() || !config.allows(mob.getType().builtInRegistryHolder()))
            return List.of();
        return recipes.stream().filter(recipe -> recipe.value().accepts(mob))
                .sorted(Conditions.<R>order().thenComparing(RecipeHolder::id))
                .map(RecipeHolder::value).toList();
    }

    default boolean accepts(Entity entity) {
        return change().entities().contains(entity.getType().builtInRegistryHolder());
    }

    @Override
    default boolean matches(SingleRecipeInput input, Level level) {
        return false;
    }

    @Override
    default ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    default boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    default ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    /** Keeps it out of the recipe book, and says that having no ingredients is fine. */
    @Override
    default boolean isSpecial() {
        return true;
    }
}
