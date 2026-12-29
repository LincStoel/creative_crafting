package com.lincstoel.creativecrafting.recipe;

import com.lincstoel.creativecrafting.CreativeCrafting;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** What a recipe can ask for. A thunderstorm is also rain, as it is to vanilla. */
public enum Weather implements StringRepresentable {
    CLEAR, RAIN, THUNDER;

    public static final EnumCodec<Weather> CODEC = StringRepresentable.fromEnum(Weather::values);
    public static final StreamCodec<ByteBuf, Weather> STREAM_CODEC =
            ByteBufCodecs.idMapper(id -> values()[id], Weather::ordinal);

    boolean isNow(Level level) {
        return switch (this) {
            case CLEAR -> !level.isRaining();
            case RAIN -> level.isRaining();
            case THUNDER -> level.isRaining() && level.isThundering();
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component getName() {
        return Component.translatable(CreativeCrafting.MOD_ID + ".weather." + getSerializedName());
    }
}
