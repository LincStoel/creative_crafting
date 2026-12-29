package com.lincstoel.creativecrafting.gametest;

import com.google.gson.JsonParser;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.transformation.VoidTransformationRecipe;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Uses the recipes in src/gametest/resources, which turn iron blocks into netherite scrap and 2 obsidian in the
 * Overworld, where GameTests run, and gold blocks into glowstone in the End.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VoidTransformationTests {
    private static final String EMPTY = "empty";
    private static final int TIMEOUT = 700;
    private static final BlockPos MIDDLE = new BlockPos(4, 1, 2);
    /** Long enough to shoot up, float to the top, and drop if it did. */
    private static final int SETTLED = 450;

    private VoidTransformationTests() {}

    /** Through a hole in the world. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void returnsToOriginAndStaysUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos hole = helper.absolutePos(MIDDLE);
        BlockPos.betweenClosed(hole.atY(level.getMinBuildHeight()), hole.above(20))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        Vec3 start = hole.getBottomCenter().add(0, 1.5, 0);
        add(level, start, Items.IRON_BLOCK, 3);
        boolean[] rose = new boolean[1];
        helper.onEachTick(() -> {
            for (ItemEntity item : items(helper))
                rose[0] |= item.isInvulnerable() && item.getDeltaMovement().y > 1;
        });
        helper.runAfterDelay(SETTLED, () -> {
            helper.assertTrue(rose[0], "didn't shoot up");
            assertAbove(helper, only(helper, Items.NETHERITE_SCRAP, 3), start, 1);
            assertAbove(helper, only(helper, Items.OBSIDIAN, 6), start, 1);
            helper.assertTrue(items(helper).size() == 2, "got " + items(helper));
            items(helper).forEach(Entity::discard);
            helper.succeed();
        });
    }

    /** Up through the ground, to the player rather than to where the item was. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void returnsToThrower(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(MIDDLE.below());
        BlockPos.betweenClosed(ground.above(), ground.above(30))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = ground.getBottomCenter().add(3, 6, 0);
        player.moveTo(feet);
        Vec3 start = new Vec3(feet.x - 3, level.getMinBuildHeight() - 5, feet.z);
        add(level, start, Items.IRON_BLOCK, 1).setThrower(player);
        helper.runAfterDelay(SETTLED, () -> {
            assertAbove(helper, only(helper, Items.NETHERITE_SCRAP, 1), new Vec3(start.x, feet.y, start.z), 1);
            items(helper).forEach(Entity::discard);
            helper.succeed();
        });
    }

    /** Rather than being teleported by it. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void returnsThroughPortal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(MIDDLE.below());
        BlockPos.betweenClosed(ground.above(), ground.above(30))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        // Without updates, which would break it, as it has no frame.
        BlockPos.betweenClosed(ground.above(), ground.above(4)).forEach(pos -> level.setBlock(pos,
                Blocks.NETHER_PORTAL.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = ground.getBottomCenter().add(3, 8, 0);
        player.moveTo(feet);
        Vec3 start = new Vec3(feet.x - 3, level.getMinBuildHeight() - 5, feet.z);
        add(level, start, Items.IRON_BLOCK, 1).setThrower(player);
        helper.runAfterDelay(SETTLED, () -> {
            assertAbove(helper, only(helper, Items.NETHERITE_SCRAP, 1), new Vec3(start.x, feet.y, start.z), 1);
            assertAbove(helper, only(helper, Items.OBSIDIAN, 2), new Vec3(start.x, feet.y, start.z), 1);
            items(helper).forEach(Entity::discard);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void needsRightDimension(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 start = helper.absolutePos(MIDDLE).getBottomCenter();
        ItemEntity item = add(level, new Vec3(start.x, level.getMinBuildHeight() - 5, start.z), Items.GOLD_BLOCK, 1);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(item.isRemoved() && items(helper).isEmpty(), "got " + items(helper));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void readsVoidRecipes(GameTestHelper helper) {
        String paper = "{'id': 'minecraft:paper'}";
        helper.assertTrue(parse(helper, paper, "").getOrThrow().dimensions().equals(List.of(Level.END)), "not in the End");
        helper.assertTrue(parse(helper, paper + "," + paper, ", 'dimension': 'minecraft:the_nether'").getOrThrow()
                .dimensions().equals(List.of(Level.NETHER)), "not in the Nether");
        helper.assertTrue(parse(helper, "", "").isError(), "no results were accepted");
        helper.succeed();
    }

    private static DataResult<VoidTransformationRecipe> parse(GameTestHelper helper, String results, String more) {
        String json = "{'type': 'creative_crafting:void_transformation', 'ingredients': [{'item': 'minecraft:stick'}], "
                + "'results': [" + results + "]" + more + "}";
        return Recipe.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(json.replace('\'', '"'))).map(VoidTransformationRecipe.class::cast);
    }

    /** At the top of the slow part of the way, which starts at this height. */
    private static void assertAbove(GameTestHelper helper, ItemEntity item, Vec3 start, double maxSide) {
        double up = item.getY() - start.y;
        helper.assertTrue(item.isNoGravity() && !item.isInvulnerable() && up > 3 && up < 5
                && Math.abs(item.getDeltaMovement().y) < .001
                && item.position().subtract(start).horizontalDistance() < maxSide,
                "is at " + item.position() + ", " + up + " blocks up");
    }

    private static ItemEntity only(GameTestHelper helper, Item expected, int count) {
        List<ItemEntity> items = items(helper).stream().filter(item -> item.getItem().is(expected)).toList();
        helper.assertTrue(items.size() == 1 && items.getFirst().getItem().getCount() == count,
                "got " + items(helper));
        return items.getFirst();
    }

    /** Also the ones above and below the test. */
    private static List<ItemEntity> items(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                bounds.setMinY(helper.getLevel().getMinBuildHeight() - 100).setMaxY(bounds.maxY + 40));
    }

    private static ItemEntity add(ServerLevel level, Vec3 pos, Item item, int count) {
        ItemEntity entity = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(item, count), 0, 0, 0);
        level.addFreshEntity(entity);
        return entity;
    }
}
