package com.lincstoel.creativecrafting.screenshots;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity.CasingType;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Shoots what GameTests can't see. The {@code screenshots} run (gradlew runScreenshots) starts a client that makes a
 * new flat world, builds the stages below in it, saves each of {@link #SHOTS} to run-screenshots/screenshots and quits.
 */
@EventBusSubscriber(modid = CreativeCrafting.MOD_ID, value = Dist.CLIENT)
public final class ScreenshotTour {
    private static final boolean ENABLED = Boolean.getBoolean("creative_crafting.screenshots");
    private static final String WORLD = "screenshots";
    private static final int GIVE_UP_AFTER = 20 * 90;

    /** The west ends of the belts, on the flat world's surface. */
    private static final BlockPos ANDESITE_STAGE = new BlockPos(0, -60, 0);
    private static final BlockPos BRASS_STAGE = new BlockPos(24, -60, 0);
    private static final int BELT_LENGTH = 9;

    /** A view from one point of a stage to another, relative to its belt's west end, after {@code delay} ticks. */
    private record Shot(String name, BlockPos stage, Vec3 camera, Vec3 target, int delay) {}

    private static final List<Shot> SHOTS = List.of(
            new Shot("1_overview", ANDESITE_STAGE, new Vec3(9.5, 3.6, 5.5), new Vec3(4.3, 1.3, .5), 100),
            new Shot("2_side", ANDESITE_STAGE, new Vec3(4.5, 1.5, 5), new Vec3(4.5, 1.5, .5), 20),
            new Shot("3_closeup", ANDESITE_STAGE, new Vec3(7.2, 1.9, 2.4), new Vec3(4.8, 1, .5), 20),
            new Shot("4_shaft_side", ANDESITE_STAGE, new Vec3(8.5, 3.6, -4.5), new Vec3(4.5, 1.6, 0), 20),
            new Shot("5_brass", BRASS_STAGE, new Vec3(7.2, 1.9, 2.4), new Vec3(4.8, 1, .5), 60));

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
        // Whatever has come off the ends of the belts.
        level.getEntities(EntityType.ITEM, item -> item.onGround()).forEach(item -> item.discard());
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
        if (builtAt < 0 || mc.player == null || shot >= SHOTS.size())
            return;

        Shot current = SHOTS.get(shot);
        look(mc, current);
        if (++waited < current.delay() || !mc.levelRenderer.hasRenderedAllSections())
            return;
        String file = current.name() + ".png";
        Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(),
                message -> CreativeCrafting.LOGGER.info("Screenshots: {}", message.getString()));
        waited = 0;
        if (++shot == SHOTS.size())
            mc.stop();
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
