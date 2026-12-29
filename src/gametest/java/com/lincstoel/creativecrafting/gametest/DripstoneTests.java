package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Uses the recipes in src/gametest/resources: flint becomes clay below dripping water in 2 seconds. */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DripstoneTests {
    private static final String EMPTY = "empty";
    private static final BlockPos MIDDLE = new BlockPos(4, 1, 2);
    private static final BlockPos STALACTITE = MIDDLE.above(2);
    private static final int DONE = 70;

    private DripstoneTests() {}

    @GameTest(template = EMPTY)
    public static void transformsUnderWater(GameTestHelper helper) {
        drip(helper, Blocks.WATER);
        InWorld.addItem(helper, MIDDLE, Items.FLINT, 5);
        helper.runAfterDelay(25, () -> InWorld.assertItems(helper, Items.FLINT, 5));
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.CLAY_BALL, 5);
            InWorld.assertItems(helper, Items.FLINT, 0);
            helper.assertFalse(InWorld.only(helper, EntityType.ITEM).isNoGravity(), "levitates");
            helper.succeed();
        });
    }

    /** That recipe has no time of its own, so it takes 2 minutes. */
    @GameTest(template = EMPTY)
    public static void fluidMatters(GameTestHelper helper) {
        drip(helper, Blocks.LAVA);
        InWorld.addItem(helper, MIDDLE, Items.FLINT, 1);
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.FLINT, 1);
            CreativeCraftingConfig.DRIPSTONE_DEFAULT_TIME.set(20);
        });
        helper.runAfterDelay(DONE + 15, () -> {
            CreativeCraftingConfig.DRIPSTONE_DEFAULT_TIME.set(2400);
            InWorld.assertItems(helper, Items.MAGMA_CREAM, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void dryDripstoneDoesNothing(GameTestHelper helper) {
        drip(helper, Blocks.STONE);
        InWorld.addItem(helper, MIDDLE, Items.FLINT, 1);
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.FLINT, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String recipe = "'type': 'creative_crafting:dripstone_transformation', 'ingredients': [{'item': 'stick'}],"
                + "'results': [{'id': 'paper'}]";
        InWorld.assertSurvivesNetwork(helper, recipe + ", 'fluid': 'water'");
        InWorld.assertSurvivesNetwork(helper, recipe + ", 'fluid': ['water', 'lava'], 'processing_time': 10");
        InWorld.assertInvalid(helper, recipe, "no fluid");
        InWorld.assertInvalid(helper, recipe + ", 'fluid': 'create:honey'", "a fluid that doesn't drip");
        helper.succeed();
    }

    /** Contained, so that nothing flows into the test. */
    private static void drip(GameTestHelper helper, Block above) {
        InWorld.floor(helper);
        BlockPos source = STALACTITE.above(2);
        for (Direction side : Direction.Plane.HORIZONTAL)
            helper.setBlock(source.relative(side), Blocks.STONE);
        helper.setBlock(STALACTITE.above(), Blocks.DRIPSTONE_BLOCK);
        helper.setBlock(source, above);
        helper.setBlock(STALACTITE, Blocks.POINTED_DRIPSTONE.defaultBlockState()
                .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN));
    }
}
