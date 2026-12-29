package com.lincstoel.creativecrafting.crystallization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/** What a seed crystal is growing into, and for how many ticks it has grown out of the {@code time} it takes. */
public record SeedGrowth(ResourceLocation recipe, int grown, int time) {
    public static final Codec<SeedGrowth> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("recipe").forGetter(SeedGrowth::recipe),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("grown", 0).forGetter(SeedGrowth::grown),
            ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(SeedGrowth::time)
    ).apply(instance, SeedGrowth::new));
    public static final StreamCodec<ByteBuf, SeedGrowth> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, SeedGrowth::recipe,
            ByteBufCodecs.VAR_INT, SeedGrowth::grown,
            ByteBufCodecs.VAR_INT, SeedGrowth::time,
            SeedGrowth::new);

    /** After another tick. Takes the time from the recipe, which may have changed since the seed was made. */
    SeedGrowth grow(int time) {
        return new SeedGrowth(recipe, grown + 1, time);
    }

    boolean isDone() {
        return grown >= time;
    }

    public float progress() {
        return Math.min(1, (float) grown / time);
    }

    int ticksLeft() {
        return Math.max(0, time - grown);
    }
}
