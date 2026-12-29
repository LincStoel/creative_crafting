package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity.CasingType;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Items ride a belt along X, under a crushing wheel over its middle, and are checked once they are all past it. */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RollingWheelTests {
    private static final String EMPTY = "empty";
    private static final String BULK_BATCH = "bulkPressing";
    private static final String BLACKLIST_BATCH = "rollingBlacklist";
    private static final String OFF_BATCH = "rollingOff";
    private static final String BARE_BATCH = "rollingWithoutCasing";
    private static final int TIMEOUT = 800;
    /** When items are put on belts, by when the motors have reached their speeds. */
    private static final int START = 30;
    private static final int LENGTH = 7;
    private static final BlockPos WHEEL = new BlockPos(4, 2, 2);

    private RollingWheelTests() {}

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void pressesOneAtATime(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        run(helper, 32, new ItemStack(Items.IRON_INGOT, 3), sheets(3));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void pressesOnReversedBelt(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, 32);
        run(helper, -32, new ItemStack(Items.IRON_INGOT, 3), sheets(3));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void pressesAtFullSpeed(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -256);
        run(helper, 256, new ItemStack(Items.IRON_INGOT, 3), sheets(3));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void pressesAtFullSpeedReversed(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, 256);
        run(helper, -256, new ItemStack(Items.IRON_INGOT, 3), sheets(3));
    }

    /** A wheel and a real press, over two parallel belts, finish the same work at the same time. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void takesAsLongAsPress(GameTestHelper helper) {
        BlockPos wheel = new BlockPos(4, 2, 1);
        BlockPos press = new BlockPos(4, 3, 3);
        wheel(helper, wheel, Axis.Z, -64);
        machine(helper, press, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Axis.Z, -64);
        belt(helper, 1, 64, new ItemStack(Items.IRON_INGOT, 3));
        belt(helper, 3, 64, new ItemStack(Items.IRON_INGOT, 3));

        long[] finished = new long[2];
        helper.onEachTick(() -> {
            for (int i = 0; i < 2; i++) {
                if (finished[i] == 0 && helper.getTick() > START && stacksPastMiddle(helper, i == 0 ? 1 : 3).size() == 3)
                    finished[i] = helper.getTick();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(finished[0] != 0 && finished[1] != 0, "not finished");
            helper.assertTrue(Math.abs(finished[0] - finished[1]) <= 2,
                    "wheel finished at tick " + finished[0] + ", press at " + finished[1]);
        });
    }

    /** Sturdy sheets are pressed twice in a row, which must take two wheels. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void doesOneAssemblyStepPerPass(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        run(helper, 32, unfinishedSturdySheet(1), List.of(unfinishedSturdySheet(2)));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void ignoresItemsWithoutRecipe(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        runUnchanged(helper, new ItemStack(Items.COBBLESTONE, 16));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void wheelTurningWithPulleysDoesNothing(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, 32);
        runUnchanged(helper, new ItemStack(Items.IRON_INGOT, 16));
    }

    /** Where a press would go. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void raisedWheelDoesNothing(GameTestHelper helper) {
        wheel(helper, WHEEL.above(), Axis.Z, -32);
        runUnchanged(helper, new ItemStack(Items.IRON_INGOT, 16));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void stoppedWheelDoesNothing(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, 0);
        runUnchanged(helper, new ItemStack(Items.IRON_INGOT, 16));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void sidewaysWheelDoesNothing(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.X, -32);
        runUnchanged(helper, new ItemStack(Items.IRON_INGOT, 16));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void crusherPairDoesNothing(GameTestHelper helper) {
        wheel(helper, WHEEL.west(), Axis.Z, 32);
        wheel(helper, WHEEL.east(), Axis.Z, -32);
        helper.runAfterDelay(START - 1,
                () -> helper.assertBlockPresent(AllBlocks.CRUSHING_WHEEL_CONTROLLER.get(), WHEEL));
        runUnchanged(helper, new ItemStack(Items.IRON_INGOT, 16));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT, batch = BULK_BATCH)
    public static void followsBulkPressingConfig(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        run(helper, 32, new ItemStack(Items.IRON_INGOT, 64), List.of(AllItems.IRON_SHEET.asStack(64)));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT, batch = BLACKLIST_BATCH)
    public static void leavesBlacklistedItemsAlone(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        runUnchanged(helper, new ItemStack(Items.IRON_INGOT, 16));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT, batch = BLACKLIST_BATCH)
    public static void stillPressesItemsThatAreNotBlacklisted(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        run(helper, 32, new ItemStack(Items.GOLD_INGOT), List.of(AllItems.GOLDEN_SHEET.asStack()));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT, batch = BARE_BATCH)
    public static void pressesWithoutCasing(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        helper.runAfterDelay(START, () -> assertBelt(helper, 0, CasingType.NONE, false));
        run(helper, 32, new ItemStack(Items.IRON_INGOT), sheets(1));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT, batch = OFF_BATCH)
    public static void doesNothingWhileOff(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        helper.runAfterDelay(START, () -> assertBelt(helper, 0, CasingType.NONE, false));
        runUnchanged(helper, new ItemStack(Items.IRON_INGOT, 16));
    }

    /** The cover comes with the wheel, and leaves the belt bare again. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void coversBareBelt(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        belt(helper, WHEEL.getZ(), 32, new ItemStack(Items.COBBLESTONE));
        helper.startSequence()
                .thenExecuteAfter(START, () -> {
                    assertBelt(helper, 0, CasingType.ANDESITE, true);
                    assertBelt(helper, -1, CasingType.NONE, false);
                    assertBelt(helper, 1, CasingType.NONE, false);
                    helper.setBlock(WHEEL, Blocks.AIR);
                })
                .thenExecuteAfter(2, () -> assertBelt(helper, 0, CasingType.NONE, false))
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void keepsAndesiteCasingOfPlayer(GameTestHelper helper) {
        keepsCasingOfPlayer(helper, CasingType.ANDESITE);
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void keepsBrassCasingOfPlayer(GameTestHelper helper) {
        keepsCasingOfPlayer(helper, CasingType.BRASS);
    }

    private static void keepsCasingOfPlayer(GameTestHelper helper, CasingType casing) {
        belt(helper, WHEEL.getZ(), 32, new ItemStack(Items.COBBLESTONE));
        helper.startSequence()
                .thenExecuteAfter(START, () -> {
                    middleBelt(helper, 0).setCasingType(casing);
                    helper.setBlock(WHEEL, AllBlocks.CRUSHING_WHEEL.getDefaultState()
                            .setValue(BlockStateProperties.AXIS, Axis.Z));
                })
                .thenExecuteAfter(START, () -> {
                    assertBelt(helper, 0, casing, true);
                    helper.setBlock(WHEEL, Blocks.AIR);
                })
                .thenExecuteAfter(2, () -> assertBelt(helper, 0, casing, false))
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void casingCanBeWrenchedOff(GameTestHelper helper) {
        wheel(helper, WHEEL, Axis.Z, -32);
        belt(helper, WHEEL.getZ(), 32, new ItemStack(Items.COBBLESTONE));
        helper.startSequence()
                .thenExecuteAfter(START, () -> {
                    assertBelt(helper, 0, CasingType.ANDESITE, true);
                    middleBelt(helper, 0).setCasingType(CasingType.NONE);
                })
                .thenExecuteAfter(START, () -> helper.assertTrue(
                        middleBelt(helper, 0).casing == CasingType.NONE, "belt was encased again"))
                .thenSucceed();
    }

    /** Neither a sideways wheel nor, once the second wheel is there, a crusher covers the belt. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void onlyRollingWheelsCover(GameTestHelper helper) {
        wheel(helper, WHEEL.west(), Axis.X, 0);
        wheel(helper, WHEEL.east(), Axis.Z, 0);
        belt(helper, WHEEL.getZ(), 32, new ItemStack(Items.COBBLESTONE));
        helper.startSequence()
                .thenExecuteAfter(START, () -> {
                    assertBelt(helper, -1, CasingType.NONE, false);
                    assertBelt(helper, 1, CasingType.ANDESITE, true);
                    helper.setBlock(WHEEL.west(), AllBlocks.CRUSHING_WHEEL.getDefaultState()
                            .setValue(BlockStateProperties.AXIS, Axis.Z));
                })
                .thenExecuteAfter(START, () -> {
                    assertBelt(helper, -1, CasingType.NONE, false);
                    assertBelt(helper, 1, CasingType.NONE, false);
                })
                .thenSucceed();
    }

    private static BeltBlockEntity middleBelt(GameTestHelper helper, int offset) {
        return helper.getBlockEntity(WHEEL.below().east(offset));
    }

    private static void assertBelt(GameTestHelper helper, int offset, CasingType casing, boolean covered) {
        BeltBlockEntity belt = middleBelt(helper, offset);
        helper.assertTrue(belt.casing == casing && belt.covered == covered,
                "belt at offset " + offset + " has casing " + belt.casing + ", covered: " + belt.covered);
    }

    @BeforeBatch(batch = BULK_BATCH)
    public static void enableBulkPressing(ServerLevel level) {
        AllConfigs.server().recipes.bulkPressing.set(true);
    }

    @AfterBatch(batch = BULK_BATCH)
    public static void disableBulkPressing(ServerLevel level) {
        AllConfigs.server().recipes.bulkPressing.set(false);
    }

    @BeforeBatch(batch = BLACKLIST_BATCH)
    public static void blacklistIron(ServerLevel level) {
        CreativeCraftingConfig.ROLLING.inputs().list.set(List.of("minecraft:iron_ingot"));
    }

    @AfterBatch(batch = BLACKLIST_BATCH)
    public static void clearBlacklist(ServerLevel level) {
        CreativeCraftingConfig.ROLLING.inputs().list.set(List.of());
    }

    @BeforeBatch(batch = BARE_BATCH)
    public static void turnOffCasing(ServerLevel level) {
        CreativeCraftingConfig.ENCASE_BELT.set(false);
    }

    @AfterBatch(batch = BARE_BATCH)
    public static void turnOnCasing(ServerLevel level) {
        CreativeCraftingConfig.ENCASE_BELT.set(true);
    }

    @BeforeBatch(batch = OFF_BATCH)
    public static void turnOff(ServerLevel level) {
        CreativeCraftingConfig.ROLLING.enabled().set(false);
    }

    @AfterBatch(batch = OFF_BATCH)
    public static void turnOn(ServerLevel level) {
        CreativeCraftingConfig.ROLLING.enabled().set(true);
    }

    private static List<ItemStack> sheets(int count) {
        return Collections.nCopies(count, AllItems.IRON_SHEET.asStack());
    }

    private static ItemStack unfinishedSturdySheet(int step) {
        ItemStack sheet = AllItems.INCOMPLETE_REINFORCED_SHEET.asStack();
        sheet.set(AllDataComponents.SEQUENCED_ASSEMBLY, new SequencedAssemblyRecipe.SequencedAssembly(
                Create.asResource("sequenced_assembly/sturdy_sheet"), step, step / 3f));
        return sheet;
    }

    private static void wheel(GameTestHelper helper, BlockPos pos, Axis axis, int speed) {
        machine(helper, pos, AllBlocks.CRUSHING_WHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, axis),
                axis, speed);
    }

    private static void machine(GameTestHelper helper, BlockPos pos, BlockState state, Axis axis, int speed) {
        helper.setBlock(pos, state);
        if (speed != 0)
            motor(helper, pos, axis, speed);
        helper.runAfterDelay(START - 2, () -> {
            KineticBlockEntity machine = helper.getBlockEntity(pos);
            helper.assertTrue(machine.getSpeed() == speed, "machine speed is " + machine.getSpeed());
        });
    }

    /** Drives the block at {@code pos} from its negative side along {@code axis}. */
    private static void motor(GameTestHelper helper, BlockPos pos, Axis axis, int speed) {
        Direction facing = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        BlockPos motor = pos.relative(facing.getOpposite());
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, facing));
        helper.runAfterDelay(2, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(motor), ScrollValueBehaviour.TYPE).setValue(speed));
    }

    /** Builds a belt at the given Z, and puts the input on the end it moves away from once it is running. */
    private static void belt(GameTestHelper helper, int z, int speed, ItemStack input) {
        BlockPos west = new BlockPos(1, 1, z);
        BlockPos east = west.east(LENGTH - 1);
        // Solid blocks past both ends keep items on the belt.
        helper.setBlock(west.west(), Blocks.STONE);
        helper.setBlock(east.east(), Blocks.STONE);
        for (BlockPos end : List.of(west, east))
            helper.setBlock(end, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.Z));
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(west), helper.absolutePos(east));
        motor(helper, west, Axis.Z, speed);

        helper.runAfterDelay(START, () -> {
            BeltBlockEntity belt = helper.getBlockEntity(west);
            helper.assertTrue(belt.getSpeed() == speed, "belt speed is " + belt.getSpeed());
            BlockPos start = belt.getMovementFacing() == Direction.EAST ? west : east;
            ItemStack left = BlockEntityBehaviour
                    .get(helper.getLevel(), helper.absolutePos(start), DirectBeltInputBehaviour.TYPE)
                    .handleInsertion(input.copy(), Direction.UP, false);
            helper.assertTrue(left.isEmpty(), "belt didn't take the input");
        });
    }

    /** What is on the belt, if all of it is at least most of a block past the middle, and otherwise nothing. */
    private static List<ItemStack> stacksPastMiddle(GameTestHelper helper, int z) {
        BeltBlockEntity belt = ((BeltBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, z))).getControllerBE();
        List<ItemStack> stacks = new ArrayList<>();
        for (var item : belt.getInventory().getTransportedItems()) {
            float pastMiddle = (item.beltPosition - LENGTH / 2f) * Math.signum(belt.getDirectionAwareBeltMovementSpeed());
            if (pastMiddle < .75f)
                return List.of();
            stacks.add(item.stack);
        }
        return stacks;
    }

    private static void runUnchanged(GameTestHelper helper, ItemStack input) {
        run(helper, 32, input, List.of(input));
    }

    private static void run(GameTestHelper helper, int beltSpeed, ItemStack input, List<ItemStack> expected) {
        belt(helper, WHEEL.getZ(), beltSpeed, input);
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > START, "not started");
            List<ItemStack> stacks = stacksPastMiddle(helper, WHEEL.getZ());
            helper.assertTrue(ItemStack.listMatches(stacks, expected), "got " + stacks);
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "items were dropped");
        });
    }
}
