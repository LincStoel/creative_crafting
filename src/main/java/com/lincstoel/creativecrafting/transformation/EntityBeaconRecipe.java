package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.CodecSerializer;
import com.lincstoel.creativecrafting.recipe.EntityChange;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

/** For mobs that get into the beam of a beacon. */
public record EntityBeaconRecipe(EntityChange change) implements EntityRecipe {
    public static final RecipeSerializer<EntityBeaconRecipe> SERIALIZER = new CodecSerializer<>(
            EntityChange.CODEC.xmap(EntityBeaconRecipe::new, EntityBeaconRecipe::change),
            EntityChange.STREAM_CODEC.map(EntityBeaconRecipe::new, EntityBeaconRecipe::change));

    /** In the order to try them. None if the config doesn't allow the mob. */
    static List<EntityBeaconRecipe> findAll(Mob mob, Level level) {
        return EntityRecipe.findAll(AllCreativeCraftingRecipes.ENTITY_BEACON_TRANSFORMATION,
                CreativeCraftingConfig.ENTITY_BEACON_TRANSFORMATION, mob, level);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.ENTITY_BEACON_TRANSFORMATION.getType();
    }
}
