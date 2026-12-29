package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.pressing.AnvilPressingRecipe;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.ArrayList;
import java.util.List;

/** Anvils dropped on items lying on a floor, or held by a depot or belt in its place. */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FallingBlockTests {
    private static final String EMPTY = "empty";
    private static final String RECIPES_BATCH = "anvilPressingRecipes";
    private static final String STICK = "{'item': 'minecraft:stick'}";
    private static final String PAPER = "{'id': 'minecraft:paper'}";
    private static final BlockPos FLOOR = new BlockPos(4, 0, 2);
    /** When the anvil is dropped, by when the items have settled, and when it has long landed. */
    private static final int DROP = 15;
    private static final int LANDED = 30;

    private FallingBlockTests() {}

    @GameTest(template = EMPTY)
    public static void pressesEverythingOnGroundAtOnce(GameTestHelper helper) {
        floor(helper);
        item(helper, new ItemStack(Items.IRON_INGOT, 64));
        item(helper, new ItemStack(Items.GOLD_INGOT, 5));
        item(helper, new ItemStack(Items.COPPER_INGOT));
        item(helper, new ItemStack(Items.COBBLESTONE, 7));
        drop(helper, Blocks.ANVIL, 3);
        helper.runAfterDelay(DROP + LANDED, () -> {
            assertCount(helper, AllItems.IRON_SHEET.get(), 64);
            assertCount(helper, AllItems.GOLDEN_SHEET.get(), 5);
            assertCount(helper, AllItems.COPPER_SHEET.get(), 1);
            assertCount(helper, Items.COBBLESTONE, 7);
            assertCount(helper, Items.IRON_INGOT, 0);
            assertLanded(helper, 3);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void pressesFromHigherUp(GameTestHelper helper) {
        fallsOnIngots(helper, Blocks.DAMAGED_ANVIL, 8, true);
    }

    @GameTest(template = EMPTY)
    public static void shortFallDoesNothing(GameTestHelper helper) {
        fallsOnIngots(helper, Blocks.ANVIL, 2, false);
    }

    @GameTest(template = EMPTY)
    public static void otherFallingBlocksDoNothing(GameTestHelper helper) {
        fallsOnIngots(helper, Blocks.SAND, 5, false);
    }

    @GameTest(template = EMPTY)
    public static void namedBlockPresses(GameTestHelper helper) {
        fallsOn(helper, Blocks.RED_SAND, 4, Items.WHEAT, Items.BREAD);
    }

    @GameTest(template = EMPTY)
    public static void namedBlockNeedsItsHeight(GameTestHelper helper) {
        fallsOn(helper, Blocks.SAND, 3, Items.WHEAT, Items.WHEAT);
    }

    @GameTest(template = EMPTY)
    public static void anvilsDontUseRecipesForOtherBlocks(GameTestHelper helper) {
        fallsOn(helper, Blocks.ANVIL, 5, Items.WHEAT, Items.HAY_BLOCK);
    }

    @GameTest(template = EMPTY)
    public static void prefersRecipeThatNamesBlock(GameTestHelper helper) {
        fallsOn(helper, Blocks.CHIPPED_ANVIL, 3, Items.WHEAT, Items.COOKIE);
    }

    /** Which a mechanical press can make into sheets. */
    @GameTest(template = EMPTY)
    public static void doesNotUseMechanicalPressRecipes(GameTestHelper helper) {
        fallsOn(helper, Blocks.ANVIL, 5, AllItems.BRASS_INGOT.get(), AllItems.BRASS_INGOT.get());
    }

    @GameTest(template = EMPTY, batch = RECIPES_BATCH)
    public static void belowLowestHeightDoesNothing(GameTestHelper helper) {
        fallsOn(helper, Blocks.ANVIL, 1, Items.STICK, Items.STICK);
    }

    @GameTest(template = EMPTY, batch = RECIPES_BATCH)
    public static void usesRecipeWithLowHeight(GameTestHelper helper) {
        fallsOn(helper, Blocks.ANVIL, 2, Items.STICK, Items.PAPER);
    }

    @GameTest(template = EMPTY, batch = RECIPES_BATCH)
    public static void staysOnLowRecipeBelowHighOne(GameTestHelper helper) {
        fallsOn(helper, Blocks.ANVIL, 4, Items.STICK, Items.PAPER);
    }

    @GameTest(template = EMPTY, batch = RECIPES_BATCH)
    public static void prefersHighestReachedRecipe(GameTestHelper helper) {
        fallsOn(helper, Blocks.ANVIL, 5, Items.STICK, Items.BOOK);
    }

    /** Sticks turn into paper from 2 blocks up, and into books from 5. */
    @BeforeBatch(batch = RECIPES_BATCH)
    public static void addRecipes(ServerLevel level) {
        List<RecipeHolder<?>> recipes = new ArrayList<>(level.getRecipeManager().getRecipes());
        recipes.add(new RecipeHolder<>(CreativeCrafting.rl("test_low"), parse(level, STICK, PAPER, "2").getOrThrow()));
        recipes.add(new RecipeHolder<>(CreativeCrafting.rl("test_high"),
                parse(level, STICK, "{'id': 'minecraft:book'}", "5").getOrThrow()));
        level.getRecipeManager().replaceRecipes(recipes);
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(height(parse(level, STICK, PAPER, null)) == 3, "wrong default height");
        AnvilPressingRecipe recipe = (AnvilPressingRecipe) parse(level, STICK, PAPER, "7, 'falling_block': 'minecraft:gravel'").getOrThrow();
        helper.assertTrue(recipe.height() == 7, "height wasn't read");
        helper.assertTrue(parse(level, STICK, PAPER, "0").isError(), "height 0 was accepted");
        helper.assertTrue(parse(level, "", PAPER, null).isError(), "no ingredients were accepted");
        helper.assertTrue(parse(level, STICK, PAPER, "3, 'falling_block': []").isError(), "an empty list was accepted");
        helper.assertTrue(parse(level, STICK + "," + STICK, PAPER, null).isError(), "2 ingredients were accepted");

        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
        Recipe.STREAM_CODEC.encode(buffer, recipe);
        var sent = (AnvilPressingRecipe) Recipe.STREAM_CODEC.decode(buffer);
        helper.assertTrue(sent.height() == 7
                && sent.fallingBlocks().contains(Blocks.GRAVEL.builtInRegistryHolder()) && sent.getRollableResults().size() == 1
                && !buffer.isReadable(), "recipe changed on its way to clients");
        helper.succeed();
    }

    private static int height(DataResult<Recipe<?>> recipe) {
        return ((AnvilPressingRecipe) recipe.getOrThrow()).height();
    }

    private static DataResult<Recipe<?>> parse(ServerLevel level, String ingredients, String results, String height) {
        String json = "{'type': 'creative_crafting:anvil_pressing', 'ingredients': [" + ingredients + "], 'results': ["
                + results + "]" + (height == null ? "" : ", 'height': " + height) + "}";
        return Recipe.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(json.replace('\'', '"')));
    }

    private static void fallsOnIngots(GameTestHelper helper, Block block, int height, boolean pressed) {
        fallsOn(helper, block, height, Items.IRON_INGOT, pressed ? AllItems.IRON_SHEET.get() : Items.IRON_INGOT);
    }

    /** Drops the block on 3 of the input, and expects 3 of the output, which can be the same. */
    private static void fallsOn(GameTestHelper helper, Block block, int height, Item input, Item output) {
        floor(helper);
        item(helper, new ItemStack(input, 3));
        drop(helper, block, height);
        helper.runAfterDelay(DROP + LANDED, () -> {
            assertCount(helper, output, 3);
            if (input != output)
                assertCount(helper, input, 0);
            assertLanded(helper, height);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void pressesStackOnDepot(GameTestHelper helper) {
        fallsOnDepot(helper, 3, AllItems.IRON_SHEET.asStack(64));
    }

    @GameTest(template = EMPTY)
    public static void shortFallOnDepotDoesNothing(GameTestHelper helper) {
        fallsOnDepot(helper, 2, new ItemStack(Items.IRON_INGOT, 64));
    }

    private static void fallsOnDepot(GameTestHelper helper, int height, ItemStack expected) {
        helper.setBlock(FLOOR, AllBlocks.DEPOT.getDefaultState());
        insert(helper, FLOOR, new ItemStack(Items.IRON_INGOT, 64));
        drop(helper, Blocks.ANVIL, height);
        helper.runAfterDelay(DROP + LANDED, () -> {
            ItemStack held = BlockEntityBehaviour
                    .get(helper.getLevel(), helper.absolutePos(FLOOR), DepotBehaviour.TYPE).getHeldItemStack();
            helper.assertTrue(ItemStack.matches(held, expected), "depot has " + held);
            helper.succeed();
        });
    }

    /** Two stacks on the segment it lands on, and one further along that it misses. */
    @GameTest(template = EMPTY)
    public static void pressesEverythingOnBeltSegment(GameTestHelper helper) {
        BlockPos west = FLOOR.west(2);
        BlockPos east = FLOOR.east(2);
        for (BlockPos end : new BlockPos[] {west, east})
            helper.setBlock(end, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.Z));
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(west), helper.absolutePos(east));
        helper.runAfterDelay(5, () -> {
            put(helper, west, 2.3f, new ItemStack(Items.IRON_INGOT, 16));
            put(helper, west, 2.7f, new ItemStack(Items.GOLD_INGOT, 16));
            put(helper, west, 4.5f, new ItemStack(Items.COPPER_INGOT, 16));
        });
        drop(helper, Blocks.ANVIL, 3);
        helper.runAfterDelay(DROP + LANDED, () -> {
            int iron = 0, gold = 0, copper = 0;
            for (var item : belt(helper, west).getInventory().getTransportedItems()) {
                if (item.stack.is(AllItems.IRON_SHEET.get()))
                    iron += item.stack.getCount();
                if (item.stack.is(AllItems.GOLDEN_SHEET.get()))
                    gold += item.stack.getCount();
                if (item.stack.is(Items.COPPER_INGOT))
                    copper += item.stack.getCount();
            }
            helper.assertTrue(iron == 16 && gold == 16 && copper == 16,
                    iron + " iron sheets, " + gold + " gold sheets, " + copper + " copper ingots");
            helper.succeed();
        });
    }

    private static BeltBlockEntity belt(GameTestHelper helper, BlockPos pos) {
        return ((BeltBlockEntity) helper.getBlockEntity(pos)).getControllerBE();
    }

    /** Straight onto a stopped belt, which only takes one item per segment otherwise. */
    private static void put(GameTestHelper helper, BlockPos belt, float position, ItemStack stack) {
        TransportedItemStack item = new TransportedItemStack(stack);
        item.beltPosition = item.prevBeltPosition = position;
        belt(helper, belt).getInventory().addItem(item);
    }

    /** Wide enough for the items that the landed block pushes out. */
    private static void floor(GameTestHelper helper) {
        BlockPos.betweenClosed(FLOOR.offset(-2, 0, -2), FLOOR.offset(2, 0, 2))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
    }

    private static void insert(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        ItemStack left = BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(pos), DirectBeltInputBehaviour.TYPE)
                .handleInsertion(stack, Direction.UP, false);
        helper.assertTrue(left.isEmpty(), "didn't take " + left);
    }

    private static void item(GameTestHelper helper, ItemStack stack) {
        var pos = helper.absolutePos(FLOOR.above()).getBottomCenter();
        helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0));
    }

    /** Puts the block where it has to fall {@code height} blocks to the space on top of the floor. */
    private static void drop(GameTestHelper helper, Block block, int height) {
        helper.runAfterDelay(DROP, () -> {
            // The test's barrier roof can be in the way.
            for (int i = 1; i <= height; i++)
                helper.setBlock(FLOOR.above(i), Blocks.AIR);
            helper.setBlock(FLOOR.above(1 + height), block);
        });
    }

    /** Whether it is on the floor, or broke there, as anvils can. */
    private static void assertLanded(GameTestHelper helper, int height) {
        helper.assertBlockPresent(Blocks.AIR, FLOOR.above(1 + height));
        for (int i = 2; i <= height; i++)
            helper.assertBlockPresent(Blocks.AIR, FLOOR.above(i));
        helper.assertTrue(helper.getEntities(EntityType.FALLING_BLOCK).isEmpty(), "still falling");
    }

    private static void assertCount(GameTestHelper helper, Item item, int expected) {
        int count = helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(count == expected, count + " of " + item + " instead of " + expected);
    }
}
