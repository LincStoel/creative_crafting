package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.CreativeCraftingConfig.Filter;
import com.lincstoel.creativecrafting.CreativeCraftingConfig.ListMode;
import com.lincstoel.creativecrafting.CreativeCraftingConfig.Section;
import com.lincstoel.creativecrafting.crystallization.Crystallization;
import com.lincstoel.creativecrafting.crystallization.CrystallizationRecipe;
import com.lincstoel.creativecrafting.lightning.LightningTransformation;
import com.lincstoel.creativecrafting.pressing.AnvilPressingRecipe;
import com.lincstoel.creativecrafting.resonance.Resonance;
import com.lincstoel.creativecrafting.rolling.RollingWheelBehaviour;
import com.lincstoel.creativecrafting.sandblasting.SandblastingType;
import com.lincstoel.creativecrafting.spraying.SprayingType;
import com.lincstoel.creativecrafting.transformation.EntityTransformation;
import com.lincstoel.creativecrafting.transformation.ItemTransformation;
import com.lincstoel.creativecrafting.transformation.LunarTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.TransformationRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Turns things off and on with the config, using the recipes in src/gametest/resources. Other tests run at the same
 * time, so changes are undone within the tick, or made for a batch.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConfigTests {
    private static final String EMPTY = "empty";
    private static final String HEIGHT_BATCH = "levitationHeight";
    private static final BlockPos MIDDLE = new BlockPos(4, 1, 2);
    private static final BlockState ANVIL = Blocks.ANVIL.defaultBlockState();
    private static final int BEACON_HEIGHT = 0;
    private static final int BEACON_HOVER_TIME = 100;
    private static final int PASS_THROUGH_HEIGHT = 30;
    private static final int VOID_HEIGHT = 9;

    private ConfigTests() {}

    @GameTest(template = EMPTY)
    public static void anvilPressing(GameTestHelper helper) {
        follows(helper, CreativeCraftingConfig.ANVIL_PRESSING, "minecraft:iron_ingot", "#c:ingots", () ->
                AnvilPressingRecipe.find(new ItemStack(Items.IRON_INGOT), ANVIL, 5, helper.getLevel(),
                        helper.absolutePos(MIDDLE)).isPresent());
    }

    /** Only for recipes that don't have a height of their own. */
    @GameTest(template = EMPTY)
    public static void anvilDefaultHeight(GameTestHelper helper) {
        CreativeCraftingConfig.ANVIL_DEFAULT_HEIGHT.set(6);
        try {
            var stack = new ItemStack(Items.IRON_INGOT);
            helper.assertTrue(AnvilPressingRecipe.find(stack, ANVIL, 5, helper.getLevel(),
                    helper.absolutePos(MIDDLE)).isEmpty(), "works from 5 up");
            helper.assertTrue(AnvilPressingRecipe.find(stack, ANVIL, 6, helper.getLevel(),
                        helper.absolutePos(MIDDLE)).isPresent(), "needs more than 6");
        } finally {
            CreativeCraftingConfig.ANVIL_DEFAULT_HEIGHT.set(3);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sandblastingTime(GameTestHelper helper) {
        try {
            helper.assertTrue(SandblastingType.time(150) == 300, "wrong time by default");
            CreativeCraftingConfig.SANDBLASTING_TIME.set(.5);
            helper.assertTrue(SandblastingType.time(150) == 75, "wrong time with .5");
        } finally {
            CreativeCraftingConfig.SANDBLASTING_TIME.set(2.);
        }
        helper.succeed();
    }

    /** Two blocks apart, for an explosion that hits both, and for one after that. */
    @GameTest(template = EMPTY)
    public static void explosionReachAndBlastProofTime(GameTestHelper helper) {
        BlockPos.betweenClosed(MIDDLE.offset(-2, -1, -1), MIDDLE.offset(2, -1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.OBSIDIAN));
        try {
            helper.assertFalse(combinesApart(helper), "combines too far apart by default");
            CreativeCraftingConfig.ITEM_EXPLOSION_REACH.set(3.);
            helper.assertTrue(combinesApart(helper), "doesn't combine within reach");
            clear(helper);
            CreativeCraftingConfig.ITEM_EXPLOSION_BLAST_PROOF_TIME.set(0);
            helper.assertTrue(combinesApart(helper), "doesn't combine without blast proof time");
            explode(helper, Level.ExplosionInteraction.NONE);
            helper.assertTrue(items(helper).stream().noneMatch(item -> item.getItem().is(Items.DIAMOND)),
                    "is still blast proof");
        } finally {
            CreativeCraftingConfig.ITEM_EXPLOSION_REACH.set(1.);
            CreativeCraftingConfig.ITEM_EXPLOSION_BLAST_PROOF_TIME.set(100);
            clear(helper);
        }
        helper.succeed();
    }

    private static boolean combinesApart(GameTestHelper helper) {
        add(helper, MIDDLE.west(), new ItemStack(Items.COAL_BLOCK, 2));
        add(helper, MIDDLE.east(), new ItemStack(Items.GUNPOWDER));
        explode(helper, Level.ExplosionInteraction.NONE);
        return items(helper).stream().anyMatch(item -> item.getItem().is(Items.DIAMOND));
    }

    @GameTest(template = EMPTY)
    public static void combineTimeAndReach(GameTestHelper helper) {
        for (BlockPos pos : List.of(MIDDLE, MIDDLE.east(3)))
            helper.setBlock(pos, Blocks.WATER);
        try {
            helper.assertFalse(combinesInWater(helper, MIDDLE, 10), "combines too early by default");
            helper.assertFalse(combinesInWater(helper, MIDDLE.east(3), 20), "combines too far apart by default");
            CreativeCraftingConfig.COMBINE_TIME.set(10);
            CreativeCraftingConfig.CRYSTALLIZATION_REACH.set(4.);
            helper.assertTrue(combinesInWater(helper, MIDDLE.east(3), 10), "doesn't follow the config");
        } finally {
            CreativeCraftingConfig.COMBINE_TIME.set(20);
            CreativeCraftingConfig.CRYSTALLIZATION_REACH.set(1.);
            for (BlockPos pos : List.of(MIDDLE, MIDDLE.east(3)))
                helper.setBlock(pos, Blocks.AIR);
        }
        helper.succeed();
    }

    private static boolean combinesInWater(GameTestHelper helper, BlockPos other, int age) {
        ItemEntity quartz = add(helper, MIDDLE, new ItemStack(Items.QUARTZ));
        ItemEntity redstone = add(helper, other, new ItemStack(Items.REDSTONE, 3));
        quartz.tickCount = redstone.tickCount = age;
        Crystallization.onEntityTick(new EntityTickEvent.Post(quartz));
        boolean combined = quartz.isRemoved();
        clear(helper);
        return combined;
    }

    @GameTest(template = EMPTY)
    public static void spraying(GameTestHelper helper) {
        helper.setBlock(MIDDLE, AllFluids.HONEY.get().getSource().defaultFluidState().createLegacyBlock());
        BlockPos pos = helper.absolutePos(MIDDLE);
        FanProcessingType type = FanProcessingType.getAt(helper.getLevel(), pos);
        helper.assertTrue(type instanceof SprayingType, "honey has " + type);
        follows(helper, CreativeCraftingConfig.SPRAYING, "minecraft:apple", "#minecraft:horse_food", false, () ->
                type.canProcess(new ItemStack(Items.APPLE), helper.getLevel()));
        whileOff(CreativeCraftingConfig.SPRAYING, () -> helper.assertTrue(
                FanProcessingType.getAt(helper.getLevel(), pos) == null, "fans still spray"));
        helper.setBlock(MIDDLE, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sandblasting(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), Blocks.STONE);
        helper.setBlock(MIDDLE, Blocks.SAND);
        BlockPos pos = helper.absolutePos(MIDDLE);
        FanProcessingType type = FanProcessingType.getAt(helper.getLevel(), pos);
        helper.assertTrue(type instanceof SandblastingType, "sand has " + type);
        follows(helper, CreativeCraftingConfig.SANDBLASTING, "create:rose_quartz", null, false, () ->
                type.canProcess(AllItems.ROSE_QUARTZ.asStack(), helper.getLevel()));
        whileOff(CreativeCraftingConfig.SANDBLASTING, () -> {
            helper.assertTrue(FanProcessingType.getAt(helper.getLevel(), pos) == null, "fans still sandblast");
            helper.assertTrue(AirCurrent.getFlowLimit(helper.getLevel(), pos.west(), 3, Direction.EAST) == 0,
                    "air still passes through sand");
        });
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void crystallization(GameTestHelper helper) {
        for (BlockPos wall : List.of(MIDDLE.below(), MIDDLE.north(), MIDDLE.south(), MIDDLE.east(), MIDDLE.west()))
            helper.setBlock(wall, Blocks.STONE);
        helper.setBlock(MIDDLE, Blocks.WATER);
        follows(helper, CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION, "minecraft:quartz", "#c:gems/quartz", false,
                () -> {
                    ItemEntity redstone = add(helper, MIDDLE, new ItemStack(Items.REDSTONE, 3));
                    ItemEntity quartz = add(helper, MIDDLE, new ItemStack(Items.QUARTZ));
                    // So that a whitelist with only the quartz works.
                    boolean whitelist = CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION.inputs().mode.get()
                            == ListMode.WHITELIST;
                    redstone.tickCount = quartz.tickCount = 20;
                    Crystallization.onEntityTick(new EntityTickEvent.Post(quartz));
                    boolean combined = quartz.isRemoved();
                    boolean allowed = CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION
                            .allows(quartz.getItem().getItemHolder());
                    clear(helper);
                    helper.assertFalse(whitelist && combined, "used redstone, which isn't in the whitelist");
                    return whitelist ? allowed : combined;
                });

        // One that is already there.
        var recipe = CrystallizationRecipe.all(helper.getLevel()).stream()
                .filter(candidate -> candidate.id().getPath().endsWith("rose_quartz")).findFirst().orElseThrow();
        ItemEntity seed = add(helper, MIDDLE,
                CrystallizationRecipe.seed(recipe, 1));
        whileOff(CreativeCraftingConfig.AQUEOUS_CRYSTALLIZATION, seed::tick);
        int off = seed.getItem().get(AllCreativeCraftingItems.SEED_GROWTH).grown();
        seed.tick();
        int on = seed.getItem().get(AllCreativeCraftingItems.SEED_GROWTH).grown();
        clear(helper);
        helper.assertTrue(off == 0 && on == 1, "grew to " + off + " while off, then to " + on);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void passThroughTransformation(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.COBWEB);
        follows(helper, CreativeCraftingConfig.PASS_THROUGH_TRANSFORMATION, "minecraft:charcoal", "#minecraft:coals",
                () -> transforms(helper, Items.CHARCOAL));
    }

    /** Below the world, where the recipe for iron blocks works. */
    @GameTest(template = EMPTY)
    public static void voidTransformation(GameTestHelper helper) {
        follows(helper, CreativeCraftingConfig.VOID_TRANSFORMATION, "minecraft:iron_block", "#c:storage_blocks/iron",
                () -> {
                    ItemEntity item = add(helper, below(helper), new ItemStack(Items.IRON_BLOCK));
                    ItemTransformation.onEntityTick(new EntityTickEvent.Post(item));
                    boolean transformed = item.isRemoved();
                    clear(helper);
                    return transformed;
                });
    }

    @GameTest(template = EMPTY)
    public static void itemExplosion(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), Blocks.OBSIDIAN);
        // Both ingredients, so that whitelists work.
        follows(helper, CreativeCraftingConfig.ITEM_EXPLOSION, List.of("minecraft:coal_block", "minecraft:gunpowder"),
                List.of("#c:storage_blocks/coal", "#c:gunpowders"), true, () -> {
                    add(helper, MIDDLE, new ItemStack(Items.COAL_BLOCK, 2));
                    add(helper, MIDDLE, new ItemStack(Items.GUNPOWDER));
                    explode(helper, Level.ExplosionInteraction.NONE);
                    boolean transformed = items(helper).stream().anyMatch(item -> item.getItem().is(Items.DIAMOND));
                    clear(helper);
                    return transformed;
                });
    }

    @GameTest(template = EMPTY)
    public static void blockExplosion(GameTestHelper helper) {
        follows(helper, CreativeCraftingConfig.BLOCK_EXPLOSION, List.of("minecraft:oak_log"),
                List.of("#minecraft:logs"), true, () -> {
                    helper.setBlock(MIDDLE, Blocks.OAK_LOG);
                    explode(helper, Level.ExplosionInteraction.BLOCK);
                    boolean transformed = helper.getBlockState(MIDDLE).is(Blocks.BASALT);
                    clear(helper);
                    return transformed;
                });
    }

    @GameTest(template = EMPTY)
    public static void lightning(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), Blocks.OBSIDIAN);
        follows(helper, CreativeCraftingConfig.ITEM_LIGHTNING, List.of("minecraft:copper_ingot", "minecraft:redstone"),
                List.of("#c:ingots/copper", "#c:dusts/redstone"), false, () -> {
                    add(helper, MIDDLE, new ItemStack(Items.COPPER_INGOT, 2));
                    add(helper, MIDDLE, new ItemStack(Items.REDSTONE));
                    strike(helper);
                    boolean transformed = items(helper).stream()
                            .anyMatch(item -> item.getItem().is(AllItems.ELECTRON_TUBE.get()));
                    clear(helper);
                    return transformed;
                });
        follows(helper, CreativeCraftingConfig.BLOCK_LIGHTNING, List.of("minecraft:sand"), List.of("#minecraft:sand"),
                false, () -> {
                    helper.setBlock(MIDDLE.below(), Blocks.SAND);
                    strike(helper);
                    return helper.getBlockState(MIDDLE.below()).is(Blocks.GLASS);
                });
        follows(helper, CreativeCraftingConfig.ENTITY_LIGHTNING, List.of("minecraft:zombie"),
                List.of("#minecraft:zombies"), true, () -> {
                    Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, MIDDLE);
                    LightningTransformation.onStruck(new EntityStruckByLightningEvent(zombie,
                            EntityType.LIGHTNING_BOLT.create(helper.getLevel())));
                    boolean transformed = zombie.isRemoved();
                    helper.killAllEntities();
                    return transformed;
                });
    }

    private static void strike(GameTestHelper helper) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        bolt.moveTo(helper.absolutePos(MIDDLE).getBottomCenter());
        LightningTransformation.onStrike(helper.getLevel(), bolt);
    }

    @GameTest(template = EMPTY)
    public static void resonance(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.BELL);
        follows(helper, CreativeCraftingConfig.ITEM_RESONANCE, List.of("minecraft:bread"), List.of("#c:foods/bread"),
                false, () -> {
                    add(helper, MIDDLE.east(), new ItemStack(Items.BREAD));
                    Resonance.onBell(helper.getLevel(), helper.absolutePos(MIDDLE));
                    boolean transformed = items(helper).stream().anyMatch(item -> item.getItem().is(Items.COOKIE));
                    clear(helper);
                    return transformed;
                });
        follows(helper, CreativeCraftingConfig.ENTITY_RESONANCE, List.of("minecraft:cow"), List.of("minecraft:cow"),
                true, () -> {
                    Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE.east());
                    Resonance.onBell(helper.getLevel(), helper.absolutePos(MIDDLE));
                    boolean transformed = cow.isRemoved();
                    helper.killAllEntities();
                    return transformed;
                });
    }

    @GameTest(template = EMPTY)
    public static void blockResonance(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.BELL);
        CreativeCraftingConfig.BLOCK_RESONANCE_RANGE.set(2.);
        try {
            helper.assertTrue(cracks(helper, MIDDLE.east(2)), "doesn't follow range");
        } finally {
            CreativeCraftingConfig.BLOCK_RESONANCE_RANGE.set(1.);
        }
        follows(helper, CreativeCraftingConfig.BLOCK_RESONANCE, List.of("minecraft:stone_bricks"),
                List.of("#minecraft:stone_bricks"), true, () -> cracks(helper, MIDDLE.east()));
    }

    private static boolean cracks(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.STONE_BRICKS);
        Resonance.onBell(helper.getLevel(), helper.absolutePos(MIDDLE));
        return helper.getBlockState(pos).is(Blocks.CRACKED_STONE_BRICKS);
    }

    @GameTest(template = EMPTY)
    public static void entityExplosion(GameTestHelper helper) {
        follows(helper, CreativeCraftingConfig.ENTITY_EXPLOSION, List.of("minecraft:slime"), List.of("minecraft:slime"),
                true, () -> {
                    Mob slime = helper.spawnWithNoFreeWill(EntityType.SLIME, MIDDLE);
                    explode(helper, Level.ExplosionInteraction.NONE);
                    boolean transformed = helper.getEntities(EntityType.MAGMA_CUBE).stream().anyMatch(Mob::isAlive);
                    helper.killAllEntities();
                    return transformed;
                });
    }

    @GameTest(template = EMPTY)
    public static void entityPassThrough(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.COBWEB);
        follows(helper, CreativeCraftingConfig.ENTITY_PASS_THROUGH_TRANSFORMATION, List.of("minecraft:spider"),
                List.of("#minecraft:arthropod"), true, () -> {
                    Mob spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, MIDDLE);
                    EntityTransformation.onEntityTick(new EntityTickEvent.Post(spider));
                    boolean transformed = spider.isRemoved();
                    helper.killAllEntities();
                    return transformed;
                });
    }

    /** The rest is in {@link SolarTests} and {@link DripstoneTests}. */
    @GameTest(template = EMPTY)
    public static void solarAndDripstoneTransformation(GameTestHelper helper) {
        follows(helper, CreativeCraftingConfig.SOLAR_TRANSFORMATION, "minecraft:oak_sapling", "#minecraft:saplings",
                false, () -> !TransformationRecipe.findAll(AllCreativeCraftingRecipes.SOLAR_TRANSFORMATION,
                        new ItemStack(Items.OAK_SAPLING), helper.getLevel()).isEmpty());
        follows(helper, CreativeCraftingConfig.DRIPSTONE_TRANSFORMATION, "minecraft:flint", null, true,
                () -> !TransformationRecipe.findAll(AllCreativeCraftingRecipes.DRIPSTONE_TRANSFORMATION,
                        new ItemStack(Items.FLINT), helper.getLevel()).isEmpty());
    }

    /** The rest is in {@link LunarTests}, as it only works at night. */
    @GameTest(template = EMPTY)
    public static void lunarTransformation(GameTestHelper helper) {
        var type = AllCreativeCraftingRecipes.LUNAR_TRANSFORMATION;
        follows(helper, CreativeCraftingConfig.LUNAR_TRANSFORMATION, "minecraft:prismarine", null, false, () ->
                !TransformationRecipe.findAll(type, new ItemStack(Items.PRISMARINE), helper.getLevel()).isEmpty());
        var recipe = (LunarTransformationRecipe) TransformationRecipe
                .findAll(type, new ItemStack(Items.PRISMARINE), helper.getLevel()).getFirst();
        helper.assertTrue(recipe.time() == 1200, "wrong time by default");
        CreativeCraftingConfig.LUNAR_DEFAULT_TIME.set(300);
        int time = recipe.time();
        CreativeCraftingConfig.LUNAR_DEFAULT_TIME.set(1200);
        helper.assertTrue(time == 300, "doesn't follow defaultTime");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void rolling(GameTestHelper helper) {
        helper.setBlock(MIDDLE.above(), AllBlocks.CRUSHING_WHEEL.getDefaultState());
        BlockPos belt = helper.absolutePos(MIDDLE);
        // Create attaches behaviours in the first tick.
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(RollingWheelBehaviour.above(helper.getLevel(), belt) != null,
                    "belts don't find the wheel");
            whileOff(CreativeCraftingConfig.ROLLING, () -> helper.assertTrue(
                    RollingWheelBehaviour.above(helper.getLevel(), belt) == null, "belts still find the wheel"));
            helper.succeed();
        });
    }

    /** A beam has nowhere to go but its beacon, which takes a while to turn on, so this uses the recipes alone. */
    @GameTest(template = EMPTY)
    public static void beaconTransformation(GameTestHelper helper) {
        var type = AllCreativeCraftingRecipes.BEACON_TRANSFORMATION;
        follows(helper, CreativeCraftingConfig.BEACON_TRANSFORMATION, "minecraft:quartz", "#c:gems", () ->
                !TransformationRecipe
                        .findAll(type, new ItemStack(Items.QUARTZ), helper.getLevel()).isEmpty());
    }

    @BeforeBatch(batch = HEIGHT_BATCH)
    public static void setHeights(ServerLevel level) {
        CreativeCraftingConfig.BEACON_LEVITATION_HEIGHT.set(BEACON_HEIGHT);
        CreativeCraftingConfig.PASS_THROUGH_LEVITATION_HEIGHT.set(PASS_THROUGH_HEIGHT);
        CreativeCraftingConfig.VOID_LEVITATION_HEIGHT.set(VOID_HEIGHT);
        CreativeCraftingConfig.BEACON_HOVER_TIME.set(BEACON_HOVER_TIME);
    }

    @AfterBatch(batch = HEIGHT_BATCH)
    public static void resetHeights(ServerLevel level) {
        for (var height : List.of(CreativeCraftingConfig.BEACON_LEVITATION_HEIGHT,
                CreativeCraftingConfig.PASS_THROUGH_LEVITATION_HEIGHT, CreativeCraftingConfig.VOID_LEVITATION_HEIGHT))
            height.set(height.getDefault());
        CreativeCraftingConfig.BEACON_HOVER_TIME.set(CreativeCraftingConfig.BEACON_HOVER_TIME.getDefault());
    }

    /** Charcoal becomes diamonds in small flowers, and those levitate. Then they have to drop as usual. */
    @GameTest(template = EMPTY, batch = HEIGHT_BATCH, timeoutTicks = 500)
    public static void passThroughHeight(GameTestHelper helper) {
        clearSky(helper);
        helper.setBlock(MIDDLE.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(MIDDLE, Blocks.DANDELION);
        double start = helper.absolutePos(MIDDLE).getY();
        add(helper, MIDDLE, new ItemStack(Items.CHARCOAL));
        helper.runAfterDelay(225, () -> assertHeight(helper, Items.DIAMOND, start, PASS_THROUGH_HEIGHT, true));
        helper.runAfterDelay(400, () -> {
            assertHeight(helper, Items.DIAMOND, start, 0, false);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = HEIGHT_BATCH, timeoutTicks = 500)
    public static void beaconHeight(GameTestHelper helper) {
        clearSky(helper);
        BlockPos.betweenClosed(MIDDLE.offset(-1, -1, -1), MIDDLE.offset(1, -1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.IRON_BLOCK));
        helper.setBlock(MIDDLE, Blocks.BEACON);
        double start = helper.absolutePos(MIDDLE).getY() + 5;
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(items(helper).isEmpty(), "got " + items(helper));
            add(helper, MIDDLE.above(5), new ItemStack(Items.QUARTZ));
        });
        helper.runAfterDelay(240, () -> {
            assertHeight(helper, Items.AMETHYST_SHARD, start, BEACON_HEIGHT, true);
        });
        // Longer than the default.
        helper.runAfterDelay(290, () -> assertHeight(helper, Items.AMETHYST_SHARD, start, BEACON_HEIGHT, true));
        helper.runAfterDelay(320, () -> {
            helper.assertTrue(items(helper).size() == 1 && !items(helper).getFirst().isNoGravity(), "didn't drop");
            clear(helper);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = HEIGHT_BATCH, timeoutTicks = 500)
    public static void voidHeight(GameTestHelper helper) {
        clearSky(helper);
        double start = helper.getLevel().getMinBuildHeight();
        BlockPos ground = helper.absolutePos(MIDDLE).atY((int) start);
        BlockPos.betweenClosed(ground, ground.above(VOID_HEIGHT + 2)).forEach(pos ->
                helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        add(helper, below(helper), new ItemStack(Items.IRON_BLOCK));
        helper.runAfterDelay(300, () -> {
            assertHeight(helper, Items.NETHERITE_SCRAP, start, VOID_HEIGHT, true);
            clear(helper);
            helper.succeed();
        });
    }

    private static void assertHeight(GameTestHelper helper, Item expected, double start, int height, boolean floats) {
        ItemEntity item = items(helper).stream().filter(entity -> entity.getItem().is(expected)).findFirst()
                .orElse(null);
        helper.assertTrue(item != null, "got " + items(helper));
        double up = item.getY() - start;
        helper.assertTrue(item.isNoGravity() == floats && Math.abs(up - height) < 1
                // Gravity still adds up between the ticks in which items that lie still move.
                && (floats ? Math.abs(item.getDeltaMovement().y) < .1 : item.onGround()), "is " + up + " blocks up, not " + height);
    }

    private static void follows(GameTestHelper helper, Section<Item> section, String id, String tag,
            BooleanSupplier works) {
        follows(helper, section, id, tag, true, works);
    }

    private static void follows(GameTestHelper helper, Section<Item> section, String id, String tag, boolean last,
            BooleanSupplier works) {
        follows(helper, section, List.of(id), tag == null ? List.of(id) : List.of(tag), last, works);
    }

    private static void follows(GameTestHelper helper, Section<?> section, List<String> ids, List<String> tags,
            boolean last, BooleanSupplier works) {
        Filter<?> filter = section.inputs();
        try {
            helper.assertTrue(works.getAsBoolean(), "doesn't work by default");
            whileOff(section, () -> helper.assertFalse(works.getAsBoolean(), "works while it is off"));
            helper.assertTrue(works.getAsBoolean(), "doesn't work once it is back on");
            for (List<String> list : List.of(ids, tags)) {
                filter.list.set(list);
                helper.assertFalse(works.getAsBoolean(), "works with " + list + " in the blacklist");
                filter.mode.set(ListMode.WHITELIST);
                helper.assertTrue(works.getAsBoolean(), "doesn't work with " + list + " in the whitelist");
                filter.mode.set(ListMode.BLACKLIST);
            }
            filter.list.set(List.of("minecraft:stick"));
            helper.assertTrue(works.getAsBoolean(), "doesn't work with something else in the blacklist");
            filter.mode.set(ListMode.WHITELIST);
            helper.assertFalse(works.getAsBoolean(), "works with only something else in the whitelist");
        } finally {
            filter.mode.set(ListMode.BLACKLIST);
            filter.list.set(List.of());
        }
        if (last)
            helper.succeed();
    }

    private static void whileOff(Section<?> section, Runnable check) {
        section.enabled().set(false);
        try {
            check.run();
        } finally {
            section.enabled().set(true);
        }
    }

    private static boolean transforms(GameTestHelper helper, Item item) {
        Vec3 pos = helper.absolutePos(MIDDLE).getCenter();
        boolean transformed = ItemTransformation.transform(helper.getLevel(), new ItemStack(item), pos, pos, Vec3.ZERO,
                null);
        clear(helper);
        return transformed;
    }

    private static void explode(GameTestHelper helper, Level.ExplosionInteraction interaction) {
        Vec3 pos = helper.absolutePos(MIDDLE).getCenter().add(0, .8, 0);
        // Too weak to reach the button next to the test.
        helper.getLevel().explode(null, pos.x, pos.y, pos.z, 1.2f, interaction);
    }

    private static BlockPos below(GameTestHelper helper) {
        int down = helper.getLevel().getMinBuildHeight() - 5 - helper.absolutePos(MIDDLE).getY();
        return MIDDLE.above(down);
    }

    private static ItemEntity add(GameTestHelper helper, BlockPos at, ItemStack stack) {
        Vec3 pos = helper.absolutePos(at).getBottomCenter();
        ItemEntity item = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    /** The test's barrier roof can be in the way. */
    private static void clearSky(GameTestHelper helper) {
        BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, PASS_THROUGH_HEIGHT + 3, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
    }

    private static List<ItemEntity> items(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds
                .setMinY(helper.getLevel().getMinBuildHeight() - 100).setMaxY(bounds.maxY + PASS_THROUGH_HEIGHT + 5));
    }

    private static void clear(GameTestHelper helper) {
        items(helper).forEach(Entity::discard);
    }
}
