package com.lincstoel.creativecrafting.recipe;

import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;

import java.util.List;

/** For fields of recipes that are an id, a tag or a list of ids. */
public final class RecipeSets {
    private RecipeSets() {}

    /** Sends what is in a tag rather than its name, so that clients don't depend on having the tag. */
    public static <T> StreamCodec<RegistryFriendlyByteBuf, HolderSet<T>> streamCodec(
            ResourceKey<? extends Registry<T>> registry) {
        return ByteBufCodecs.holderRegistry(registry).apply(ByteBufCodecs.list())
                .map(HolderSet::direct, holders -> holders.stream().toList());
    }

    /** What is in a tag isn't known yet while recipes are loading, so those never are. */
    public static boolean isEmptyList(HolderSet<?> holders) {
        return holders.unwrap().right().map(List::isEmpty).orElse(false);
    }
}
