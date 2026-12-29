package com.lincstoel.creativecrafting.gametest;

import com.google.gson.JsonParser;
import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.crystallization.CrystallizationRecipe;
import com.lincstoel.creativecrafting.crystallization.SeedGrowth;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.AllFluids;
import com.simibubi.create.AllItems;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.List;

/**
 * Items in a pool of one block. Uses the recipes in src/gametest/resources: in water, quartz and 3 redstone make 2 rose
 * quartz in 60 ticks, or an amethyst block in 1200 with an amethyst shard; in lava, netherite scrap and
 * ancient debris make a netherite ingot, while lapis and gold burn before they can make an emerald.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrystallizationTests {
    private static final String EMPTY = "empty";
    private static final BlockPos POOL = new BlockPos(2, 2, 2);
    /** By when there have to be seeds, and results of the recipes that take 60 ticks. */
    private static final int COMBINED = 40;
    private static final int DONE = COMBINED + 70;
    private static final int TIMEOUT = DONE + 100;

    private CrystallizationTests() {}

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void combinesThenGrows(GameTestHelper helper) {
        pool(helper, Fluids.WATER);
        drop(helper, new ItemStack(Items.QUARTZ), new ItemStack(Items.REDSTONE, 3));
        helper.runAfterDelay(COMBINED, () -> {
            ItemStack seed = onlyItem(helper);
            helper.assertTrue(seed.is(AllCreativeCraftingItems.SEED_CRYSTAL) && seed.getCount() == 1, "got " + seed);
            helper.assertTrue(growth(seed).grown() > 0 && seed.isBarVisible(), "seed doesn't grow: " + growth(seed));
            int lines = seed.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL).size();
            helper.assertTrue(lines == 4, "tooltip has " + lines + " lines");
        });
        helper.runAfterDelay(DONE, () -> {
            expect(helper, AllItems.ROSE_QUARTZ.asStack(2));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void combinesStacksAtOnce(GameTestHelper helper) {
        pool(helper, Fluids.WATER);
        drop(helper, new ItemStack(Items.QUARTZ, 10), new ItemStack(Items.REDSTONE, 20));
        helper.runAfterDelay(DONE, () -> {
            expect(helper, new ItemStack(Items.QUARTZ, 4), new ItemStack(Items.REDSTONE, 2),
                    AllItems.ROSE_QUARTZ.asStack(12));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void prefersRecipeWithMostIngredients(GameTestHelper helper) {
        pool(helper, Fluids.WATER);
        drop(helper, new ItemStack(Items.QUARTZ), new ItemStack(Items.REDSTONE, 3));
        // Late, but in time to be waited for.
        helper.runAfterDelay(10, () -> drop(helper, new ItemStack(Items.AMETHYST_SHARD)));
        helper.runAfterDelay(COMBINED + 10, () -> {
            SeedGrowth growth = growth(onlyItem(helper));
            helper.assertTrue(growth.recipe().getPath().endsWith("amethyst_block"), "made " + growth);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void triesSmallerRecipeIfCancelled(GameTestHelper helper) {
        pool(helper, Fluids.WATER);
        var cancelled = InWorld.cancel(helper, event -> event.getRecipeId().getPath().endsWith("amethyst_block"));
        drop(helper, new ItemStack(Items.QUARTZ), new ItemStack(Items.REDSTONE, 3), new ItemStack(Items.AMETHYST_SHARD));
        helper.runAfterDelay(DONE, () -> {
            helper.assertFalse(cancelled.isEmpty(), "never tried the larger one");
            expect(helper, AllItems.ROSE_QUARTZ.asStack(2), new ItemStack(Items.AMETHYST_SHARD));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void needsAllIngredients(GameTestHelper helper) {
        staysTheSame(helper, Fluids.WATER, new ItemStack(Items.QUARTZ), new ItemStack(Items.REDSTONE, 2));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void needsRightFluid(GameTestHelper helper) {
        staysTheSame(helper, honey(), new ItemStack(Items.QUARTZ), new ItemStack(Items.REDSTONE, 3));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void needsAnyFluid(GameTestHelper helper) {
        staysTheSame(helper, Fluids.EMPTY, new ItemStack(Items.QUARTZ), new ItemStack(Items.REDSTONE, 3));
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void worksInOtherFluidsAndLeavesBuckets(GameTestHelper helper) {
        pool(helper, honey());
        drop(helper, new ItemStack(Items.SUGAR), new ItemStack(Items.WATER_BUCKET));
        helper.runAfterDelay(DONE, () -> {
            expect(helper, new ItemStack(Items.BUCKET), new ItemStack(Items.SLIME_BALL));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void fireproofItemsWorkInLava(GameTestHelper helper) {
        pool(helper, Fluids.LAVA);
        drop(helper, new ItemStack(Items.NETHERITE_SCRAP), new ItemStack(Items.ANCIENT_DEBRIS));
        helper.runAfterDelay(DONE, () -> {
            expect(helper, new ItemStack(Items.NETHERITE_INGOT));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void otherIngredientsBurnInLava(GameTestHelper helper) {
        pool(helper, Fluids.LAVA);
        drop(helper, new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.GOLD_INGOT));
        helper.runAfterDelay(COMBINED, () -> {
            expect(helper);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void pausesOutsideOfFluid(GameTestHelper helper) {
        pool(helper, Fluids.WATER);
        drop(helper, new ItemStack(Items.QUARTZ), new ItemStack(Items.REDSTONE, 3));
        SeedGrowth[] paused = new SeedGrowth[1];
        helper.runAfterDelay(COMBINED, () -> {
            helper.setBlock(POOL, Blocks.AIR);
            paused[0] = growth(onlyItem(helper));
        });
        helper.runAfterDelay(DONE, () -> {
            SeedGrowth growth = growth(onlyItem(helper));
            helper.assertTrue(growth.equals(paused[0]), "went from " + paused[0] + " to " + growth);
            pool(helper, Fluids.WATER);
        });
        helper.runAfterDelay(DONE + 65, () -> {
            expect(helper, AllItems.ROSE_QUARTZ.asStack(2));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String stick = "{'item': 'minecraft:stick'}";
        for (String fluid : List.of("'create:honey'", "'create:flowing_honey'", "['create:honey']", "'#c:honey'")) {
            var recipe = (CrystallizationRecipe) parse(helper, fluid, stick, 40).getOrThrow();
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(),
                    ConnectionType.NEOFORGE);
            Recipe.STREAM_CODEC.encode(buffer, recipe);
            var sent = (CrystallizationRecipe) Recipe.STREAM_CODEC.decode(buffer);
            for (CrystallizationRecipe read : List.of(recipe, sent))
                helper.assertTrue(read.fluids().still().toList().equals(List.of(honey())) && read.time() == 40
                        && read.getIngredients().size() == 1, "wrong recipe for " + fluid);
        }
        helper.assertTrue(parse(helper, "[]", stick, 40).isError(), "no fluid was accepted");
        // This one can't be placed in the world.
        helper.assertTrue(parse(helper, "'create:tea'", stick, 40).isError(), "tea was accepted");
        helper.assertTrue(parse(helper, "'minecraft:water'", "", 40).isError(), "no ingredients were accepted");
        helper.assertTrue(parse(helper, "'minecraft:water'", stick, 0).isError(), "no time was accepted");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sharesOutItemsThatFitSeveralIngredients(GameTestHelper helper) {
        var recipe = (CrystallizationRecipe) parse(helper, "'minecraft:water'",
                "{'tag': 'minecraft:planks'}, {'tag': 'minecraft:planks'}, {'item': 'minecraft:oak_planks'}", 40)
                .getOrThrow();
        ItemStack oak = new ItemStack(Items.OAK_PLANKS), birch = new ItemStack(Items.BIRCH_PLANKS);
        helper.assertTrue(recipe.take(List.of(oak.copyWithCount(2), birch)).isPresent(), "2 oak and 1 birch don't work");
        helper.assertTrue(recipe.take(List.of(oak, birch.copyWithCount(2))).isPresent(), "1 oak and 2 birch don't work");
        helper.assertTrue(recipe.take(List.of(birch.copyWithCount(3))).isEmpty(), "3 birch work");
        helper.assertTrue(recipe.take(List.of(oak, birch)).isEmpty(), "1 oak and 1 birch work");
        helper.succeed();
    }

    private static DataResult<Recipe<?>> parse(GameTestHelper helper, String fluid, String ingredients, int time) {
        String json = "{'type': 'creative_crafting:aqueous_crystallization', 'fluid': " + fluid + ", 'ingredients': ["
                + ingredients + "], 'results': [{'id': 'minecraft:paper'}], 'processing_time': " + time + "}";
        return Recipe.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(json.replace('\'', '"')));
    }

    private static void staysTheSame(GameTestHelper helper, Fluid fluid, ItemStack... items) {
        pool(helper, fluid);
        drop(helper, items);
        helper.runAfterDelay(DONE, () -> {
            expect(helper, items);
            helper.succeed();
        });
    }

    /** With walls high enough to keep items in. */
    private static void pool(GameTestHelper helper, Fluid fluid) {
        helper.setBlock(POOL.below(), Blocks.STONE);
        for (BlockPos side : List.of(POOL.north(), POOL.south(), POOL.east(), POOL.west())) {
            helper.setBlock(side, Blocks.STONE);
            helper.setBlock(side.above(), Blocks.STONE);
        }
        helper.setBlock(POOL, fluid.defaultFluidState().createLegacyBlock());
    }

    private static void drop(GameTestHelper helper, ItemStack... items) {
        var pos = helper.absolutePos(POOL).getCenter();
        for (ItemStack item : items)
            helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, item.copy(), 0, 0, 0));
    }

    /** Exactly these, in any order. */
    private static void expect(GameTestHelper helper, ItemStack... expected) {
        List<ItemStack> items = items(helper);
        boolean same = items.size() == expected.length && List.of(expected).stream()
                .allMatch(stack -> items.stream().anyMatch(item -> ItemStack.matches(item, stack)));
        helper.assertTrue(same, "got " + items);
    }

    private static ItemStack onlyItem(GameTestHelper helper) {
        List<ItemStack> items = items(helper);
        helper.assertTrue(items.size() == 1, "got " + items);
        return items.getFirst();
    }

    private static List<ItemStack> items(GameTestHelper helper) {
        return helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).toList();
    }

    private static SeedGrowth growth(ItemStack seed) {
        return seed.get(AllCreativeCraftingItems.SEED_GROWTH);
    }

    private static Fluid honey() {
        return AllFluids.HONEY.get().getSource();
    }
}
