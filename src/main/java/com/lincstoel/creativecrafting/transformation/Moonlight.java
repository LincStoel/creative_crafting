package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Optional;

/**
 * What recipes for blocks and mobs that are out at night have: the {@code phase} of the moon, or several, and an optional
 * {@code processing_time}, in ticks. The same as in {@link LunarTransformationRecipe}.
 */
public record Moonlight(List<MoonPhase> phases, Optional<Integer> time) {
    public static final MapCodec<Moonlight> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LunarTransformationRecipe.PHASES_CODEC.fieldOf("phase").forGetter(Moonlight::phases),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("processing_time").forGetter(Moonlight::time)
    ).apply(instance, Moonlight::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Moonlight> STREAM_CODEC = StreamCodec.composite(
            MoonPhase.STREAM_CODEC.apply(ByteBufCodecs.list()), Moonlight::phases,
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), Moonlight::time,
            Moonlight::new);

    public int timeOr(ModConfigSpec.IntValue defaultTime) {
        return time.orElseGet(() -> CreativeCraftingConfig.getOrDefault(defaultTime));
    }

    /** Whether the moon is out in the right phase. */
    boolean isOut(Level level) {
        return LunarTransformationRecipe.isMoonOut(level) && phases.contains(MoonPhase.of(level));
    }
}
