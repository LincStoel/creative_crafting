package com.lincstoel.creativecrafting.screenshots;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.compat.jei.AnvilPressingCategory;
import com.lincstoel.creativecrafting.compat.jei.BlockLunarCategory;
import com.lincstoel.creativecrafting.compat.jei.ExplosionCategory;
import com.lincstoel.creativecrafting.compat.jei.LightningCategory;
import com.lincstoel.creativecrafting.compat.jei.MobTransformationCategory;
import com.lincstoel.creativecrafting.compat.jei.ResonanceCategory;
import com.lincstoel.creativecrafting.compat.jei.TransformationCategory;
import com.lincstoel.creativecrafting.crystallization.CrystallizationRecipe;
import com.lincstoel.creativecrafting.crystallization.SeedGrowth;
import com.lincstoel.creativecrafting.transformation.Exposure;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllFluids;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity.CasingType;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Shoots what GameTests can't see. The {@code screenshots} run (gradlew runScreenshots) starts a client that makes a
 * new flat world, builds the stages below in it, saves each of {@link #SHOTS} to run-screenshots/screenshots and quits.
 */
@EventBusSubscriber(modid = CreativeCrafting.MOD_ID, value = Dist.CLIENT)
public final class ScreenshotTour {
    private static final boolean ENABLED = Boolean.getBoolean("creative_crafting.screenshots");
    private static final String WORLD = "screenshots";
    private static final int GIVE_UP_AFTER = 20 * 150;

    /** The west ends of the belts, on the flat world's surface. */
    private static final BlockPos ANDESITE_STAGE = new BlockPos(0, -60, 0);
    private static final BlockPos BRASS_STAGE = new BlockPos(24, -60, 0);
    private static final int BELT_LENGTH = 9;
    /** Fans that blow east through honey and, further south, chocolate and sand. */
    private static final BlockPos FAN_STAGE = new BlockPos(48, -60, 0);
    private static final int FAN_SPACING = 4;
    /** A pool behind glass with seed crystals in it. */
    private static final BlockPos POOL_STAGE = new BlockPos(72, -60, 0);
    /** A weighted ejector that launches quartz east through the beam of a beacon. */
    private static final BlockPos BEACON_STAGE = new BlockPos(96, -60, 0);
    /** The same with a nether portal. */
    private static final BlockPos PORTAL_STAGE = new BlockPos(120, -60, 0);

    /** Depots with incomplete items. */
    private static final BlockPos DEPOT_STAGE = new BlockPos(144, -60, 0);
    private static final int DEPOTS_PER_ROW = 7;
    /** Wet sponges in the sun, and flint below dripstone. */
    private static final BlockPos SUN_STAGE = new BlockPos(168, -60, 0);

    /** A view from one point of a stage to another, relative to its belt's west end, after {@code delay} ticks. */
    private record Shot(String name, BlockPos stage, Vec3 camera, Vec3 target, int delay) {}

    private static final List<Shot> SHOTS = List.of(
            new Shot("1_overview", ANDESITE_STAGE, new Vec3(9.5, 3.6, 5.5), new Vec3(4.3, 1.3, .5), 100),
            new Shot("2_side", ANDESITE_STAGE, new Vec3(4.5, 1.5, 5), new Vec3(4.5, 1.5, .5), 20),
            new Shot("3_closeup", ANDESITE_STAGE, new Vec3(7.2, 1.9, 2.4), new Vec3(4.8, 1, .5), 20),
            new Shot("4_shaft_side", ANDESITE_STAGE, new Vec3(8.5, 3.6, -4.5), new Vec3(4.5, 1.6, 0), 20),
            new Shot("5_brass", BRASS_STAGE, new Vec3(7.2, 1.9, 2.4), new Vec3(4.8, 1, .5), 60),
            new Shot("6_spraying", FAN_STAGE, new Vec3(6.5, 5, 9), new Vec3(4, 1, 2.5), 100),
            new Shot("6_sandblasting", FAN_STAGE.south(2 * FAN_SPACING), new Vec3(6.5, 3.5, 5), new Vec3(4, 1, .5), 20),
            new Shot("8_crystallization", POOL_STAGE, new Vec3(1.5, 2.2, 5), new Vec3(1.5, .6, 1), 60),
            new Shot("9_beacon", BEACON_STAGE, new Vec3(4, 5, 14), new Vec3(4, 5, .5), 240),
            new Shot("9_portal", PORTAL_STAGE, new Vec3(-3, 6, 13), new Vec3(4, 4.5, 1), 60),
            new Shot("9_incomplete_items", DEPOT_STAGE, new Vec3(3.5, 3.2, 7.5), new Vec3(3.5, .8, 2.2), 60),
            new Shot("9_incomplete_items_north", DEPOT_STAGE, new Vec3(3.5, 3.2, -2.5), new Vec3(3.5, .8, 2.2), 20),
            new Shot("9_sun", SUN_STAGE, new Vec3(3.5, 2.4, 5.5), new Vec3(3.5, .8, .5), 60));

    private static final ResourceLocation SEQUENCED_ASSEMBLY = Create.asResource("sequenced_assembly");

    /** Shots of JEI pages after those. The ones of anvil pressing are spread over its animation. */
    private static final List<Runnable> JEI_PAGES = List.of(
            JeiPages::openAnvilPressing, JeiPages::openAnvilPressing, JeiPages::openAnvilPressing,
            () -> JeiPages.openSpraying(AllFluids.HONEY.get().getSource()),
            () -> JeiPages.openSpraying(AllFluids.CHOCOLATE.get().getSource()),
            () -> JeiPages.openCrystallization(Fluids.WATER),
            () -> JeiPages.openCrystallization(Fluids.LAVA),
            () -> JeiPages.openCrystallization(AllFluids.HONEY.get().getSource()),
            JeiPages::openBeaconTransformation,
            JeiPages::openPassThroughTransformation,
            // These have their own pictures, except for the gateway, which has no block model.
            () -> JeiPages.openPassThroughTransformation(Blocks.NETHER_PORTAL),
            () -> JeiPages.openPassThroughTransformation(Blocks.END_PORTAL),
            () -> JeiPages.openPassThroughTransformation(Blocks.END_GATEWAY),
            ScreenshotTour::openSeedCrystals,
            JeiPages::openItemExplosion,
            // Often enough to see each of the sources.
            JeiPages::openItemExplosionWithSources, JeiPages::openItemExplosionWithSources,
            JeiPages::openItemExplosionWithSources,
            JeiPages::openBlockExplosion, JeiPages::openSandblasting,
            JeiPages::openVoidTransformation, JeiPages::openLargestVoidTransformation,
            ScreenshotTour::openIncompleteItems,
            // Often enough to see the longest name.
            () -> JeiPages.openRecipe(AnvilPressingCategory.ID, "anvil_pressing/bread"),
            () -> JeiPages.openRecipe(AnvilPressingCategory.ID, "anvil_pressing/bread"),
            () -> JeiPages.openRecipe(AnvilPressingCategory.ID, "anvil_pressing/bread"),
            () -> JeiPages.open(LightningCategory.ITEMS), () -> JeiPages.open(LightningCategory.ITEMS),
            () -> JeiPages.open(LightningCategory.BLOCKS), () -> JeiPages.open(LightningCategory.ENTITIES),
            () -> JeiPages.open(ResonanceCategory.ITEMS),
            () -> JeiPages.openRecipe(ResonanceCategory.ITEMS, "item_resonance/pumpkin_pie"),
            () -> JeiPages.open(ResonanceCategory.ENTITIES),
            () -> JeiPages.open(TransformationCategory.LUNAR),
            () -> JeiPages.openRecipe(TransformationCategory.LUNAR, "lunar_transformation/book"),
            () -> JeiPages.openRecipe(SEQUENCED_ASSEMBLY, "sequenced_assembly/brick"),
            () -> JeiPages.openRecipe(SEQUENCED_ASSEMBLY, "sequenced_assembly/slime_ball"),
            () -> JeiPages.openRecipe(SEQUENCED_ASSEMBLY, "sequenced_assembly/experience_bottle"),
            () -> JeiPages.openRecipe(ResonanceCategory.ITEMS, "item_resonance/golden_carrot"),
            () -> JeiPages.open(TransformationCategory.SOLAR),
            () -> JeiPages.openRecipe(TransformationCategory.SOLAR, "solar_transformation/orange_dye"),
            () -> JeiPages.open(TransformationCategory.DRIPSTONE), () -> JeiPages.open(TransformationCategory.DRIPSTONE),
            () -> JeiPages.open(BlockLunarCategory.ID),
            () -> JeiPages.open(ResonanceCategory.BLOCKS), () -> JeiPages.open(ExplosionCategory.ENTITIES),
            () -> JeiPages.open(MobTransformationCategory.BEACON),
            () -> JeiPages.open(MobTransformationCategory.PASS_THROUGH),
            () -> JeiPages.open(MobTransformationCategory.LUNAR),
            () -> JeiPages.openRecipe(AnvilPressingCategory.ID, "conditions/specific_first"),
            ScreenshotTour::openExposedItems,
            // The same with their tooltips.
            () -> {
                JeiPages.openRecipe(AnvilPressingCategory.ID, "conditions/specific_first");
                pointAt(370, 315);
            },
            () -> {
                openExposedItems();
                pointAt(560, 105);
            });
    private static final int JEI_DELAY = 20;
    /** Only shots whose names match this are taken, to look at a few quickly. */
    private static final Pattern ONLY =
            Pattern.compile(System.getenv().getOrDefault("CREATIVE_CRAFTING_SHOTS", ".*"));

    private static volatile long builtAt = -1;
    private static boolean creating;
    private static int clientTicks, shot, waited;

    private ScreenshotTour() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!ENABLED || !(event.getEntity() instanceof ServerPlayer player))
            return;
        player.setGameMode(GameType.SPECTATOR);
        ServerLevel level = player.serverLevel();
        level.setDayTime(4000);
        buildStage(level, ANDESITE_STAGE);
        buildStage(level, BRASS_STAGE);
        buildFan(level, FAN_STAGE, fluid(AllFluids.HONEY.get().getSource()), new ItemStack(Items.APPLE, 64));
        buildFan(level, FAN_STAGE.south(FAN_SPACING), fluid(AllFluids.CHOCOLATE.get().getSource()),
                new ItemStack(Items.SWEET_BERRIES, 64));
        buildFan(level, FAN_STAGE.south(2 * FAN_SPACING), Blocks.SAND.defaultBlockState(),
                AllItems.ROSE_QUARTZ.asStack(64));
        buildPool(level, POOL_STAGE);
        buildBeacon(level, BEACON_STAGE);
        buildPortal(level, PORTAL_STAGE);
        buildDepots(level, DEPOT_STAGE);
        buildSun(level, SUN_STAGE);
        builtAt = level.getGameTime();
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!ENABLED || builtAt < 0 || !(event.getLevel() instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD)
            return;
        long age = level.getGameTime() - builtAt;
        for (BlockPos stage : List.of(ANDESITE_STAGE, BRASS_STAGE)) {
            if (age == 2) {
                setSpeed(level, stage.north(), 32);
                setSpeed(level, wheel(stage).north(2), -64);
                if (stage.equals(BRASS_STAGE) && level.getBlockEntity(stage.east(4)) instanceof BeltBlockEntity belt)
                    belt.setCasingType(CasingType.BRASS);
            }
            if (age > 10 && age % 70 == 0)
                feed(level, stage);
        }
        if (age == 2) {
            setSpeed(level, FAN_STAGE.above(), 128);
            setSpeed(level, FAN_STAGE.south(FAN_SPACING).above(), 128);
            setSpeed(level, FAN_STAGE.south(2 * FAN_SPACING).above(), 128);
        }
        for (BlockPos ejector : List.of(BEACON_STAGE, PORTAL_STAGE)) {
            if (age == 2)
                setSpeed(level, ejector.north(), 64);
            if (age > 10 && age % 40 == 0) {
                BlockEntityBehaviour.get(level, ejector, DirectBeltInputBehaviour.TYPE)
                        .handleInsertion(new ItemStack(Items.QUARTZ), Direction.UP, false);
            }
        }
        // Whatever has come off the ends of the belts.
        level.getEntities(EntityType.ITEM, item -> item.onGround() && !item.isInWater()
                && item.getX() < SUN_STAGE.getX()).forEach(item -> item.discard());
    }

    /** A belt running east with a wheel over its middle, both driven by motors behind them. */
    private static void buildStage(ServerLevel level, BlockPos west) {
        BlockPos east = west.east(BELT_LENGTH - 1);
        var shaft = AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.Z);
        var motor = AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.SOUTH);
        for (BlockPos pos : BlockPos.betweenClosed(west.offset(-3, -1, -5), east.offset(3, -1, 4)))
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(west, shaft);
        level.setBlockAndUpdate(east, shaft);
        BeltConnectorItem.createBelts(level, west, east);
        level.setBlockAndUpdate(west.north(), motor);
        BlockPos wheel = wheel(west);
        level.setBlockAndUpdate(wheel, AllBlocks.CRUSHING_WHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Axis.Z));
        level.setBlockAndUpdate(wheel.north(), shaft);
        level.setBlockAndUpdate(wheel.north(2), motor);
    }

    /** A motor, a fan, what it blows through behind glass and iron bars, and a depot with items, from west to east. */
    private static void buildFan(ServerLevel level, BlockPos west, BlockState catalyst, ItemStack items) {
        for (BlockPos pos : BlockPos.betweenClosed(west.offset(-2, -1, -2), west.offset(10, -1, 2)))
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        BlockPos motor = west.above();
        BlockPos pool = motor.east(2);
        level.setBlockAndUpdate(pool.below(), Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(pool.north(), Blocks.GLASS.defaultBlockState());
        level.setBlockAndUpdate(pool.south(), Blocks.GLASS.defaultBlockState());
        level.setBlockAndUpdate(pool.east(), Blocks.IRON_BARS.defaultBlockState());
        level.setBlockAndUpdate(pool.west(), AllBlocks.ENCASED_FAN.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(pool, catalyst);
        BlockPos depot = west.east(5);
        level.setBlockAndUpdate(depot, AllBlocks.DEPOT.getDefaultState());
        BlockEntityBehaviour.get(level, depot, DirectBeltInputBehaviour.TYPE)
                .handleInsertion(items, Direction.UP, false);
    }

    private static BlockState fluid(Fluid fluid) {
        return fluid.defaultFluidState().createLegacyBlock();
    }

    private static void buildBeacon(ServerLevel level, BlockPos ejector) {
        BlockPos beacon = ejector.east(4);
        buildEjector(level, ejector);
        for (BlockPos pos : BlockPos.betweenClosed(beacon.offset(-1, -1, -1), beacon.offset(1, -1, 1)))
            level.setBlockAndUpdate(pos, Blocks.IRON_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(beacon, Blocks.BEACON.defaultBlockState());
    }

    private static void buildPortal(ServerLevel level, BlockPos ejector) {
        buildEjector(level, ejector);
        for (BlockPos pos : BlockPos.betweenClosed(ejector.offset(4, -1, -1), ejector.offset(4, 8, 2)))
            level.setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState());
        for (BlockPos pos : BlockPos.betweenClosed(ejector.offset(4, 0, 0), ejector.offset(4, 7, 1)))
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        PortalShape.findEmptyPortalShape(level, ejector.east(4), Axis.Z).orElseThrow().createPortalBlocks();
    }

    private static void buildEjector(ServerLevel level, BlockPos ejector) {
        for (BlockPos pos : BlockPos.betweenClosed(ejector.offset(-2, -1, -3), ejector.offset(10, -1, 3)))
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(ejector, AllBlocks.WEIGHTED_EJECTOR.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        ((EjectorBlockEntity) level.getBlockEntity(ejector)).setTarget(8, 0);
        level.setBlockAndUpdate(ejector.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
    }

    private static void buildPool(ServerLevel level, BlockPos corner) {
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-1, -1, -1), corner.offset(3, -1, 3)))
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-1, 0, 0), corner.offset(3, 0, 2)))
            level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(0, 0, 1), corner.offset(2, 0, 1)))
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        // One that is still growing by the time of the shot.
        var recipe = CrystallizationRecipe.all(level).stream()
                .filter(holder -> holder.value().fluids().contains(Fluids.WATER) && holder.value().time() >= 1200)
                .findFirst().orElseThrow();
        for (int x = 0; x < 3; x++)
            level.addFreshEntity(new ItemEntity(level, corner.getX() + x + .5, corner.getY() + .5, corner.getZ() + 1.5,
                    CrystallizationRecipe.seed(recipe, 1), 0, 0, 0));
    }

    /** A chest with a seed crystal of every recipe at some stage of its growth, each followed by its result. */
    private static void openSeedCrystals() {
        Minecraft mc = Minecraft.getInstance();
        var chest = new SimpleContainer(54);
        int slot = 0;
        for (var recipe : CrystallizationRecipe.all(mc.level)) {
            if (slot >= chest.getContainerSize())
                break;
            ItemStack seed = CrystallizationRecipe.seed(recipe, 1);
            seed.set(AllCreativeCraftingItems.SEED_GROWTH, new SeedGrowth(recipe.id(), slot % 9 + 1, 10));
            chest.setItem(slot++, seed);
            chest.setItem(slot++, recipe.value().getRollableResults().getFirst().getStack());
        }
        mc.setScreen(new ContainerScreen(ChestMenu.sixRows(0, mc.player.getInventory(), chest),
                mc.player.getInventory(), Component.literal("Seed crystals")));
    }

    /** What the recipes in src/gametest/resources that start with bedrock make, each with its incomplete item before it. */
    private static List<ItemStack> incompleteItems(Level level) {
        List<ItemStack> items = new ArrayList<>();
        for (var holder : level.getRecipeManager().getAllRecipesFor(
                AllRecipeTypes.SEQUENCED_ASSEMBLY.<RecipeWrapper, SequencedAssemblyRecipe>getType())) {
            if (!holder.value().getIngredient().test(new ItemStack(Items.BEDROCK)))
                continue;
            ItemStack incomplete = AllCreativeCraftingItems.INCOMPLETE_ITEM.toStack();
            incomplete.set(AllDataComponents.SEQUENCED_ASSEMBLY,
                    new SequencedAssemblyRecipe.SequencedAssembly(holder.id(), 1, .5f));
            items.add(incomplete);
            items.add(holder.value().resultPool.getFirst().getStack().copy());
        }
        return items;
    }

    private static void openIncompleteItems() {
        Minecraft mc = Minecraft.getInstance();
        var chest = new SimpleContainer(54);
        incompleteItems(mc.level).forEach(chest::addItem);
        mc.setScreen(new ContainerScreen(ChestMenu.sixRows(0, mc.player.getInventory(), chest),
                mc.player.getInventory(), Component.literal("Incomplete items")));
    }

    /** Rows of depots with those. */
    private static void buildDepots(ServerLevel level, BlockPos corner) {
        List<ItemStack> items = incompleteItems(level);
        for (int i = 0; i < items.size(); i += 2) {
            BlockPos depot = corner.offset(i / 2 % DEPOTS_PER_ROW, 0, i / 2 / DEPOTS_PER_ROW * 2);
            level.setBlockAndUpdate(depot, AllBlocks.DEPOT.getDefaultState());
            BlockEntityBehaviour.get(level, depot, DirectBeltInputBehaviour.TYPE)
                    .handleInsertion(items.get(i), Direction.UP, false);
        }
    }

    private static void buildSun(ServerLevel level, BlockPos corner) {
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-2, -1, -3), corner.offset(9, -1, 3)))
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        for (int i = 0; i < 3; i++)
            addItem(level, corner.east(i * 2), exposed(300 + 2600 * i));
        BlockPos tip = corner.offset(6, 2, 0);
        level.setBlockAndUpdate(tip.above(), Blocks.DRIPSTONE_BLOCK.defaultBlockState());
        for (Direction side : Direction.Plane.HORIZONTAL)
            level.setBlockAndUpdate(tip.above(2).relative(side), Blocks.GLASS.defaultBlockState());
        level.setBlockAndUpdate(tip.above(2), Blocks.LAVA.defaultBlockState());
        level.setBlockAndUpdate(tip, Blocks.POINTED_DRIPSTONE.defaultBlockState()
                .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN));
        addItem(level, tip.below(2), new ItemStack(Items.FLINT));
    }

    private static ItemStack exposed(int ticks) {
        ItemStack stack = new ItemStack(Items.WET_SPONGE);
        stack.set(AllCreativeCraftingItems.EXPOSURE, new Exposure(ticks, 6000));
        return stack;
    }

    private static void addItem(ServerLevel level, BlockPos pos, ItemStack stack) {
        level.addFreshEntity(new ItemEntity(level, pos.getX() + .5, pos.getY(), pos.getZ() + .5, stack, 0, 0, 0));
    }

    private static void openExposedItems() {
        Minecraft mc = Minecraft.getInstance();
        var chest = new SimpleContainer(54);
        for (int i = 0; i < 7; i++)
            chest.setItem(i, exposed(i * 999));
        mc.setScreen(new ContainerScreen(ChestMenu.sixRows(0, mc.player.getInventory(), chest),
                mc.player.getInventory(), Component.literal("Items that have been in the sun")));
    }

    /** In the window's pixels. Leaves the real mouse where it is. */
    private static void pointAt(double x, double y) {
        MouseHandler mouse = Minecraft.getInstance().mouseHandler;
        ObfuscationReflectionHelper.setPrivateValue(MouseHandler.class, mouse, x, "xpos");
        ObfuscationReflectionHelper.setPrivateValue(MouseHandler.class, mouse, y, "ypos");
    }

    private static BlockPos wheel(BlockPos stage) {
        return stage.offset(BELT_LENGTH / 2, 1, 0);
    }

    private static void setSpeed(ServerLevel level, BlockPos motor, int speed) {
        BlockEntityBehaviour.get(level, motor, ScrollValueBehaviour.TYPE).setValue(speed);
    }

    private static void feed(ServerLevel level, BlockPos stage) {
        BeltBlockEntity belt = (BeltBlockEntity) level.getBlockEntity(stage);
        BlockPos start = belt.getMovementFacing() == Direction.EAST ? stage : stage.east(BELT_LENGTH - 1);
        BlockEntityBehaviour.get(level, start, DirectBeltInputBehaviour.TYPE)
                .handleInsertion(new ItemStack(Items.IRON_INGOT, 2), Direction.UP, false);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED)
            return;
        Minecraft mc = Minecraft.getInstance();
        if (++clientTicks == GIVE_UP_AFTER) {
            CreativeCrafting.LOGGER.error("Screenshots: gave up before shot {}", shot);
            mc.stop();
        }
        if (mc.level == null) {
            if (!creating && mc.getOverlay() == null && mc.screen != null) {
                creating = true;
                createWorld(mc);
            }
            return;
        }
        if (builtAt < 0 || mc.player == null || shot >= SHOTS.size() + JEI_PAGES.size())
            return;
        if (!ONLY.matcher(name(shot)).matches()) {
            skip(mc);
            return;
        }
        if (shot >= SHOTS.size()) {
            shootJei(mc);
            return;
        }

        Shot current = SHOTS.get(shot);
        look(mc, current);
        // Hides what is above items as well.
        mc.options.hideGui = !current.stage().equals(SUN_STAGE);
        if (++waited < current.delay() || !mc.levelRenderer.hasRenderedAllSections())
            return;
        grab(mc, current.name());
    }

    private static void shootJei(Minecraft mc) {
        if (waited == 0)
            JEI_PAGES.get(shot - SHOTS.size()).run();
        if (++waited < JEI_DELAY)
            return;
        grab(mc, name(shot));
    }

    private static String name(int shot) {
        return shot < SHOTS.size() ? SHOTS.get(shot).name() : "7_jei_" + (shot - SHOTS.size() + 1);
    }

    private static void skip(Minecraft mc) {
        waited = 0;
        if (++shot == SHOTS.size() + JEI_PAGES.size())
            mc.stop();
    }

    /** Takes the current shot, and moves on to the next. */
    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                message -> CreativeCrafting.LOGGER.info("Screenshots: {}", message.getString()));
        skip(mc);
    }

    private static void look(Minecraft mc, Shot shot) {
        Vec3 camera = Vec3.atLowerCornerOf(shot.stage()).add(shot.camera());
        Vec3 d = shot.target().subtract(shot.camera());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        mc.player.moveTo(camera.x, camera.y - mc.player.getEyeHeight(), camera.z, yaw, pitch);
        mc.player.setDeltaMovement(Vec3.ZERO);
    }

    private static void createWorld(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        mc.options.hideGui = true;
        mc.options.tutorialStep = TutorialSteps.NONE;
        mc.options.renderDistance().set(6);
        mc.options.fov().set(60);
        // Left over from the last run, in this run's own game directory.
        if (new File(mc.gameDirectory, "saves/" + WORLD).exists()) {
            try (var access = mc.getLevelSource().createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                throw new IllegalStateException("Couldn't delete the last screenshot world", e);
            }
        }
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        mc.createWorldOpenFlows().createFreshLevel(WORLD,
                new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules,
                        WorldDataConfiguration.DEFAULT),
                new WorldOptions(0, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                mc.screen);
    }
}
