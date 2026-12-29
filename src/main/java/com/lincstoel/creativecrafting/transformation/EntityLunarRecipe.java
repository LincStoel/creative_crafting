package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.CodecSerializer;
import com.lincstoel.creativecrafting.recipe.EntityChange;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

/** For mobs that are out at night for a while. */
public record EntityLunarRecipe(EntityChange change, Moonlight moonlight) implements EntityRecipe {
    public static final RecipeSerializer<EntityLunarRecipe> SERIALIZER = new CodecSerializer<>(
            RecordCodecBuilder.<EntityLunarRecipe>mapCodec(instance -> instance.group(
                    EntityChange.CODEC.forGetter(EntityLunarRecipe::change),
                    Moonlight.CODEC.forGetter(EntityLunarRecipe::moonlight)
            ).apply(instance, EntityLunarRecipe::new)),
            StreamCodec.composite(
                    EntityChange.STREAM_CODEC, EntityLunarRecipe::change,
                    Moonlight.STREAM_CODEC, EntityLunarRecipe::moonlight,
                    EntityLunarRecipe::new));

    /** In the order to try them. None if the config doesn't allow the mob. */
    static List<EntityLunarRecipe> findAll(Mob mob, Level level) {
        return EntityRecipe.findAll(AllCreativeCraftingRecipes.ENTITY_LUNAR_TRANSFORMATION,
                CreativeCraftingConfig.ENTITY_LUNAR_TRANSFORMATION, mob, level);
    }

    public int time() {
        return moonlight.timeOr(CreativeCraftingConfig.ENTITY_LUNAR_DEFAULT_TIME);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.ENTITY_LUNAR_TRANSFORMATION.getType();
    }
}
