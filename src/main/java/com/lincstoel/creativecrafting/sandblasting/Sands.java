package com.lincstoel.creativecrafting.sandblasting;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * The blocks that fans sandblast with, and can blow through for that: everything tagged as sand that the config allows. None if
 * sandblasting is off.
 */
public final class Sands {
    public static final TagKey<Block> TAG =
            TagKey.create(Registries.BLOCK, CreativeCrafting.rl("fan_processing_catalysts/sandblasting"));

    private Sands() {}

    public static boolean contains(BlockState state) {
        return CreativeCraftingConfig.SANDBLASTING.isEnabled() && state.is(TAG)
                && CreativeCraftingConfig.SANDS.allows(state.getBlockHolder());
    }

    public static List<Block> all() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> contains(block.defaultBlockState())).toList();
    }
}
