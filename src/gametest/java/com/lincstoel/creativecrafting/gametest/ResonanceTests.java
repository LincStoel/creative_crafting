package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.decoration.steamWhistle.WhistleBlock;
import com.simibubi.create.content.equipment.bell.AbstractBellBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Uses the recipes in src/gametest/resources. Any sound turns bread into cookies, but note 12 of a note block into pumpkin
 * pie, and bells into golden carrots along with a gold nugget. Bells turn cows into mooshrooms, and note 5 chickens into
 * parrots. Bells also crack stone bricks, and note 7 breaks bricks.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ResonanceTests {
    private static final String EMPTY = "empty";
    private static final BlockPos SOURCE = new BlockPos(4, 1, 2);
    private static final BlockPos NEXT = SOURCE.east(2);

    private static final Item INCOMPLETE = AllCreativeCraftingItems.INCOMPLETE_ITEM.get();

    private ResonanceTests() {}

    @GameTest(template = EMPTY)
    public static void noteMatters(GameTestHelper helper) {
        InWorld.floor(helper);
        InWorld.addItem(helper, NEXT, Items.BREAD, 5);
        play(helper, 12);
        helper.runAfterDelay(5, () -> {
            InWorld.assertItems(helper, Items.PUMPKIN_PIE, 5);
            InWorld.addItem(helper, NEXT, Items.BREAD, 3);
            play(helper, 11);
        });
        helper.runAfterDelay(10, () -> {
            InWorld.assertItems(helper, Items.PUMPKIN_PIE, 5);
            InWorld.assertItems(helper, Items.COOKIE, 3);
            helper.succeed();
        });
    }

    /** They always sound the same, so they don't have a note. */
    @GameTest(template = EMPTY)
    public static void mobHeadsHaveNoNote(GameTestHelper helper) {
        InWorld.floor(helper);
        InWorld.addItem(helper, NEXT, Items.BREAD, 1);
        helper.setBlock(SOURCE.above(), Blocks.CREEPER_HEAD);
        play(helper, 12);
        helper.runAfterDelay(5, () -> {
            InWorld.assertItems(helper, Items.COOKIE, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void bellsRing(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(SOURCE, Blocks.BELL);
        InWorld.addItem(helper, NEXT, Items.BREAD, 2);
        InWorld.addItem(helper, NEXT, Items.GOLD_NUGGET, 2);
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, SOURCE.west(2));
        cow.setCustomName(Component.literal("Bella"));
        ((BellBlock) Blocks.BELL).attemptToRing(helper.getLevel(), helper.absolutePos(SOURCE), null);
        InWorld.assertItems(helper, Items.GOLDEN_CARROT, 2);
        InWorld.assertItems(helper, Items.COOKIE, 0);
        var mooshroom = InWorld.only(helper, EntityType.MOOSHROOM);
        helper.assertTrue(mooshroom.getName().getString().equals("Bella"), "is called " + mooshroom.getName());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void createBellsRing(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(SOURCE, AllBlocks.PECULIAR_BELL.getDefaultState());
        InWorld.addItem(helper, NEXT, Items.BREAD, 2);
        InWorld.addItem(helper, NEXT, Items.GOLD_NUGGET, 2);
        var state = helper.getBlockState(SOURCE);
        // As when it gets redstone power.
        helper.setBlock(SOURCE.north(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(state.getBlock() instanceof AbstractBellBlock<?>, "is " + state);
            InWorld.assertItems(helper, Items.GOLDEN_CARROT, 2);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void mobsNeedTheirNote(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.spawnWithNoFreeWill(EntityType.CHICKEN, NEXT);
        play(helper, 4);
        helper.runAfterDelay(5, () -> {
            InWorld.only(helper, EntityType.CHICKEN);
            play(helper, 5);
        });
        helper.runAfterDelay(10, () -> {
            InWorld.only(helper, EntityType.PARROT);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void shulkerBoxesDropTheirContents(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(SOURCE, Blocks.BELL);
        helper.setBlock(SOURCE.east(), Blocks.SHULKER_BOX);
        ((Container) helper.getBlockEntity(SOURCE.east())).setItem(3, new ItemStack(Items.DIAMOND, 40));
        ((BellBlock) Blocks.BELL).attemptToRing(helper.getLevel(), helper.absolutePos(SOURCE), null);
        helper.assertBlockPresent(Blocks.PURPUR_BLOCK, SOURCE.east());
        InWorld.assertItems(helper, Items.DIAMOND, 40);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cancellingLastsForASecond(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(SOURCE, Blocks.BELL);
        InWorld.addItem(helper, NEXT, Items.BREAD, 1);
        helper.spawnWithNoFreeWill(EntityType.COW, SOURCE.west(2));
        var items = InWorld.cancel(helper, event -> event.getEntity() instanceof ItemEntity);
        var mobs = InWorld.cancel(helper, event -> event.getEntity() instanceof Mob);
        for (int tick = 1; tick < 50; tick += 3)
            helper.runAfterDelay(tick, () -> ((BellBlock) Blocks.BELL)
                    .attemptToRing(helper.getLevel(), helper.absolutePos(SOURCE), null));
        helper.runAfterDelay(55, () -> {
            InWorld.assertRests(helper, items, 2);
            InWorld.assertRests(helper, mobs, 2);
            InWorld.assertItems(helper, Items.BREAD, 1);
            InWorld.only(helper, EntityType.COW);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void hasLimitedRange(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(new BlockPos(1, 1, 2), Blocks.BELL);
        InWorld.addItem(helper, new BlockPos(7, 1, 2), Items.BREAD, 1);
        ((BellBlock) Blocks.BELL).attemptToRing(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 2)), null);
        InWorld.assertItems(helper, Items.BREAD, 1);
        helper.succeed();
    }

    /** On a boiler that is only passively heated. Without extensions it has the highest pitch. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void steamWhistlesPlayNotes(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(SOURCE.west(), Blocks.MAGMA_BLOCK);
        BlockPos tank = SOURCE.west().above();
        helper.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState());
        BlockPos whistle = tank.above();
        // Tanks take a moment to connect.
        helper.runAfterDelay(5, () -> helper.setBlock(whistle, AllBlocks.STEAM_WHISTLE.getDefaultState().setValue(WhistleBlock.WALL, false)
                .setValue(WhistleBlock.FACING, Direction.NORTH)));
        helper.runAfterDelay(40, () -> {
            InWorld.addItem(helper, SOURCE, Items.CALCITE, 4);
            helper.assertTrue(helper.getBlockState(whistle).is(AllBlocks.STEAM_WHISTLE.get()), "whistle fell off");
        });
        helper.runAfterDelay(65, () -> {
            InWorld.assertItems(helper, Items.CALCITE, 4);
            helper.setBlock(whistle.north(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(100, () -> {
            InWorld.assertItems(helper, Items.AMETHYST_BLOCK, 4);
            helper.succeed();
        });
    }

    /** Bells do the first step, and note 12 the second one, which takes an echo shard. */
    @GameTest(template = EMPTY)
    public static void assemblesOnGround(GameTestHelper helper) {
        InWorld.floor(helper);
        InWorld.addItem(helper, NEXT, Items.GLASS_BOTTLE, 3);
        InWorld.addItem(helper, NEXT, Items.ECHO_SHARD, 2);
        ring(helper);
        InWorld.assertItems(helper, INCOMPLETE, 3);
        ring(helper);
        InWorld.assertItems(helper, INCOMPLETE, 3);
        play(helper, 12);
        helper.runAfterDelay(5, () -> {
            InWorld.assertItems(helper, Items.EXPERIENCE_BOTTLE, 2);
            InWorld.assertItems(helper, INCOMPLETE, 1);
            InWorld.assertItems(helper, Items.ECHO_SHARD, 0);
            helper.succeed();
        });
    }

    /** With the shards on the ground beside it. One at a time, as incomplete items don't stack. */
    @GameTest(template = EMPTY)
    public static void assemblesOnDepot(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(NEXT, AllBlocks.DEPOT.getDefaultState());
        InWorld.addItem(helper, NEXT.east(), Items.ECHO_SHARD, 4);
        helper.runAfterDelay(5, () -> {
            BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(NEXT), DirectBeltInputBehaviour.TYPE)
                    .handleInsertion(new ItemStack(Items.GLASS_BOTTLE), Direction.UP, false);
            ring(helper);
            helper.assertTrue(held(helper).is(INCOMPLETE), "got " + held(helper));
            play(helper, 12);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(held(helper).is(Items.EXPERIENCE_BOTTLE), "got " + held(helper));
            InWorld.assertItems(helper, Items.ECHO_SHARD, 3);
            helper.succeed();
        });
    }

    private static ItemStack held(GameTestHelper helper) {
        return BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(NEXT), DepotBehaviour.TYPE)
                .getHeldItemStack();
    }

    /** Between two segments, both of which find it. */
    @GameTest(template = EMPTY)
    public static void assemblesOnBelt(GameTestHelper helper) {
        InWorld.floor(helper);
        BlockPos west = new BlockPos(2, 1, 1);
        BlockPos east = west.east(4);
        for (BlockPos end : new BlockPos[] {west, east})
            helper.setBlock(end, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.Z));
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(west), helper.absolutePos(east));
        helper.runAfterDelay(5, () -> {
            var belt = ((BeltBlockEntity) helper.getBlockEntity(west)).getControllerBE();
            var item = new TransportedItemStack(new ItemStack(Items.GLASS_BOTTLE));
            item.beltPosition = item.prevBeltPosition = 2;
            belt.getInventory().addItem(item);
        });
        helper.runAfterDelay(8, () -> ring(helper));
        helper.runAfterDelay(11, () -> {
            var stacks = ((BeltBlockEntity) helper.getBlockEntity(west)).getControllerBE().getInventory()
                    .getTransportedItems().stream().map(item -> item.stack).toList();
            helper.assertTrue(stacks.size() == 1 && stacks.getFirst().is(INCOMPLETE)
                    && stacks.getFirst().get(AllDataComponents.SEQUENCED_ASSEMBLY).step() == 1, "got " + stacks);
            helper.succeed();
        });
    }

    private static void ring(GameTestHelper helper) {
        helper.setBlock(SOURCE, Blocks.BELL);
        ((BellBlock) Blocks.BELL).attemptToRing(helper.getLevel(), helper.absolutePos(SOURCE), null);
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String items = "'type': 'creative_crafting:item_resonance', 'ingredients': [{'item': 'stick'}],"
                + "'results': [{'id': 'paper'}]";
        String mob = "'type': 'creative_crafting:entity_resonance', 'entity': 'pig', 'result_entity': 'cow'";
        for (String recipe : new String[] {items, mob}) {
            for (String tone : new String[] {"", ", 'note': 0", ", 'source': 'bell'", ", 'source': ['bell', 'note_block'], 'note': 24"})
                InWorld.assertSurvivesNetwork(helper, recipe + tone);
            InWorld.assertInvalid(helper, recipe + ", 'note': 25", "note 25");
            InWorld.assertInvalid(helper, recipe + ", 'note': -1", "note -1");
            InWorld.assertInvalid(helper, recipe + ", 'source': 'nothing'", "an unknown source");
            InWorld.assertInvalid(helper, recipe + ", 'source': []", "an empty list of sources");
        }
        helper.succeed();
    }

    /** With redstone power, as in the world. */
    private static void play(GameTestHelper helper, int note) {
        Block power = Blocks.REDSTONE_BLOCK;
        helper.setBlock(SOURCE.north(), Blocks.AIR);
        helper.setBlock(SOURCE, Blocks.NOTE_BLOCK.defaultBlockState().setValue(NoteBlock.NOTE, note)
                .setValue(NoteBlock.INSTRUMENT, helper.getBlockState(SOURCE.above()).instrument()
                        .worksAboveNoteBlock() ? helper.getBlockState(SOURCE.above()).instrument()
                        : helper.getBlockState(SOURCE.below()).instrument()));
        helper.setBlock(SOURCE.north(), power);
    }

    /** With gold nuggets on the ground beside it. */
    @GameTest(template = EMPTY)
    public static void transformsOnDepot(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(NEXT, AllBlocks.DEPOT.getDefaultState());
        InWorld.addItem(helper, NEXT.east(), Items.GOLD_NUGGET, 3);
        helper.runAfterDelay(5, () -> {
            BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(NEXT), DirectBeltInputBehaviour.TYPE)
                    .handleInsertion(new ItemStack(Items.BREAD, 2), Direction.UP, false);
            ring(helper);
            helper.assertTrue(held(helper).is(Items.GOLDEN_CARROT) && held(helper).getCount() == 2,
                    "got " + held(helper));
            InWorld.assertItems(helper, Items.GOLD_NUGGET, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void transformsOnBelt(GameTestHelper helper) {
        InWorld.floor(helper);
        BlockPos west = new BlockPos(2, 1, 1);
        BlockPos east = west.east(4);
        for (BlockPos end : new BlockPos[] {west, east})
            helper.setBlock(end, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.Z));
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(west), helper.absolutePos(east));
        helper.runAfterDelay(5, () -> {
            var item = new TransportedItemStack(new ItemStack(Items.BREAD, 6));
            item.beltPosition = item.prevBeltPosition = 2;
            ((BeltBlockEntity) helper.getBlockEntity(west)).getControllerBE().getInventory().addItem(item);
        });
        helper.runAfterDelay(8, () -> ring(helper));
        helper.runAfterDelay(11, () -> {
            var stacks = ((BeltBlockEntity) helper.getBlockEntity(west)).getControllerBE().getInventory()
                    .getTransportedItems().stream().map(item -> item.stack).toList();
            helper.assertTrue(stacks.size() == 1 && stacks.getFirst().is(Items.COOKIE)
                    && stacks.getFirst().getCount() == 6, "got " + stacks);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void transformsBlocksThatTouchIt(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(SOURCE.east(), Blocks.STONE_BRICKS);
        helper.setBlock(SOURCE.east(2), Blocks.STONE_BRICKS);
        helper.setBlock(SOURCE.east().south(), Blocks.STONE_BRICKS);
        helper.setBlock(SOURCE.west(), Blocks.BRICKS);
        ring(helper);
        helper.assertBlockPresent(Blocks.CRACKED_STONE_BRICKS, SOURCE.east());
        helper.assertBlockPresent(Blocks.STONE_BRICKS, SOURCE.east(2));
        helper.assertBlockPresent(Blocks.STONE_BRICKS, SOURCE.east().south());
        helper.assertBlockPresent(Blocks.BRICKS, SOURCE.west());
        play(helper, 7);
        helper.runAfterDelay(5, () -> {
            helper.assertBlockPresent(Blocks.AIR, SOURCE.west());
            InWorld.assertItems(helper, Items.BRICK, 4);
            helper.succeed();
        });
    }
}
