package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.Conditions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Applies {@link BlockLunarRecipe}s to blocks that have nothing above them. Like copper that oxidizes, they don't keep
 * track of time, but each has a chance to change at any moment that makes it take as long as the recipe says on average.
 */
public final class BlockLunarTransformation {
    private static final int COLUMNS = 16 * 16;

    private BlockLunarTransformation() {}

    /** Called every tick for chunks near players. */
    public static void tickChunk(ServerLevel level, LevelChunk chunk) {
        if (!CreativeCraftingConfig.BLOCK_LUNAR_TRANSFORMATION.isEnabled()
                || !LunarTransformationRecipe.isMoonOut(level))
            return;
        List<BlockLunarRecipe> recipes = BlockLunarRecipe.all(level);
        if (recipes.isEmpty())
            return;
        // Looks at only as many blocks as the quickest recipe needs.
        int quickest = recipes.stream().mapToInt(BlockLunarRecipe::time).min().orElseThrow();
        int columns = Mth.clamp(Mth.positiveCeilDiv(COLUMNS, quickest), 1, COLUMNS);
        for (int i = 0; i < columns; i++) {
            int x = chunk.getPos().getBlockX(level.random.nextInt(16));
            int z = chunk.getPos().getBlockZ(level.random.nextInt(16));
            BlockPos pos = new BlockPos(x, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
            BlockState state = chunk.getBlockState(pos);
            if (state.isAir() || !CreativeCraftingConfig.BLOCK_LUNAR_TRANSFORMATION.allows(state.getBlockHolder()))
                continue;
            for (BlockLunarRecipe recipe : recipes) {
                if (!state.is(recipe.blocks()) || !Conditions.areMet(recipe, level, pos))
                    continue;
                if (level.random.nextFloat() * columns * recipe.time() < COLUMNS
                        && recipe.apply(level, pos, state, item -> {}))
                    level.sendParticles(ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 8,
                            .3, .1, .3, .02);
                break;
            }
        }
    }
}
