package com.lincstoel.creativecrafting.recipe;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Turns a {@code block}, given as an id, tag or list, into either a {@code result_block} in its place or the items in
 * {@code results}. Can have {@link Conditions}.
 */
public record BlockChange(HolderSet<Block> blocks, Optional<Block> resultBlock, List<ProcessingOutput> results,
        Conditions conditions) {
    private static final int MAX_RESULTS = 9;

    public static final MapCodec<BlockChange> CODEC = RecordCodecBuilder.<BlockChange>mapCodec(instance ->
            instance.group(
                    RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("block").forGetter(BlockChange::blocks),
                    BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("result_block")
                            .forGetter(BlockChange::resultBlock),
                    ProcessingOutput.CODEC_NEW.listOf().optionalFieldOf("results", List.of())
                            .forGetter(BlockChange::results),
                    Conditions.CODEC.forGetter(BlockChange::conditions)
            ).apply(instance, BlockChange::new)
    ).validate(BlockChange::validate);
    public static final StreamCodec<RegistryFriendlyByteBuf, BlockChange> STREAM_CODEC = StreamCodec.composite(
            RecipeSets.streamCodec(Registries.BLOCK), BlockChange::blocks,
            ByteBufCodecs.optional(ByteBufCodecs.registry(Registries.BLOCK)), BlockChange::resultBlock,
            ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), BlockChange::results,
            Conditions.STREAM_CODEC, BlockChange::conditions,
            BlockChange::new);

    private DataResult<BlockChange> validate() {
        // What is in a tag isn't known yet while recipes are loading.
        List<Holder<Block>> known = blocks.unwrap().right().orElse(List.of());
        if (RecipeSets.isEmptyList(blocks))
            return DataResult.error(() -> "Recipe has no block input.");
        if (known.stream().anyMatch(block -> block.value().defaultBlockState().isAir()))
            return DataResult.error(() -> "Air can't be transformed.");
        if (resultBlock.isPresent() != results.isEmpty())
            return DataResult.error(() -> "Recipe needs either a result_block or results.");
        if (resultBlock.isPresent() && resultBlock.get().defaultBlockState().isAir())
            return DataResult.error(() -> "The result_block can't be air.");
        if (results.size() > MAX_RESULTS)
            return DataResult.error(() -> "Recipe has more than " + MAX_RESULTS + " item outputs.");
        return DataResult.success(this);
    }

    /** {@code prepare} gets the items that come out: results, and what was in the block. */
    void apply(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemEntity> prepare) {
        // Keeps what they have in common, such as the direction of logs and stairs.
        BlockState result = resultBlock.map(block -> block.withPropertiesOf(state))
                .orElseGet(Blocks.AIR::defaultBlockState);
        if (state.hasBlockEntity() && !result.is(state.getBlock()))
            replaceWithContents(level, pos, result, prepare);
        else
            level.setBlock(pos, result, Block.UPDATE_ALL);
        ItemCombining.roll(results, 1, level.random)
                .forEach(item -> ItemCombining.drop(level, pos.getCenter(), item, prepare));
    }

    private static void replaceWithContents(ServerLevel level, BlockPos pos, BlockState result,
            Consumer<ItemEntity> prepare) {
        // Taken out first, as shulker boxes don't drop them when they are replaced.
        List<ItemStack> contents = new ArrayList<>();
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.removeItemNoUpdate(slot);
                if (!stack.isEmpty())
                    contents.add(stack);
            }
        }
        // Others, such as lecterns, drop what they have on their own.
        AABB around = new AABB(pos).inflate(1);
        Set<ItemEntity> before = new HashSet<>(level.getEntitiesOfClass(ItemEntity.class, around));
        level.setBlock(pos, result, Block.UPDATE_ALL);
        level.getEntitiesOfClass(ItemEntity.class, around, item -> !before.contains(item)).forEach(prepare);
        contents.forEach(stack -> ItemCombining.drop(level, pos.getCenter(), stack, prepare));
    }
}
