package com.lincstoel.creativecrafting.gametest;

import com.google.gson.JsonParser;
import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.CreativeCraftingConfig.ListMode;
import com.lincstoel.creativecrafting.sandblasting.SandblastingType;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Supplier;

/**
 * A fan blows along X, through sand, over rose quartz, which Create has a sandpaper recipe for, or
 * sandstone, which has a sandblasting recipe in src/gametest/resources.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SandblastingTests {
    private static final String EMPTY = "empty";
    private static final BlockPos FAN = new BlockPos(1, 2, 2);
    private static final BlockPos SAND = FAN.east();
    private static final BlockPos DEPOT = new BlockPos(4, 1, 2);
    private static final int START = 30;
    /** Fans take 150 ticks for everything else, and 300 for this. */
    private static final int NOT_YET = START + 280;
    private static final int DONE = START + 330;
    private static final int TIMEOUT = DONE + 50;

    private SandblastingTests() {}

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void sandblastsOnDepot(GameTestHelper helper) {
        sandblastsOnDepot(helper, Blocks.SAND, true);
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void redSandWorks(GameTestHelper helper) {
        sandblastsOnDepot(helper, Blocks.RED_SAND, true);
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void ownRecipesWork(GameTestHelper helper) {
        sandblastsOnDepot(helper, Blocks.SAND, new ItemStack(Items.SANDSTONE, 3),
                new ItemStack(Items.SMOOTH_SANDSTONE, 3));
    }

    /** Two loops of the same step, which take as long as any two. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT + 350)
    public static void assemblesOnGround(GameTestHelper helper) {
        fan(helper, Blocks.SAND);
        helper.setBlock(DEPOT, Blocks.STONE);
        helper.setBlock(DEPOT.above().east(), Blocks.STONE);
        helper.runAfterDelay(START, () -> {
            var pos = helper.absolutePos(DEPOT.above()).getBottomCenter();
            helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z,
                    new ItemStack(Items.CLAY_BALL), 0, 0, 0));
        });
        helper.runAfterDelay(NOT_YET + 300, () -> helper.assertTrue(
                helper.getEntities(EntityType.ITEM).getFirst().getItem().is(AllCreativeCraftingItems.INCOMPLETE_ITEM),
                "got " + helper.getEntities(EntityType.ITEM)));
        helper.runAfterDelay(DONE + 330, () -> {
            var items = helper.getEntities(EntityType.ITEM);
            helper.assertTrue(items.size() == 1 && items.getFirst().getItem().is(Items.BRICK), "got " + items);
            helper.succeed();
        });
    }

    /** In turns with a bell. The fan has to notice each time that it is its turn again. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT + 400)
    public static void takesTurnsWithResonance(GameTestHelper helper) {
        fan(helper, Blocks.SAND);
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        BlockPos bell = DEPOT.south();
        helper.setBlock(bell, Blocks.BELL);
        helper.runAfterDelay(START, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(DEPOT), DirectBeltInputBehaviour.TYPE)
                .handleInsertion(new ItemStack(Items.FLINT), Direction.UP, false));
        for (int time = START; time < DONE + 350; time += 20)
            helper.runAfterDelay(time, () -> ((BellBlock) Blocks.BELL)
                    .attemptToRing(helper.getLevel(), helper.absolutePos(bell), null));
        helper.runAfterDelay(DONE + 380, () -> {
            ItemStack held = BlockEntityBehaviour
                    .get(helper.getLevel(), helper.absolutePos(DEPOT), DepotBehaviour.TYPE).getHeldItemStack();
            helper.assertTrue(held.is(Items.OBSIDIAN), "got " + held);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String stick = "{'item': 'minecraft:stick'}";
        String paper = "{'id': 'minecraft:paper', 'count': 2, 'chance': 0.5}";
        helper.assertTrue(isValid(helper, stick, paper), "1 to 1 was refused");
        helper.assertFalse(isValid(helper, "", paper), "no ingredients were accepted");
        helper.assertFalse(isValid(helper, stick + "," + stick, paper), "2 ingredients were accepted");
        helper.assertFalse(isValid(helper, stick, ""), "no results were accepted");
        helper.assertFalse(isValid(helper, stick, paper + "," + paper), "2 results were accepted");
        helper.succeed();
    }

    private static boolean isValid(GameTestHelper helper, String ingredients, String results) {
        String json = "{'type': 'creative_crafting:sandblasting', 'ingredients': [" + ingredients + "], 'results': ["
                + results + "]}";
        return Recipe.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(json.replace('\'', '"'))).isSuccess();
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void gravelStillBlocksFans(GameTestHelper helper) {
        sandblastsOnDepot(helper, Blocks.GRAVEL, false);
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void sandblastsItemsOnGround(GameTestHelper helper) {
        fan(helper, Blocks.SAND);
        helper.setBlock(DEPOT, Blocks.STONE);
        // Stops them from being blown away.
        helper.setBlock(DEPOT.above().east(), Blocks.STONE);
        helper.runAfterDelay(START, () -> {
            var pos = helper.absolutePos(DEPOT.above()).getBottomCenter();
            helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z,
                    AllItems.ROSE_QUARTZ.asStack(3), 0, 0, 0));
        });
        expectSlowly(helper, AllItems.ROSE_QUARTZ.asStack(3), polished(true), () -> {
            var items = helper.getEntities(EntityType.ITEM);
            helper.assertTrue(items.size() == 1, "got " + items);
            return items.getFirst().getItem();
        });
    }

    @GameTest(template = EMPTY)
    public static void followsConfig(GameTestHelper helper) {
        try {
            check(helper, ListMode.BLACKLIST, List.of(), true, true);
            check(helper, ListMode.BLACKLIST, List.of("minecraft:red_sand"), true, false);
            check(helper, ListMode.BLACKLIST, List.of("#c:sands/red"), true, false);
            check(helper, ListMode.WHITELIST, List.of(), false, false);
            check(helper, ListMode.WHITELIST, List.of("minecraft:red_sand"), false, true);
            check(helper, ListMode.WHITELIST, List.of("#minecraft:sand"), true, true);
            // Not sand, whatever the list says.
            check(helper, ListMode.WHITELIST, List.of("minecraft:gravel"), false, false);
        } finally {
            CreativeCraftingConfig.SANDS.mode.set(ListMode.BLACKLIST);
            CreativeCraftingConfig.SANDS.list.set(List.of());
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void copycatsAreNotSand(GameTestHelper helper) {
        helper.setBlock(SAND, AllBlocks.COPYCAT_PANEL.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        ((CopycatBlockEntity) helper.getBlockEntity(SAND)).setMaterial(Blocks.SAND.defaultBlockState());
        helper.assertTrue(airflow(helper) < 1, "air passes through a copycat of sand");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, ListMode mode, List<String> list, boolean sand, boolean redSand) {
        CreativeCraftingConfig.SANDS.mode.set(mode);
        CreativeCraftingConfig.SANDS.list.set(list);
        check(helper, Blocks.SAND, sand);
        check(helper, Blocks.RED_SAND, redSand);
        check(helper, Blocks.GRAVEL, false);
    }

    private static void check(GameTestHelper helper, Block block, boolean works) {
        helper.setBlock(SAND.below(), Blocks.STONE);
        helper.setBlock(SAND, block);
        String what = block + " with " + CreativeCraftingConfig.SANDS.mode.get() + " "
                + CreativeCraftingConfig.SANDS.list.get();
        boolean sandblasts = FanProcessingType.getAt(helper.getLevel(), helper.absolutePos(SAND))
                instanceof SandblastingType;
        helper.assertTrue(sandblasts == works, "wrong type for " + what);
        helper.assertTrue(airflow(helper) == (works ? 3 : 0), "wrong airflow for " + what);
    }

    private static float airflow(GameTestHelper helper) {
        return AirCurrent.getFlowLimit(helper.getLevel(), helper.absolutePos(FAN), 3, Direction.EAST);
    }

    private static void sandblastsOnDepot(GameTestHelper helper, Block block, boolean works) {
        sandblastsOnDepot(helper, block, AllItems.ROSE_QUARTZ.asStack(3), polished(works));
    }

    private static ItemStack polished(boolean works) {
        return (works ? AllItems.POLISHED_ROSE_QUARTZ : AllItems.ROSE_QUARTZ).asStack(3);
    }

    private static void sandblastsOnDepot(GameTestHelper helper, Block block, ItemStack input, ItemStack output) {
        fan(helper, block);
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        helper.runAfterDelay(START, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(DEPOT), DirectBeltInputBehaviour.TYPE)
                .handleInsertion(input.copy(), Direction.UP, false));
        expectSlowly(helper, input, output, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(DEPOT), DepotBehaviour.TYPE).getHeldItemStack());
    }

    private static void expectSlowly(GameTestHelper helper, ItemStack input, ItemStack output,
            Supplier<ItemStack> held) {
        helper.runAfterDelay(NOT_YET, () -> helper.assertTrue(
                ItemStack.matches(held.get(), input), "too early, got " + held.get()));
        helper.runAfterDelay(DONE, () -> {
            helper.assertTrue(ItemStack.matches(held.get(), output), "got " + held.get());
            helper.succeed();
        });
    }

    private static void fan(GameTestHelper helper, Block block) {
        helper.setBlock(SAND.below(), Blocks.STONE);
        helper.setBlock(FAN, AllBlocks.ENCASED_FAN.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(FAN.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(SAND, block);
        helper.runAfterDelay(2, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(FAN.west()), ScrollValueBehaviour.TYPE).setValue(128));
    }

    /** There is another recipe that would come first, but only in the Nether. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void followsConditions(GameTestHelper helper) {
        sandblastsOnDepot(helper, Blocks.SAND, new ItemStack(Items.RABBIT_HIDE, 3), new ItemStack(Items.LEATHER, 3));
    }
}
