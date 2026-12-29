package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.transformation.BlockLunarTransformation;
import com.lincstoel.creativecrafting.transformation.MoonPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Uses the recipes in src/gametest/resources, which take 2 seconds: paper becomes maps under a full moon, and books that
 * don't levitate under a new moon. Under a full moon, diorite also becomes calcite and villagers evokers. All tests share the world's time, so each phase has a batch.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LunarTests {
    private static final String EMPTY = "empty";
    private static final String FULL_MOON = "fullMoon";
    private static final String NEW_MOON = "newMoon";
    private static final String DAY = "lunarDay";
    private static final BlockPos MIDDLE = new BlockPos(4, 1, 2);
    private static final int MIDNIGHT = 18000;
    /** When items are put down, once the sky has caught up, and by when they have long been transformed. */
    private static final int START = 10;
    private static final int DONE = START + 70;

    private static long timeBefore;

    private LunarTests() {}

    @BeforeBatch(batch = FULL_MOON)
    public static void setFullMoon(ServerLevel level) {
        setTime(level, MIDNIGHT);
    }

    @BeforeBatch(batch = NEW_MOON)
    public static void setNewMoon(ServerLevel level) {
        setTime(level, MoonPhase.NEW_MOON.ordinal() * 24000 + MIDNIGHT);
    }

    @BeforeBatch(batch = DAY)
    public static void setDay(ServerLevel level) {
        setTime(level, 6000);
    }

    private static void setTime(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        level.setDayTime(time);
    }

    @AfterBatch(batch = FULL_MOON)
    public static void resetFullMoon(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @AfterBatch(batch = NEW_MOON)
    public static void resetNewMoon(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @AfterBatch(batch = DAY)
    public static void resetDay(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @GameTest(template = EMPTY, batch = FULL_MOON)
    public static void transformsUnderFullMoon(GameTestHelper helper) {
        openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.PAPER, 5));
        helper.runAfterDelay(START + 25, () -> InWorld.assertItems(helper, Items.PAPER, 5));
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.MAP, 5);
            InWorld.assertItems(helper, Items.PAPER, 0);
            helper.assertTrue(InWorld.only(helper, EntityType.ITEM).isNoGravity(), "doesn't levitate");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = FULL_MOON)
    public static void needsOpenSky(GameTestHelper helper) {
        openSky(helper);
        helper.setBlock(MIDDLE.above(3), Blocks.STONE);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.PAPER, 1));
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.PAPER, 1);
            helper.succeed();
        });
    }

    /** One that has been out for longer would otherwise take the other with it. */
    @GameTest(template = EMPTY, batch = FULL_MOON)
    public static void differentProgressDoesNotMerge(GameTestHelper helper) {
        openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.PAPER, 1));
        helper.runAfterDelay(START + 25, () -> InWorld.addItem(helper, MIDDLE, Items.PAPER, 2));
        helper.runAfterDelay(START + 55, () -> {
            InWorld.assertItems(helper, Items.MAP, 1);
            InWorld.assertItems(helper, Items.PAPER, 2);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = FULL_MOON)
    public static void doesNotDespawnMeanwhile(GameTestHelper helper) {
        openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.PRISMARINE, 1));
        ItemEntity[] out = new ItemEntity[1];
        helper.runAfterDelay(START + 20, () -> {
            out[0] = InWorld.only(helper, EntityType.ITEM);
            out[0].lifespan = out[0].getAge() + 5;
        });
        helper.runAfterDelay(DONE, () -> {
            helper.assertTrue(out[0].isAlive(), "despawned");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = NEW_MOON)
    public static void phaseMatters(GameTestHelper helper) {
        openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.PAPER, 1));
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.BOOK, 1);
            helper.assertFalse(InWorld.only(helper, EntityType.ITEM).isNoGravity(), "levitates");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = DAY)
    public static void needsNight(GameTestHelper helper) {
        openSky(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, MIDDLE, Items.PAPER, 1));
        helper.runAfterDelay(DONE, () -> {
            InWorld.assertItems(helper, Items.PAPER, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String recipe = "'type': 'creative_crafting:lunar_transformation', 'ingredients': [{'item': 'stick'}],"
                + "'results': [{'id': 'paper'}]";
        for (String phase : new String[] {"'full_moon'", "['new_moon', 'first_quarter']"}) {
            InWorld.assertSurvivesNetwork(helper, recipe + ", 'phase': " + phase);
            InWorld.assertSurvivesNetwork(helper,
                    recipe + ", 'processing_time': 100, 'levitate': false, 'phase': " + phase);
        }
        InWorld.assertInvalid(helper, recipe, "no phase");
        InWorld.assertInvalid(helper, recipe + ", 'phase': 'blue_moon'", "an unknown phase");
        InWorld.assertInvalid(helper, recipe + ", 'phase': []", "an empty list");
        InWorld.assertInvalid(helper, recipe + ", 'phase': 'new_moon', 'processing_time': -1", "a negative time");
        helper.succeed();
    }

    /** The test's barrier roof can be in the way. */
    static void openSky(GameTestHelper helper) {
        InWorld.floor(helper);
        BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 14, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
    }

    @GameTest(template = EMPTY, batch = FULL_MOON)
    public static void transformsBlocks(GameTestHelper helper) {
        openSky(helper);
        BlockPos covered = MIDDLE.east();
        helper.setBlock(MIDDLE, Blocks.DIORITE);
        helper.setBlock(MIDDLE.west(), Blocks.POLISHED_DIORITE);
        helper.setBlock(covered, Blocks.DIORITE);
        helper.setBlock(covered.above(), Blocks.GLASS);
        helper.runAfterDelay(START, () -> {
            // The server only does this near players.
            for (BlockPos pos : List.of(MIDDLE, MIDDLE.west(), covered)) {
                LevelChunk chunk = helper.getLevel().getChunkAt(helper.absolutePos(pos));
                for (int i = 0; i < 300; i++)
                    BlockLunarTransformation.tickChunk(helper.getLevel(), chunk);
            }
            helper.assertBlockPresent(Blocks.CALCITE, MIDDLE);
            helper.assertBlockPresent(Blocks.AIR, MIDDLE.west());
            helper.assertBlockPresent(Blocks.DIORITE, covered);
            InWorld.assertItems(helper, Items.SUGAR, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = FULL_MOON)
    public static void transformsMobs(GameTestHelper helper) {
        openSky(helper);
        helper.runAfterDelay(START, () -> helper.spawnWithNoFreeWill(EntityType.VILLAGER, MIDDLE)
                .setCustomName(Component.literal("Edgar")));
        helper.runAfterDelay(START + 25, () -> InWorld.only(helper, EntityType.VILLAGER));
        helper.runAfterDelay(DONE, () -> {
            Mob evoker = InWorld.only(helper, EntityType.EVOKER);
            helper.assertTrue(evoker.getName().getString().equals("Edgar"), "is called " + evoker.getName());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = FULL_MOON)
    public static void mobsNeedOpenSky(GameTestHelper helper) {
        openSky(helper);
        helper.setBlock(MIDDLE.above(4), Blocks.STONE);
        helper.runAfterDelay(START, () -> helper.spawnWithNoFreeWill(EntityType.VILLAGER, MIDDLE));
        helper.runAfterDelay(DONE, () -> {
            InWorld.only(helper, EntityType.VILLAGER);
            helper.succeed();
        });
    }
}
