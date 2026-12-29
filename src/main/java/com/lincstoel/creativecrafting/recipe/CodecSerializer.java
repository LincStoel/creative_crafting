package com.lincstoel.creativecrafting.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** A serializer that is only its codecs. */
public record CodecSerializer<R extends Recipe<?>>(MapCodec<R> codec,
        StreamCodec<RegistryFriendlyByteBuf, R> streamCodec) implements RecipeSerializer<R> {}
