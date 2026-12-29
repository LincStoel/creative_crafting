package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.transformation.Exposure;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Uses the recipes in src/gametest/resources: saplings become dead bushes in 3 seconds, and dandelions dye, of another
 * color in the morning than in the evening. All tests share the world's time, so there is a batch for each.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SolarTests {
    private static final String EMPTY = "empty";
    private static final String MORNING = "solarMorning";
    private static final String NOON = "solarNoon";
    private static final BlockPos MIDDLE = new BlockPos(4, 1, 2);
    private static final int START = 10;
    private static final int DONE = START + 90;

    private static long timeBefore;

    private SolarTests() {}

    @BeforeBatch(batch = MORNING)
    public static void setMorning(ServerLevel level) {
        timeBefore = level.getDayTime();
        level.setDayTime(2000);
    }

    @AfterBatch(batch = MORNING)
    public static void resetMorning(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @BeforeBatch(batch = NOON)
    public static void setNoon(ServerLevel level) {
        timeBefore = level.getDayTime();
        level.setDayTime(6000);
    }

    @AfterBatch(batch = NOON)
    public static void resetNoon(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @GameTest(template = EMPTY, batch = NOON, timeoutTicks = 150)
    public static void showsProgress(GameTestHelper helper) {
        LunarTests.openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.OAK_SAPLING, 5));
        helper.runAfterDelay(START + 35, () -> {
            ItemStack stack = InWorld.only(helper, EntityType.ITEM).getItem();
            Exposure exposure = Exposure.of(stack);
            helper.assertTrue(exposure != null && exposure.time() == 60 && exposure.ticks() >= 20
                    && exposure.ticks() <= 40, "got " + exposure);
            helper.assertTrue(stack.isBarVisible() && stack.getBarWidth() == exposure.barWidth()
                    && stack.getBarWidth() > 0 && stack.getBarWidth() < Exposure.BAR_WIDTH, "no bar");
        });
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.DEAD_BUSH, 5);
            InWorld.assertItems(helper, Items.OAK_SAPLING, 0);
            ItemEntity result = InWorld.only(helper, EntityType.ITEM);
            helper.assertTrue(result.isNoGravity(), "doesn't levitate");
            helper.assertTrue(Exposure.of(result.getItem()) == null, "the result has a bar");
            helper.succeed();
        });
    }

    /** As when it is picked up and dropped again. */
    @GameTest(template = EMPTY, batch = NOON)
    public static void stackKeepsProgress(GameTestHelper helper) {
        LunarTests.openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.OAK_SAPLING, 1).getItem()
                .set(AllCreativeCraftingItems.EXPOSURE, new Exposure(50, 60)));
        helper.runAfterDelay(START + 20, () -> {
            InWorld.assertItems(helper, Items.DEAD_BUSH, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = NOON, timeoutTicks = 150)
    public static void needsOpenSky(GameTestHelper helper) {
        LunarTests.openSky(helper);
        helper.setBlock(MIDDLE.above(3), Blocks.STONE);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.OAK_SAPLING, 1));
        helper.runAfterDelay(DONE, () -> {
            ItemStack stack = InWorld.only(helper, EntityType.ITEM).getItem();
            helper.assertTrue(stack.is(Items.OAK_SAPLING) && !stack.isBarVisible(), "got " + stack);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = MORNING, timeoutTicks = 150)
    public static void timeOfDayMatters(GameTestHelper helper) {
        LunarTests.openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.DANDELION, 1));
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.YELLOW_DYE, 1);
            helper.assertFalse(InWorld.only(helper, EntityType.ITEM).isNoGravity(), "levitates");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = NOON, timeoutTicks = 150)
    public static void waitsForItsTime(GameTestHelper helper) {
        LunarTests.openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.DANDELION, 1));
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.DANDELION, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String recipe = "'type': 'creative_crafting:solar_transformation', 'ingredients': [{'item': 'stick'}],"
                + "'results': [{'id': 'paper'}]";
        for (String more : new String[] {"", ", 'min_time': 0", ", 'max_time': 23999",
                ", 'min_time': 12000, 'max_time': 1000, 'levitate': false, 'processing_time': 5"})
            InWorld.assertSurvivesNetwork(helper, recipe + more);
        InWorld.assertInvalid(helper, recipe + ", 'min_time': -1", "a negative time of day");
        InWorld.assertInvalid(helper, recipe + ", 'max_time': 24000", "a time after the end of the day");
        InWorld.assertInvalid(helper, recipe + ", 'processing_time': -1", "a negative time");
        helper.succeed();
    }
}
