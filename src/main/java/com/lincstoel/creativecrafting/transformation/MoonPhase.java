package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.CreativeCrafting;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** In the order that they follow each other, starting with the first night of a world. */
public enum MoonPhase implements StringRepresentable {
    FULL_MOON, WANING_GIBBOUS, THIRD_QUARTER, WANING_CRESCENT, NEW_MOON, WAXING_CRESCENT, FIRST_QUARTER, WAXING_GIBBOUS;

    public static final EnumCodec<MoonPhase> CODEC = StringRepresentable.fromEnum(MoonPhase::values);
    public static final StreamCodec<ByteBuf, MoonPhase> STREAM_CODEC =
            ByteBufCodecs.idMapper(id -> values()[id], MoonPhase::ordinal);

    public static MoonPhase of(Level level) {
        return values()[level.getMoonPhase()];
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component getName() {
        return Component.translatable(CreativeCrafting.MOD_ID + ".moon_phase." + getSerializedName());
    }
}
