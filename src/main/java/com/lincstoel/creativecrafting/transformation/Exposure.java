package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.theme.Color;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** On items that have been out in the sun: for how many ticks, out of the {@code time} it takes. Shown as a bar. */
public record Exposure(int ticks, int time) {
    public static final Codec<Exposure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("ticks").forGetter(Exposure::ticks),
            ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(Exposure::time)
    ).apply(instance, Exposure::new));
    public static final StreamCodec<ByteBuf, Exposure> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Exposure::ticks,
            ByteBufCodecs.VAR_INT, Exposure::time,
            Exposure::new);

    public static final int BAR_WIDTH = 13;
    private static final int BAR_START = 0xFFB5541C;
    private static final int BAR_END = 0xFFFFE066;

    @Nullable
    public static Exposure of(ItemStack stack) {
        return stack.get(AllCreativeCraftingItems.EXPOSURE);
    }

    public float progress() {
        return Math.min(1, (float) ticks / time);
    }

    public int barWidth() {
        return Math.round(progress() * BAR_WIDTH);
    }

    public int barColor() {
        return Color.mixColors(BAR_START, BAR_END, progress());
    }
}
