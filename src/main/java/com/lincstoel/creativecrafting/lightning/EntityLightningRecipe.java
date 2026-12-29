package com.lincstoel.creativecrafting.lightning;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.EntityChange;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.Optional;

/** For mobs that lightning strikes. */
public record EntityLightningRecipe(EntityChange change) implements EntityRecipe {
    static Optional<EntityLightningRecipe> find(Entity entity, Level level) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.ENTITY_LIGHTNING
                        .<SingleRecipeInput, EntityLightningRecipe>getType())
                .stream()
                .filter(recipe -> recipe.value().accepts(entity)
                        && Conditions.areMet(recipe.value(), level, entity.blockPosition()))
                .min(Conditions.<EntityLightningRecipe>order().thenComparing(RecipeHolder::id))
                .map(RecipeHolder::value);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AllCreativeCraftingRecipes.ENTITY_LIGHTNING.getSerializer();
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.ENTITY_LIGHTNING.getType();
    }

    public static final class Serializer implements RecipeSerializer<EntityLightningRecipe> {
        private static final MapCodec<EntityLightningRecipe> CODEC =
                EntityChange.CODEC.xmap(EntityLightningRecipe::new, EntityLightningRecipe::change);
        private static final StreamCodec<RegistryFriendlyByteBuf, EntityLightningRecipe> STREAM_CODEC =
                EntityChange.STREAM_CODEC.map(EntityLightningRecipe::new, EntityLightningRecipe::change);

        @Override
        public MapCodec<EntityLightningRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EntityLightningRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
