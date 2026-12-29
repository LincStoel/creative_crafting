package com.lincstoel.creativecrafting.resonance;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.recipe.RecipeSets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllBlocks;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * What a recipe has to hear: the optional {@code source}, a block id, tag or list, and the optional {@code note}, as on a
 * note block, from 0 to 24. Things without a pitch, such as bells, only work for recipes without a note.
 */
public record Tone(Optional<HolderSet<Block>> source, Optional<Integer> note) {
    public static final int MAX_NOTE = 24;
    /** Of the notes on a note block, starting with 0. */
    private static final String[] NAMES = {"F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", "F"};
    private static final int MILLIS_PER_BLOCK = 2000;

    public static final MapCodec<Tone> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            RegistryCodecs.homogeneousList(Registries.BLOCK).optionalFieldOf("source").forGetter(Tone::source),
            Codec.intRange(0, MAX_NOTE).optionalFieldOf("note").forGetter(Tone::note)
    ).apply(instance, Tone::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Tone> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(RecipeSets.streamCodec(Registries.BLOCK)), Tone::source,
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), Tone::note,
            Tone::new);

    /** The ones that ask for more first. */
    static final Comparator<Tone> ORDER = Comparator.<Tone, Boolean>comparing(tone -> tone.note.isEmpty())
            .thenComparing(tone -> tone.source.isEmpty());

    boolean matches(BlockState played, OptionalInt playedNote) {
        return source.map(played::is).orElse(true)
                && note.map(wanted -> playedNote.isPresent() && playedNote.getAsInt() == wanted).orElse(true);
    }

    /** Empty if it is any. */
    public List<Block> blocks() {
        return source.map(blocks -> blocks.stream().map(Holder::value).toList()).orElse(List.of());
    }

    /** What works, with some examples if it is any. */
    public List<Block> blocksOrExamples() {
        List<Block> blocks = blocks();
        if (!blocks.isEmpty())
            return blocks;
        Block whistle = AllBlocks.STEAM_WHISTLE.get();
        return note.isPresent() ? List.of(Blocks.NOTE_BLOCK, whistle)
                : List.of(Blocks.NOTE_BLOCK, Blocks.BELL, whistle, AllBlocks.PECULIAR_BELL.get());
    }

    /** One of those after the other. */
    public Block shown() {
        List<Block> blocks = blocksOrExamples();
        return blocks.get((int) (Util.getMillis() / MILLIS_PER_BLOCK % blocks.size()));
    }

    /** What to do, with the block that is {@link #shown()} now. */
    public Component description() {
        if (blocks().isEmpty())
            return note.map(note -> text("note", name(note))).orElseGet(() -> text("any"));
        Component block = shown().getName();
        return note.map(note -> text("source_note", block, name(note))).orElseGet(() -> text("source", block));
    }

    private static String name(int note) {
        return note + " (" + NAMES[note % NAMES.length] + ")";
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.resonance." + key, args);
    }

    boolean isEmptyList() {
        return source.filter(RecipeSets::isEmptyList).isPresent();
    }
}
