package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.CodecSerializer;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Optional;

/**
 * For items that are left out in the sun. Can be limited to a part of the day with {@code min_time} and {@code max_time},
 * as in {@code /time set}: 0 is sunrise and 6000 is noon.
 */
public final class SolarTransformationRecipe extends TimedTransformationRecipe {
    public static final int DAY_LENGTH = 24000;
    private static final Codec<Integer> TIME_CODEC = Codec.intRange(0, DAY_LENGTH - 1);

    public static final RecipeSerializer<SolarTransformationRecipe> SERIALIZER = new CodecSerializer<>(
            RecordCodecBuilder.<SolarTransformationRecipe>mapCodec(instance -> instance.group(
                    ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                    TIME_CODEC.optionalFieldOf("min_time").forGetter(SolarTransformationRecipe::minTime),
                    TIME_CODEC.optionalFieldOf("max_time").forGetter(SolarTransformationRecipe::maxTime),
                    LEVITATE_CODEC.forGetter(TransformationRecipe::levitates)
            ).apply(instance, SolarTransformationRecipe::new)).validate(TransformationRecipe::validated),
            StreamCodec.composite(
                    ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                    ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), SolarTransformationRecipe::minTime,
                    ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), SolarTransformationRecipe::maxTime,
                    ByteBufCodecs.BOOL, TransformationRecipe::levitates,
                    SolarTransformationRecipe::new));

    private final Optional<Integer> minTime;
    private final Optional<Integer> maxTime;

    public SolarTransformationRecipe(ProcessingRecipeParams params, Optional<Integer> minTime,
            Optional<Integer> maxTime, boolean levitates) {
        super(AllCreativeCraftingRecipes.SOLAR_TRANSFORMATION, params, levitates);
        this.minTime = minTime;
        this.maxTime = maxTime;
    }

    public Optional<Integer> minTime() {
        return minTime;
    }

    public Optional<Integer> maxTime() {
        return maxTime;
    }

    @Override
    protected ModConfigSpec.IntValue defaultTime() {
        return CreativeCraftingConfig.SOLAR_DEFAULT_TIME;
    }

    @Override
    public boolean worksAt(Level level, BlockPos pos) {
        return isSunOut(level) && isInTime(level.getDayTime()) && level.isLoaded(pos) && level.canSeeSky(pos);
    }

    /** If it starts later than it ends, it goes on over midnight. */
    boolean isInTime(long dayTime) {
        long time = Math.floorMod(dayTime, DAY_LENGTH);
        int min = minTime.orElse(0);
        int max = maxTime.orElse(DAY_LENGTH - 1);
        return min <= max ? time >= min && time <= max : time >= min || time <= max;
    }

    /** Rain hides the sun. Dimensions where it is always day don't have one that moves. */
    static boolean isSunOut(Level level) {
        return level.dimensionType().hasSkyLight() && level.isDay() && !level.isRaining();
    }
}
