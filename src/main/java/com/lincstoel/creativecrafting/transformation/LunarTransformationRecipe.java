package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * For items that are left out at night in a certain {@code phase} of the moon, or one of several.
 */
public final class LunarTransformationRecipe extends TimedTransformationRecipe {
    static final Codec<List<MoonPhase>> PHASES_CODEC =
            Conditions.oneOrMore(MoonPhase.CODEC);

    private final List<MoonPhase> phases;

    public LunarTransformationRecipe(ProcessingRecipeParams params, List<MoonPhase> phases, boolean levitates) {
        super(AllCreativeCraftingRecipes.LUNAR_TRANSFORMATION, params, levitates);
        this.phases = phases;
    }

    public List<MoonPhase> phases() {
        return phases;
    }

    @Override
    protected ModConfigSpec.IntValue defaultTime() {
        return CreativeCraftingConfig.LUNAR_DEFAULT_TIME;
    }

    /** Whether the moon shines there now, in the right phase. */
    @Override
    public boolean worksAt(Level level, BlockPos pos) {
        return isMoonOut(level) && phases.contains(MoonPhase.of(level)) && level.isLoaded(pos) && level.canSeeSky(pos);
    }

    /** Rain hides the moon. Dimensions where it is always night don't have one that moves. */
    static boolean isMoonOut(Level level) {
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime() && level.isNight()
                && !level.isRaining();
    }

    public static final class Serializer implements RecipeSerializer<LunarTransformationRecipe> {
        private static final MapCodec<LunarTransformationRecipe> CODEC =
                RecordCodecBuilder.<LunarTransformationRecipe>mapCodec(instance -> instance.group(
                        ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                        PHASES_CODEC.fieldOf("phase").forGetter(LunarTransformationRecipe::phases),
                        LEVITATE_CODEC.forGetter(TransformationRecipe::levitates)
                ).apply(instance, LunarTransformationRecipe::new)
        ).validate(TransformationRecipe::validated);
        private static final StreamCodec<RegistryFriendlyByteBuf, LunarTransformationRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                        MoonPhase.STREAM_CODEC.apply(ByteBufCodecs.list()), LunarTransformationRecipe::phases,
                        ByteBufCodecs.BOOL, TransformationRecipe::levitates,
                        LunarTransformationRecipe::new);

        @Override
        public MapCodec<LunarTransformationRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, LunarTransformationRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
