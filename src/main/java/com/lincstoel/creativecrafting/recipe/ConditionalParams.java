package com.lincstoel.creativecrafting.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.function.Function;
import java.util.function.Supplier;

/** What Create's recipes consist of, plus {@link Conditions}. For all of the mod's recipes that take items. */
public class ConditionalParams extends ProcessingRecipeParams {
    public static final MapCodec<ProcessingRecipeParams> CODEC =
            conditional(ConditionalParams::new).xmap(params -> params, params -> (ConditionalParams) params);
    public static final StreamCodec<RegistryFriendlyByteBuf, ProcessingRecipeParams> STREAM_CODEC =
            streamCodec(ConditionalParams::new);

    private Conditions conditions = Conditions.NONE;

    protected ConditionalParams() {}

    protected static <P extends ConditionalParams> MapCodec<P> conditional(Supplier<P> factory) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                codec(factory).forGetter(Function.identity()),
                Conditions.CODEC.forGetter(ConditionalParams::conditions)
        ).apply(instance, (params, conditions) -> {
            ((ConditionalParams) params).conditions = conditions;
            return params;
        }));
    }

    /** For recipes that have nothing else. */
    public static <R extends StandardProcessingRecipe<?>> RecipeSerializer<R> serializer(
            StandardProcessingRecipe.Factory<R> factory) {
        return new CodecSerializer<>(ProcessingRecipe.codec(factory, CODEC),
                ProcessingRecipe.streamCodec(factory, STREAM_CODEC));
    }

    public Conditions conditions() {
        return conditions;
    }

    @Override
    protected void encode(RegistryFriendlyByteBuf buffer) {
        super.encode(buffer);
        Conditions.STREAM_CODEC.encode(buffer, conditions);
    }

    @Override
    protected void decode(RegistryFriendlyByteBuf buffer) {
        super.decode(buffer);
        conditions = Conditions.STREAM_CODEC.decode(buffer);
    }
}
