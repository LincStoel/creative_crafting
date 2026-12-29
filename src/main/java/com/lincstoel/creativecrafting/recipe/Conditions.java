package com.lincstoel.creativecrafting.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Where and when a recipe works. All of the mod's recipe types can have these fields, and all are optional:
 * {@code dimension}, an id or a list, {@code biome}, an id, tag or list, {@code min_y} and {@code max_y}, and
 * {@code weather}, one or a list.
 */
public record Conditions(List<ResourceKey<Level>> dimensions, Optional<HolderSet<Biome>> biomes, Optional<Integer> minY,
        Optional<Integer> maxY, List<Weather> weather) {
    public static final Conditions NONE =
            new Conditions(List.of(), Optional.empty(), Optional.empty(), Optional.empty(), List.of());

    public static final MapCodec<Conditions> CODEC = RecordCodecBuilder.<Conditions>mapCodec(instance ->
            instance.group(
                    oneOrMore(ResourceKey.codec(Registries.DIMENSION)).optionalFieldOf("dimension", List.of())
                            .forGetter(Conditions::dimensions),
                    RegistryCodecs.homogeneousList(Registries.BIOME).optionalFieldOf("biome")
                            .forGetter(Conditions::biomes),
                    Codec.INT.optionalFieldOf("min_y").forGetter(Conditions::minY),
                    Codec.INT.optionalFieldOf("max_y").forGetter(Conditions::maxY),
                    oneOrMore(Weather.CODEC).optionalFieldOf("weather", List.of()).forGetter(Conditions::weather)
            ).apply(instance, Conditions::new)
    ).validate(Conditions::validate);
    public static final StreamCodec<RegistryFriendlyByteBuf, Conditions> STREAM_CODEC = StreamCodec.composite(
            ResourceKey.streamCodec(Registries.DIMENSION).apply(ByteBufCodecs.list()), Conditions::dimensions,
            ByteBufCodecs.optional(RecipeSets.streamCodec(Registries.BIOME)), Conditions::biomes,
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), Conditions::minY,
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), Conditions::maxY,
            Weather.STREAM_CODEC.apply(ByteBufCodecs.list()), Conditions::weather,
            Conditions::new);

    /** Written without a list if it is only one. */
    public static <T> Codec<List<T>> oneOrMore(Codec<T> codec) {
        return Codec.either(codec, ExtraCodecs.nonEmptyList(codec.listOf()))
                .xmap(either -> either.map(List::of, Function.identity()),
                        list -> list.size() == 1 ? Either.left(list.getFirst()) : Either.right(list));
    }

    /** The ones of any recipe. None for ones that aren't the mod's own. */
    public static Conditions of(Recipe<?> recipe) {
        if (recipe instanceof ProcessingRecipe<?, ?> processing)
            return processing.getParams() instanceof ConditionalParams params ? params.conditions() : NONE;
        if (recipe instanceof BlockRecipe block)
            return block.change().conditions();
        return recipe instanceof EntityRecipe entity ? entity.change().conditions() : NONE;
    }

    /** Recipes with conditions come before ones that work anywhere, so that they can be exceptions to those. */
    public static <R extends Recipe<?>> Comparator<RecipeHolder<R>> order() {
        return Comparator.comparing(recipe -> of(recipe.value()).isEmpty());
    }

    public static boolean areMet(Recipe<?> recipe, Level level, @Nullable BlockPos pos) {
        return of(recipe).areMet(level, pos);
    }

    /** Without a position, recipes that need a certain biome or height don't work. */
    public boolean areMet(Level level, @Nullable BlockPos pos) {
        if (!dimensions.isEmpty() && !dimensions.contains(level.dimension()))
            return false;
        if (!weather.isEmpty() && weather.stream().noneMatch(wanted -> wanted.isNow(level)))
            return false;
        if (!hasHeight() && biomes.isEmpty())
            return true;
        return pos != null && minY.map(min -> pos.getY() >= min).orElse(true)
                && maxY.map(max -> pos.getY() <= max).orElse(true)
                && biomes.map(set -> set.contains(level.getBiome(pos))).orElse(true);
    }

    public boolean isEmpty() {
        return equals(NONE);
    }

    public boolean hasHeight() {
        return minY.isPresent() || maxY.isPresent();
    }

    private DataResult<Conditions> validate() {
        if (biomes.filter(RecipeSets::isEmptyList).isPresent())
            return DataResult.error(() -> "Recipe has an empty list of biomes.");
        if (minY.isPresent() && maxY.isPresent() && minY.get() > maxY.get())
            return DataResult.error(() -> "The min_y " + minY.get() + " is above the max_y " + maxY.get() + ".");
        return DataResult.success(this);
    }
}
