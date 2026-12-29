package com.lincstoel.creativecrafting.gametest;

import com.google.gson.JsonParser;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.spraying.SprayingRecipe;
import com.lincstoel.creativecrafting.spraying.SprayingTypes;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.List;

/**
 * A fan blows along X, through a fluid behind iron bars, over items. Uses the recipes in src/gametest/resources: apples
 * in honey, and sweet berries in #c:chocolate.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SprayingFanTests {
    private static final String EMPTY = "empty";
    private static final String STICK = "{'item': 'minecraft:stick'}";
    private static final BlockPos FAN = new BlockPos(1, 2, 2);
    private static final BlockPos FLUID = FAN.east();
    private static final BlockPos DEPOT = new BlockPos(4, 1, 2);
    /** When items are put down, and by when they have long been processed, which takes 150 ticks. */
    private static final int START = 30;
    private static final int DONE = START + 200;
    private static final int TIMEOUT = DONE + 50;

    private SprayingFanTests() {}

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void spraysOnDepot(GameTestHelper helper) {
        spraysOnDepot(helper, honey(), Items.APPLE, AllItems.HONEYED_APPLE.get());
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void spraysWithFluidFromTag(GameTestHelper helper) {
        spraysOnDepot(helper, chocolate(), Items.SWEET_BERRIES, AllItems.CHOCOLATE_BERRIES.get());
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void otherFluidDoesNothing(GameTestHelper helper) {
        spraysOnDepot(helper, chocolate(), Items.APPLE, Items.APPLE);
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void waterStillWashes(GameTestHelper helper) {
        spraysOnDepot(helper, Fluids.WATER, Items.RED_CONCRETE_POWDER, Items.RED_CONCRETE);
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void spraysItemsOnGround(GameTestHelper helper) {
        fan(helper, honey());
        helper.setBlock(DEPOT, Blocks.STONE);
        // Stops them from being blown away.
        helper.setBlock(DEPOT.above().east(), Blocks.STONE);
        helper.runAfterDelay(START, () -> {
            var pos = helper.absolutePos(DEPOT.above()).getBottomCenter();
            helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z,
                    new ItemStack(Items.APPLE, 3), 0, 0, 0));
        });
        helper.runAfterDelay(DONE, () -> {
            List<ItemStack> items = helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).toList();
            helper.assertTrue(items.size() == 1
                    && ItemStack.matches(items.getFirst(), AllItems.HONEYED_APPLE.asStack(3)), "got " + items);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT + 200)
    public static void triesAgainOnDepotIfCancelled(GameTestHelper helper) {
        fan(helper, honey());
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        var cancelled = cancelOnce(helper);
        helper.runAfterDelay(START, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(DEPOT), DirectBeltInputBehaviour.TYPE)
                .handleInsertion(new ItemStack(Items.APPLE), Direction.UP, false));
        helper.runAfterDelay(DONE + 200, () -> {
            ItemStack held = BlockEntityBehaviour
                    .get(helper.getLevel(), helper.absolutePos(DEPOT), DepotBehaviour.TYPE).getHeldItemStack();
            helper.assertTrue(cancelled.size() == 1 && held.is(AllItems.HONEYED_APPLE.get()),
                    "got " + held + ", cancelled at " + cancelled);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT + 200)
    public static void triesAgainOnGroundIfCancelled(GameTestHelper helper) {
        fan(helper, honey());
        helper.setBlock(DEPOT, Blocks.STONE);
        helper.setBlock(DEPOT.above().east(), Blocks.STONE);
        var cancelled = cancelOnce(helper);
        helper.runAfterDelay(START, () -> InWorld.addItem(helper, DEPOT.above(), Items.APPLE, 1));
        helper.runAfterDelay(DONE + 200, () -> {
            helper.assertTrue(cancelled.size() == 1, "cancelled at " + cancelled);
            InWorld.assertItems(helper, AllItems.HONEYED_APPLE.get(), 1);
            helper.succeed();
        });
    }

    private static List<Long> cancelOnce(GameTestHelper helper) {
        boolean[] done = new boolean[1];
        return InWorld.cancel(helper, event -> {
            boolean first = !done[0];
            done[0] = true;
            return first;
        });
    }

    /** Two loops of the same step. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT + 200)
    public static void assemblesOnDepot(GameTestHelper helper) {
        fan(helper, honey());
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        helper.runAfterDelay(START, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(DEPOT), DirectBeltInputBehaviour.TYPE)
                .handleInsertion(new ItemStack(Items.EGG), Direction.UP, false));
        helper.runAfterDelay(DONE + 200, () -> {
            ItemStack held = BlockEntityBehaviour
                    .get(helper.getLevel(), helper.absolutePos(DEPOT), DepotBehaviour.TYPE).getHeldItemStack();
            helper.assertTrue(held.is(Items.SLIME_BALL), "got " + held);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT + 200)
    public static void assemblesOnGround(GameTestHelper helper) {
        fan(helper, honey());
        helper.setBlock(DEPOT, Blocks.STONE);
        helper.setBlock(DEPOT.above().east(), Blocks.STONE);
        helper.runAfterDelay(START, () -> {
            var pos = helper.absolutePos(DEPOT.above()).getBottomCenter();
            helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z,
                    new ItemStack(Items.EGG), 0, 0, 0));
        });
        helper.runAfterDelay(DONE + 200, () -> {
            List<ItemStack> items = helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).toList();
            helper.assertTrue(items.size() == 1 && items.getFirst().is(Items.SLIME_BALL), "got " + items);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void worksInStillAndFlowingFluid(GameTestHelper helper) {
        BlockState still = honey().defaultFluidState().createLegacyBlock();
        FanProcessingType type = typeIn(helper, still);
        helper.assertTrue(type != null && FanProcessingType.parse(SprayingTypes.id(honey()).toString()) == type,
                "still honey has " + type);
        helper.assertTrue(typeIn(helper, still.setValue(BlockStateProperties.LEVEL, 2)) == type,
                "flowing honey is different");
        helper.assertTrue(typeIn(helper, Blocks.WATER.defaultBlockState()) == AllFanProcessingTypes.SPLASHING,
                "water doesn't wash");
        helper.assertTrue(typeIn(helper, Blocks.LAVA.defaultBlockState()) == AllFanProcessingTypes.BLASTING,
                "lava doesn't smelt");
        helper.setBlock(FLUID, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        for (String fluid : List.of("'create:honey'", "'create:flowing_honey'", "['create:honey']", "'#c:honey'")) {
            var recipe = (SprayingRecipe) parse(helper, fluid, STICK).getOrThrow();
            helper.assertTrue(recipe.fluids().toList().equals(List.of(honey())), "wrong fluids for " + fluid);

            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(),
                    ConnectionType.NEOFORGE);
            Recipe.STREAM_CODEC.encode(buffer, recipe);
            var sent = (SprayingRecipe) Recipe.STREAM_CODEC.decode(buffer);
            helper.assertTrue(sent.fluids().toList().equals(List.of(honey())) && sent.getRollableResults().size() == 1
                    && !buffer.isReadable(), "recipe changed on its way to clients");
        }
        // The last one can't be placed in the world.
        for (String fluid : List.of("[]", "'create:nothing'", "'minecraft:water'", "'minecraft:flowing_lava'",
                "'minecraft:empty'", "'create:tea'"))
            helper.assertTrue(parse(helper, fluid, STICK).isError(), fluid + " was accepted");
        helper.assertTrue(parse(helper, "'create:honey'", "").isError(), "no ingredients were accepted");
        helper.assertTrue(parse(helper, "'create:honey'", STICK + "," + STICK).isError(), "2 ingredients were accepted");
        helper.succeed();
    }

    private static DataResult<Recipe<?>> parse(GameTestHelper helper, String fluid, String ingredients) {
        String json = "{'type': 'creative_crafting:spraying', 'fluid': " + fluid + ", 'ingredients': [" + ingredients
                + "], 'results': [{'id': 'minecraft:paper'}]}";
        return Recipe.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(json.replace('\'', '"')));
    }

    private static FanProcessingType typeIn(GameTestHelper helper, BlockState fluid) {
        helper.setBlock(FLUID, fluid);
        return FanProcessingType.getAt(helper.getLevel(), helper.absolutePos(FLUID));
    }

    /** Expects 3 of the output from 3 of the input, which can be the same. */
    private static void spraysOnDepot(GameTestHelper helper, Fluid fluid, Item input, Item output) {
        fan(helper, fluid);
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        helper.runAfterDelay(START, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(DEPOT), DirectBeltInputBehaviour.TYPE)
                .handleInsertion(new ItemStack(input, 3), Direction.UP, false));
        helper.runAfterDelay(DONE, () -> {
            ItemStack held = BlockEntityBehaviour
                    .get(helper.getLevel(), helper.absolutePos(DEPOT), DepotBehaviour.TYPE).getHeldItemStack();
            helper.assertTrue(ItemStack.matches(held, new ItemStack(output, 3)), "depot has " + held);
            helper.succeed();
        });
    }

    private static void fan(GameTestHelper helper, Fluid fluid) {
        for (BlockPos wall : List.of(FLUID.below(), FLUID.north(), FLUID.south()))
            helper.setBlock(wall, Blocks.STONE);
        helper.setBlock(FLUID.east(), Blocks.IRON_BARS);
        helper.setBlock(FAN, AllBlocks.ENCASED_FAN.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(FAN.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(FLUID, fluid.defaultFluidState().createLegacyBlock());
        helper.runAfterDelay(2, () -> BlockEntityBehaviour
                .get(helper.getLevel(), helper.absolutePos(FAN.west()), ScrollValueBehaviour.TYPE).setValue(128));
    }

    private static Fluid honey() {
        return AllFluids.HONEY.get().getSource();
    }

    private static Fluid chocolate() {
        return AllFluids.CHOCOLATE.get().getSource();
    }
}
