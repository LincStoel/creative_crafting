package com.lincstoel.creativecrafting.gametest;

import com.google.gson.JsonParser;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.transformation.TransformationRecipe;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Uses the recipes in src/gametest/resources, which turn quartz into amethyst shards, and those back into quartz, in both
 * beacon beams and portals. Charcoal becomes coal, which doesn't levitate, in beams, ferns and cobwebs, but diamonds in
 * small flowers. String becomes white wool, which does levitate, in cobwebs.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TransformationTests {
    private static final String EMPTY = "empty";
    private static final int TIMEOUT = 700;
    private static final BlockPos MIDDLE = new BlockPos(4, 1, 2);
    /** The beacon, or the bottom of a portal across the way of the items. */
    private static final BlockPos BEACON = MIDDLE;
    private static final BlockPos PORTAL = MIDDLE;
    private static final BlockPos EJECTOR = new BlockPos(1, 1, 2);
    /** How far up results can go, with some to spare. */
    private static final int SKY = 20;
    /** After the transformation: when it still rises, when it hovers, and when it has fallen back down. */
    private static final int RISING = 40;
    private static final int HOVERING = 170;
    private static final int STILL_HOVERING = 210;
    private static final int LANDED = 290;

    private TransformationTests() {}

    /** So fast that it is never inside of the beam at the end of a tick. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void transformsItemThatFliesThrough(GameTestHelper helper) {
        beacon(helper, true);
        keepsVelocity(helper, true, 5, 2, () -> throwQuartz(helper, 5));
    }

    /** Ejectors only spawn an entity at the end of the flight, on the other side of the beam. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void transformsItemLaunchedByEjector(GameTestHelper helper) {
        ejector(helper);
        beacon(helper, true);
        keepsVelocity(helper, true, 64, .2, () -> load(helper, 64));
    }

    /** Slowly enough to stay inside of the test. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void floatsUpAndDrops(GameTestHelper helper) {
        beacon(helper, true);
        Vec3 start = helper.absoluteVec(new Vec3(BEACON.getX() + .3, BEACON.getY() + 2.5, BEACON.getZ() + .5));
        transformsAndFloats(helper, start, () -> addQuartz(helper, start, 5, new Vec3(.02, -.3, 0)));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void needsActiveBeacon(GameTestHelper helper) {
        ejector(helper);
        beacon(helper, false);
        helper.runAfterDelay(170, () -> {
            throwQuartz(helper, 5);
            load(helper, 7);
        });
        helper.runAfterDelay(230, () -> {
            int quartz = items(helper).stream().map(ItemEntity::getItem)
                    .filter(stack -> stack.is(Items.QUARTZ)).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(quartz == 12 && items(helper).stream().noneMatch(ItemEntity::isNoGravity),
                    "got " + items(helper));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void portalTransformsItemThatFliesThrough(GameTestHelper helper) {
        portal(helper, 3);
        keepsVelocity(helper, false, 5, 2, () -> throwQuartz(helper, 5));
    }

    /** So slow that it touches the portal, and would be teleported, before its middle is inside. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void portalTransformsSlowItem(GameTestHelper helper) {
        portal(helper, 3);
        addQuartz(helper, inPortal(helper, -.3), 5, new Vec3(.1, 0, 0));
        helper.runAfterDelay(150, () -> {
            ItemEntity item = result(helper, 5);
            double behind = item.getX() - helper.absolutePos(PORTAL).getX();
            helper.assertTrue(!item.isNoGravity() && item.onGround() && behind > 1, "is at " + item.position());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void resultStaysInPortal(GameTestHelper helper) {
        portal(helper, 3);
        addQuartz(helper, inPortal(helper, .5), 5, Vec3.ZERO);
        Vec3 bottom = helper.absolutePos(PORTAL).getBottomCenter();
        helper.runAfterDelay(40, () -> {
            ItemEntity item = result(helper, 5);
            double up = item.getY() - bottom.y;
            helper.assertTrue(item.isNoGravity() && up > 2.7 && up < 3, "is " + up + " blocks up");
        });
        // Longer than the portal cooldown.
        helper.runAfterDelay(500, () -> {
            ItemEntity item = result(helper, 5);
            helper.assertTrue(!item.isNoGravity() && item.position().distanceTo(bottom) < .2,
                    "is at " + item.position() + " instead of " + bottom);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void portalTransformsItemLaunchedByEjector(GameTestHelper helper) {
        ejector(helper);
        portal(helper, 8);
        keepsVelocity(helper, false, 1, .2, () -> load(helper, 1));
    }

    /** Without levitation, on the way up. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void keepsVerticalVelocity(GameTestHelper helper) {
        plant(helper, Blocks.FERN);
        throwCharcoal(helper);
        fliesOn(helper, new Vec3(2.1, .3, -.01), new Vec3(2.2, .4, .01));
    }

    /** Faster than the item would fall by itself, from right above. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void keepsFalling(GameTestHelper helper) {
        plant(helper, Blocks.FERN);
        Vec3 pos = helper.absolutePos(MIDDLE).getBottomCenter().add(0, 2.4, 0);
        add(helper, pos, new ItemStack(Items.CHARCOAL), new Vec3(0, -.6, 0));
        fliesOn(helper, new Vec3(-.01, -.7, -.01), new Vec3(.01, -.55, .01));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void beaconKeepsVerticalVelocity(GameTestHelper helper) {
        beacon(helper, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(isActive(helper), "beacon is off"))
                .thenExecute(() -> throwCharcoal(helper))
                .thenWaitUntil(() -> assertFliesOn(helper, new Vec3(2.1, .3, -.01), new Vec3(2.2, .4, .01)))
                .thenSucceed();
    }

    /** While it is still going up, faster than what levitates. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void ejectedItemKeepsVerticalVelocity(GameTestHelper helper) {
        ejector(helper);
        BlockPos.betweenClosed(MIDDLE.offset(1, 0, 0), MIDDLE.offset(1, 7, 0))
                // Without updates, which would break the ones that aren't on the ground.
                .forEach(pos -> helper.getLevel().setBlock(helper.absolutePos(pos), Blocks.FERN.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        helper.startSequence()
                .thenWaitUntil(() -> load(helper, new ItemStack(Items.CHARCOAL)))
                .thenWaitUntil(() -> only(helper, Items.COAL))
                .thenExecute(() -> assertFliesOn(helper, new Vec3(.3, .3, -.01), new Vec3(.5, .5, .01)))
                .thenSucceed();
    }

    /** The web stops the item before its middle is inside. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void transformsItemThatOnlyTouches(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.COBWEB);
        Vec3 pos = helper.absolutePos(MIDDLE).getCenter().add(-.7, 0, 0);
        add(helper, pos, new ItemStack(Items.CHARCOAL), new Vec3(.1, 0, 0));
        helper.succeedWhen(() -> helper.assertTrue(only(helper, Items.COAL).getItem().getCount() == 1, "wrong count"));
    }

    /** Although the web would stop it. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void resultFloatsOutOfCobweb(GameTestHelper helper) {
        BlockPos.betweenClosed(MIDDLE, MIDDLE.above(SKY)).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        helper.setBlock(MIDDLE, Blocks.COBWEB);
        Vec3 start = helper.absolutePos(MIDDLE).getCenter();
        add(helper, start, new ItemStack(Items.STRING), Vec3.ZERO);
        helper.runAfterDelay(HOVERING, () -> {
            ItemEntity item = only(helper, Items.WHITE_WOOL);
            double up = item.getY() - start.y;
            helper.assertTrue(item.isNoGravity() && up > 11 && up < 13, "is " + up + " blocks up");
            item.discard();
            helper.succeed();
        });
    }

    /** Fans and falling anvils turn items into others without replacing the entity. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void transformsResultThatBecameAnotherItem(GameTestHelper helper) {
        plant(helper, Blocks.FERN);
        add(helper, helper.absolutePos(MIDDLE.above()).getBottomCenter(), new ItemStack(Items.CHARCOAL), Vec3.ZERO);
        helper.runAfterDelay(20, () -> only(helper, Items.COAL).setItem(new ItemStack(Items.CHARCOAL, 3)));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(only(helper, Items.COAL).getItem().getCount() == 3, "wrong count");
            helper.succeed();
        });
    }

    /** They would no longer be transformed, or the results would be again. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void resultsDontMergeWithOtherItems(GameTestHelper helper) {
        plant(helper, Blocks.FERN);
        Vec3 pos = helper.absolutePos(MIDDLE.above()).getBottomCenter();
        add(helper, pos, new ItemStack(Items.CHARCOAL, 2), Vec3.ZERO);
        add(helper, pos.add(.2, 0, 0), new ItemStack(Items.COAL), Vec3.ZERO);
        add(helper, pos.add(-.2, 0, 0), new ItemStack(Items.COAL, 4), Vec3.ZERO);
        // Items that lie still try to merge every 40 ticks.
        helper.runAfterDelay(100, () -> {
            List<Integer> counts = items(helper).stream().map(item -> item.getItem().getCount()).sorted().toList();
            helper.assertTrue(counts.equals(List.of(2, 5)), "got " + items(helper));
            helper.succeed();
        });
    }

    /** Carpet is so thin that the item would get to the ferns below in the same tick. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void ejectedItemStopsAtObstacle(GameTestHelper helper) {
        ejector(helper);
        BlockPos.betweenClosed(5, 1, 1, 8, 1, 3).forEach(pos -> {
            helper.setBlock(pos, Blocks.GRASS_BLOCK);
            helper.setBlock(pos.above(), Blocks.FERN);
            helper.setBlock(pos.above(2), Blocks.WHITE_CARPET);
        });
        helper.startSequence()
                .thenWaitUntil(() -> load(helper, new ItemStack(Items.CHARCOAL)))
                .thenWaitUntil(() -> helper.assertFalse(items(helper).isEmpty(), "still flying"))
                .thenExecuteAfter(20, () -> {
                    ItemEntity item = only(helper, Items.CHARCOAL);
                    helper.assertTrue(item.getY() > helper.absolutePos(new BlockPos(5, 3, 2)).getY(),
                            "is at " + item.position());
                })
                .thenSucceed();
    }

    /** Another recipe for the same item, given as a tag, and with levitation. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void resultDependsOnBlock(GameTestHelper helper) {
        plant(helper, Blocks.DANDELION);
        throwCharcoal(helper);
        helper.succeedWhen(() -> {
            ItemEntity item = only(helper, Items.DIAMOND);
            helper.assertTrue(item.isNoGravity() && item.getDeltaMovement().y > .2 && item.getDeltaMovement().y <= .25,
                    "flies on at " + item.getDeltaMovement());
            item.discard();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void otherBlocksDoNothing(GameTestHelper helper) {
        plant(helper, Blocks.SHORT_GRASS);
        add(helper, helper.absolutePos(MIDDLE.above()).getCenter(), new ItemStack(Items.CHARCOAL), Vec3.ZERO);
        helper.runAfterDelay(40, () -> {
            only(helper, Items.CHARCOAL);
            helper.succeed();
        });
    }

    /** Shows that the portals in these tests work: this has no recipe. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void endPortalTeleportsOtherItems(GameTestHelper helper) {
        ItemEntity item = dropIntoEndPortal(helper, Items.STICK);
        helper.succeedWhen(() -> helper.assertTrue(item.getRemovalReason() == Entity.RemovalReason.CHANGED_DIMENSION
                && items(helper).isEmpty(), "still at " + item.position()));
    }

    /** Falls into the portal, and lies in it for longer than the portal cooldown. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void resultStaysInEndPortal(GameTestHelper helper) {
        dropIntoEndPortal(helper, Items.ENDER_PEARL);
        helper.runAfterDelay(500, () -> {
            ItemEntity item = only(helper, Items.ENDER_EYE);
            helper.assertTrue(!item.isNoGravity() && item.onGround(), "is at " + item.position());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void resultFloatsOutOfEndPortal(GameTestHelper helper) {
        dropIntoEndPortal(helper, Items.BLAZE_ROD);
        helper.runAfterDelay(40, () -> {
            ItemEntity item = only(helper, Items.BLAZE_POWDER);
            double up = item.getY() - helper.absolutePos(MIDDLE).getY();
            helper.assertTrue(item.isNoGravity() && up > 1.5, "is " + up + " blocks up");
            helper.succeed();
        });
    }

    /** 3 by 3 blocks, on the floor. */
    private static ItemEntity dropIntoEndPortal(GameTestHelper helper, Item dropped) {
        BlockPos.betweenClosed(0, 0, 0, 8, 0, 4).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 0, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.END_PORTAL));
        return add(helper, helper.absolutePos(MIDDLE).getBottomCenter().add(0, 2.4, 0), new ItemStack(dropped),
                Vec3.ZERO);
    }

    @GameTest(template = EMPTY)
    public static void readsPassThroughRecipes(GameTestHelper helper) {
        helper.assertTrue(parseBlock(helper, "'minecraft:cobweb'", "").getOrThrow().levitates(), "doesn't levitate");
        helper.assertFalse(parseBlock(helper, "'#minecraft:flowers'", ", 'levitate': false").getOrThrow().levitates(),
                "levitates");
        helper.assertTrue(parseBlock(helper, "[]", "").isError(), "no blocks were accepted");
        helper.assertTrue(parseBlock(helper, "'minecraft:air'", "").isError(), "air was accepted");
        helper.succeed();
    }

    private static DataResult<TransformationRecipe> parseBlock(GameTestHelper helper, String block, String more) {
        return parse(helper, "{'type': 'creative_crafting:pass_through_transformation', 'block': " + block + more
                + ", 'ingredients': [{'item': 'minecraft:stick'}], 'results': [{'id': 'minecraft:paper'}]}")
                .map(TransformationRecipe.class::cast);
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String stick = "{'item': 'minecraft:stick'}";
        String paper = "{'id': 'minecraft:paper'}";
        var recipe = (TransformationRecipe) parse(helper, stick, paper).getOrThrow();
        helper.assertTrue(recipe.getRollableResults().getFirst().getStack().is(Items.PAPER), "wrong result");
        helper.assertTrue(parse(helper, "", paper).isError(), "no ingredients were accepted");
        helper.assertTrue(parse(helper, stick + "," + stick, paper).isError(), "2 ingredients were accepted");
        helper.assertTrue(parse(helper, stick, "").isError(), "no results were accepted");
        helper.assertTrue(parse(helper, stick, paper + "," + paper).isError(), "2 results were accepted");
        helper.succeed();
    }

    private static DataResult<Recipe<?>> parse(GameTestHelper helper, String ingredients, String results) {
        return parse(helper, "{'type': 'creative_crafting:beacon_transformation', 'ingredients': [" + ingredients
                + "], 'results': [" + results + "]}");
    }

    private static DataResult<Recipe<?>> parse(GameTestHelper helper, String json) {
        return Recipe.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(json.replace('\'', '"')));
    }

    /** Expects coal with a velocity between these, and normal gravity. */
    private static void fliesOn(GameTestHelper helper, Vec3 min, Vec3 max) {
        helper.succeedWhen(() -> assertFliesOn(helper, min, max));
    }

    private static void assertFliesOn(GameTestHelper helper, Vec3 min, Vec3 max) {
        ItemEntity item = only(helper, Items.COAL);
        helper.assertTrue(!item.isNoGravity() && new AABB(min, max).contains(item.getDeltaMovement()),
                "flies on at " + item.getDeltaMovement());
        // Before it can get to other tests.
        item.discard();
    }

    private static ItemEntity only(GameTestHelper helper, Item expected) {
        List<ItemEntity> items = items(helper);
        helper.assertTrue(items.size() == 1 && items.getFirst().getItem().is(expected), "got " + items);
        return items.getFirst();
    }

    /** Launches quartz east, and expects the result to go on at least this fast, while floating up. */
    private static void keepsVelocity(GameTestHelper helper, boolean beacon, int count, double speed, Runnable launch) {
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!beacon || isActive(helper), "beacon is off"))
                // Until the ejector has wound up, if it is one.
                .thenWaitUntil(launch)
                .thenWaitUntil(() -> assertTransformed(helper))
                .thenExecute(() -> {
                    ItemEntity item = result(helper, count);
                    Vec3 velocity = item.getDeltaMovement();
                    // Before it can get to other tests.
                    item.discard();
                    helper.assertTrue(item.isNoGravity() && velocity.x > speed && velocity.y > .2 && velocity.y <= .25
                            && Math.abs(velocity.z) < .01, "flies on at " + velocity);
                })
                .thenSucceed();
    }

    /** Launches 5 quartz once the beacon is on, and follows the result all the way. */
    private static void transformsAndFloats(GameTestHelper helper, Vec3 start, Runnable launch) {
        double[] zenith = new double[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(isActive(helper), "beacon is off"))
                .thenExecute(launch)
                .thenWaitUntil(() -> assertTransformed(helper))
                .thenExecuteAfter(RISING, () -> {
                    ItemEntity item = result(helper, 5);
                    double speed = item.getDeltaMovement().y;
                    helper.assertTrue(item.isNoGravity() && speed > .05 && speed < .2, "rises at " + speed);
                })
                .thenExecuteAfter(HOVERING - RISING, () -> {
                    zenith[0] = result(helper, 5).getY();
                    double height = zenith[0] - start.y;
                    helper.assertTrue(height > 11, "only got " + height + " blocks up");
                })
                .thenExecuteAfter(STILL_HOVERING - HOVERING, () -> {
                    double y = result(helper, 5).getY();
                    helper.assertTrue(Math.abs(y - zenith[0]) < .01, "moved from " + zenith[0] + " to " + y);
                })
                .thenExecuteAfter(LANDED - STILL_HOVERING, () -> {
                    ItemEntity item = result(helper, 5);
                    helper.assertTrue(!item.isNoGravity() && item.onGround() && item.getX() - start.x > .5,
                            "went from " + start + " to " + item.position());
                })
                .thenSucceed();
    }

    private static void assertTransformed(GameTestHelper helper) {
        helper.assertTrue(items(helper).stream().anyMatch(item -> item.getItem().is(Items.AMETHYST_SHARD)),
                "not transformed");
    }

    private static ItemEntity result(GameTestHelper helper, int count) {
        List<ItemEntity> items = items(helper);
        helper.assertTrue(items.size() == 1 && items.getFirst().getItem().is(Items.AMETHYST_SHARD)
                && items.getFirst().getItem().getCount() == count, "got " + items);
        return items.getFirst();
    }

    /** Also the ones above the test. */
    private static List<ItemEntity> items(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds.setMaxY(bounds.maxY + SKY));
    }

    private static boolean isActive(GameTestHelper helper) {
        return !((BeaconBlockEntity) helper.getBlockEntity(BEACON)).getBeamSections().isEmpty();
    }

    private static void beacon(GameTestHelper helper, boolean active) {
        BlockPos.betweenClosed(0, 0, 0, 8, 0, 4).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        if (active)
            BlockPos.betweenClosed(BEACON.offset(-1, -1, -1), BEACON.offset(1, -1, 1))
                    .forEach(pos -> helper.setBlock(pos, Blocks.IRON_BLOCK));
        // The test's barrier roof can be in the way.
        BlockPos.betweenClosed(BEACON.offset(-1, 1, -1), BEACON.offset(2, SKY, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        helper.setBlock(BEACON, Blocks.BEACON);
    }

    /** Two blocks wide, across the way of the items. */
    private static void portal(GameTestHelper helper, int height) {
        BlockPos.betweenClosed(0, 0, 0, 8, 0, 4).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        BlockPos.betweenClosed(PORTAL.offset(0, -1, -1), PORTAL.offset(0, height, 2))
                .forEach(pos -> helper.setBlock(pos, Blocks.OBSIDIAN));
        BlockPos.betweenClosed(PORTAL, PORTAL.offset(0, height - 1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        PortalShape.findEmptyPortalShape(helper.getLevel(), helper.absolutePos(PORTAL), Axis.Z).orElseThrow()
                .createPortalBlocks();
    }

    /** East and up, through the middle. */
    private static void throwQuartz(GameTestHelper helper, int count) {
        Vec3 pos = helper.absolutePos(MIDDLE.offset(-2, 1, 0)).getCenter();
        addQuartz(helper, pos.add(.4, 0, .2), count, new Vec3(2.2, .4, 0));
    }

    private static void throwCharcoal(GameTestHelper helper) {
        Vec3 pos = helper.absolutePos(MIDDLE.offset(-2, 1, 0)).getCenter();
        add(helper, pos.add(.4, 0, .2), new ItemStack(Items.CHARCOAL), new Vec3(2.2, .4, 0));
    }

    /** In the way of what is thrown. */
    private static void plant(GameTestHelper helper, Block block) {
        helper.setBlock(MIDDLE, Blocks.GRASS_BLOCK);
        helper.setBlock(MIDDLE.above(), block);
    }

    private static void addQuartz(GameTestHelper helper, Vec3 pos, int count, Vec3 velocity) {
        add(helper, pos, new ItemStack(Items.QUARTZ, count), velocity);
    }

    private static ItemEntity add(GameTestHelper helper, Vec3 pos, ItemStack stack, Vec3 velocity) {
        ItemEntity item = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, velocity.x, velocity.y,
                velocity.z);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    /** Halfway up a portal of 3 blocks, and this far east of its west side. */
    private static Vec3 inPortal(GameTestHelper helper, double east) {
        return helper.absoluteVec(new Vec3(PORTAL.getX() + east, PORTAL.getY() + 1.5, PORTAL.getZ() + .5));
    }

    /** Aims over the middle at the floor behind it. Has to come first, as it clears the way. */
    private static void ejector(GameTestHelper helper) {
        helper.setBlock(EJECTOR, AllBlocks.WEIGHTED_EJECTOR.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        ((EjectorBlockEntity) helper.getBlockEntity(EJECTOR)).setTarget(6, 0);
        helper.setBlock(EJECTOR.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        // The trajectory is higher than the test.
        BlockPos.betweenClosed(EJECTOR.above(), EJECTOR.offset(6, 8, 0))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        helper.runAfterDelay(2, () -> BlockEntityBehaviour.get(helper.getLevel(),
                helper.absolutePos(EJECTOR.north()), ScrollValueBehaviour.TYPE).setValue(128));
    }

    /** Ejectors launch once they hold as many as they are set to, and take no more than that. */
    private static void load(GameTestHelper helper, int count) {
        load(helper, new ItemStack(Items.QUARTZ, count));
    }

    private static void load(GameTestHelper helper, ItemStack stack) {
        BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(EJECTOR), ScrollValueBehaviour.TYPE)
                .setValue(stack.getCount());
        var input = BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(EJECTOR), DirectBeltInputBehaviour.TYPE);
        // Empty ejectors only take one at first.
        ItemStack left = input.handleInsertion(stack, Direction.UP, false);
        left = input.handleInsertion(left, Direction.UP, false);
        helper.assertTrue(left.isEmpty(), "didn't take " + left);
    }

    /** Which isn't turned back, although there is a recipe for that, until it leaves. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void beamsTransformMobs(GameTestHelper helper) {
        beacon(helper, true);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(isActive(helper), "no beam"))
                .thenExecute(() -> helper.spawnWithNoFreeWill(EntityType.VEX, BEACON.above(2)).setNoGravity(true))
                .thenExecuteAfter(40, () -> InWorld.only(helper, EntityType.ALLAY))
                .thenSucceed();
    }

    @GameTest(template = EMPTY)
    public static void portalsTransformMobs(GameTestHelper helper) {
        portal(helper, 3);
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, PORTAL.west(2));
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(pig.isAlive(), "transformed outside of the portal");
            pig.moveTo(helper.absolutePos(PORTAL).getBottomCenter());
        });
        helper.runAfterDelay(40, () -> {
            InWorld.only(helper, EntityType.HOGLIN);
            helper.assertFalse(pig.isAlive(), "still there");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void blocksTransformMobsIntoItems(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(MIDDLE, Blocks.COBWEB);
        var spider = helper.spawnWithNoFreeWill(EntityType.CAVE_SPIDER, MIDDLE);
        helper.runAfterDelay(20, () -> {
            helper.assertFalse(spider.isAlive(), "still there");
            InWorld.assertItems(helper, Items.STRING, 1);
            helper.succeed();
        });
    }
}
