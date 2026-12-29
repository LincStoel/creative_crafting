package com.lincstoel.creativecrafting.fluid;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

import java.util.List;
import java.util.stream.Stream;

/** The fluids in the world that a recipe works with, still or flowing: written as an id, a tag or a list of ids. */
public record RecipeFluids(HolderSet<Fluid> listed) {
    public static final Codec<RecipeFluids> CODEC =
            RegistryCodecs.homogeneousList(Registries.FLUID).xmap(RecipeFluids::new, RecipeFluids::listed);
    /** Sends what is in a tag rather than its name, so that clients don't depend on having the tag. */
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeFluids> STREAM_CODEC =
            ByteBufCodecs.holderRegistry(Registries.FLUID).apply(ByteBufCodecs.list())
                    .map(holders -> new RecipeFluids(HolderSet.direct(holders)), fluids -> fluids.listed.stream().toList());

    /** Their still forms. */
    public Stream<Fluid> still() {
        return listed.stream().map(Holder::value).map(RecipeFluids::still).distinct();
    }

    public boolean contains(Fluid still) {
        return still().anyMatch(fluid -> fluid == still);
    }

    /** The fluids to validate. None for a tag, as what is in it isn't known yet while recipes are loading. */
    public List<Holder<Fluid>> known() {
        return listed.unwrap().right().orElse(List.of());
    }

    public boolean isEmptyList() {
        return listed.unwrap().right().map(List::isEmpty).orElse(false);
    }

    public static Fluid still(Fluid fluid) {
        return fluid instanceof FlowingFluid flowing ? flowing.getSource() : fluid;
    }

    public static boolean canBePlaced(Fluid still) {
        return !still.defaultFluidState().createLegacyBlock().isAir();
    }

    /** An id for what a kind of recipe has one of per fluid, such as JEI pages. */
    public static ResourceLocation id(String kind, Fluid still) {
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(still);
        return CreativeCrafting.rl(kind + "/" + id.getNamespace() + "/" + id.getPath());
    }
}
