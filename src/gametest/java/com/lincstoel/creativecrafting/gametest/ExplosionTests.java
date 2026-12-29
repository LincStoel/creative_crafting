package com.lincstoel.creativecrafting.gametest;

import com.google.gson.JsonParser;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Uses the recipes in src/gametest/resources. Any explosion makes diamonds and charcoal out of coal blocks and gunpowder,
 * and creepers and ghasts make blaze powder out of gunpowder. Any explosion turns oak logs into basalt and cobblestone
 * into andesite, but TNT turns cobblestone into flint and iron nuggets.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExplosionTests {
    private static final String EMPTY = "empty";
    private static final float RADIUS = 4;
    /** That of a wind charge. More could press the button that is next to each test, which breaks the run. */
    private static final float WIND_RADIUS = 1.2f;
    private static final BlockPos MIDDLE = new BlockPos(4, 1, 2);
    private static final BlockPos TARGET = MIDDLE.east();

    private ExplosionTests() {}

    @GameTest(template = EMPTY)
    public static void combinesManyItemsIntoMany(GameTestHelper helper) {
        floor(helper);
        // Enough for 5, split up, with a coal block to spare.
        addItem(helper, TARGET, Items.COAL_BLOCK, 7);
        addItem(helper, TARGET.east(), Items.COAL_BLOCK, 4);
        addItem(helper, TARGET.north(), Items.GUNPOWDER, 5);
        explode(helper, null);
        assertItems(helper, Items.DIAMOND, 5);
        assertItems(helper, Items.CHARCOAL, 10);
        assertItems(helper, Items.COAL_BLOCK, 0);
        assertItems(helper, Items.GUNPOWDER, 0);
        helper.succeed();
    }

    /** Hit by the same explosion, but on different sides of it. */
    @GameTest(template = EMPTY)
    public static void itemsFarApartDontCombine(GameTestHelper helper) {
        floor(helper);
        addItem(helper, MIDDLE.west(), Items.COAL_BLOCK, 2);
        addItem(helper, MIDDLE.east(), Items.GUNPOWDER, 1);
        explode(helper, null);
        assertItems(helper, Items.DIAMOND, 0);
        assertItems(helper, Items.COAL_BLOCK, 0);
        helper.succeed();
    }

    /** Ones going off together, as well as the one that made them. */
    @GameTest(template = EMPTY)
    public static void resultsSurviveMoreExplosions(GameTestHelper helper) {
        floor(helper);
        addItem(helper, TARGET, Items.GUNPOWDER, 3);
        explode(helper, creeper(helper));
        helper.runAfterDelay(20, () -> {
            explode(helper, null);
            assertItems(helper, Items.BLAZE_POWDER, 3);
        });
        helper.runAfterDelay(90, () -> {
            explode(helper, null);
            assertItems(helper, Items.BLAZE_POWDER, 3);
            helper.succeed();
        });
    }

    /** They would no longer survive, or the others would too. */
    @GameTest(template = EMPTY)
    public static void resultsDontMergeWithOtherItems(GameTestHelper helper) {
        floor(helper);
        addItem(helper, TARGET, Items.GUNPOWDER, 3);
        explode(helper, creeper(helper));
        ItemEntity result = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(),
                item -> item.isAlive() && item.getItem().is(Items.BLAZE_POWDER)).getFirst();
        result.setPos(helper.absolutePos(TARGET).getBottomCenter());
        result.setDeltaMovement(Vec3.ZERO);
        addItem(helper, TARGET, Items.BLAZE_POWDER, 5);
        // Items that lie still try to merge every 40 ticks.
        helper.runAfterDelay(80, () -> {
            assertItems(helper, Items.BLAZE_POWDER, 8);
            explode(helper, null);
            assertItems(helper, Items.BLAZE_POWDER, 3);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void resultsDontSurviveForever(GameTestHelper helper) {
        floor(helper);
        addItem(helper, TARGET, Items.GUNPOWDER, 3);
        explode(helper, creeper(helper));
        helper.runAfterDelay(110, () -> {
            explode(helper, null);
            assertItems(helper, Items.BLAZE_POWDER, 0);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void itemsNeedTheirSource(GameTestHelper helper) {
        floor(helper);
        addItem(helper, TARGET, Items.GUNPOWDER, 3);
        explode(helper, tnt(helper));
        assertItems(helper, Items.BLAZE_POWDER, 0);
        assertItems(helper, Items.GUNPOWDER, 0);
        helper.succeed();
    }

    /** What explodes is its fireball. */
    @GameTest(template = EMPTY)
    public static void ghastCountsAsSource(GameTestHelper helper) {
        floor(helper);
        addItem(helper, TARGET, Items.GUNPOWDER, 3);
        LargeFireball fireball = EntityType.FIREBALL.create(helper.getLevel());
        fireball.setOwner(EntityType.GHAST.create(helper.getLevel()));
        explode(helper, fireball);
        assertItems(helper, Items.BLAZE_POWDER, 3);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void wallsShieldItems(GameTestHelper helper) {
        floor(helper);
        BlockPos.betweenClosed(5, 1, 0, 5, 4, 4).forEach(pos -> helper.setBlock(pos, Blocks.OBSIDIAN));
        addItem(helper, new BlockPos(7, 1, 2), Items.GUNPOWDER, 3);
        explode(helper, creeper(helper));
        assertItems(helper, Items.GUNPOWDER, 3);
        assertItems(helper, Items.BLAZE_POWDER, 0);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void windChargesDoNothing(GameTestHelper helper) {
        floor(helper);
        addItem(helper, TARGET, Items.COAL_BLOCK, 2);
        addItem(helper, TARGET, Items.GUNPOWDER, 1);
        helper.setBlock(MIDDLE.west(), Blocks.OAK_LOG);
        Vec3 pos = center(helper);
        helper.getLevel().explode(null, pos.x, pos.y, pos.z, WIND_RADIUS, ExplosionInteraction.TRIGGER);
        assertItems(helper, Items.DIAMOND, 0);
        helper.assertBlockPresent(Blocks.OAK_LOG, MIDDLE.west());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void blockBecomesBlock(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(TARGET, Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Z));
        helper.setBlock(MIDDLE.west(), Blocks.BIRCH_PLANKS);
        explode(helper, null);
        helper.assertBlockPresent(Blocks.BASALT, TARGET);
        helper.assertBlockProperty(TARGET, RotatedPillarBlock.AXIS, Axis.Z);
        helper.assertBlockPresent(Blocks.AIR, MIDDLE.west());
        assertItems(helper, Items.OAK_LOG, 0);
        helper.succeed();
    }

    /** With real TNT. Its recipe comes before the one for any explosion. */
    @GameTest(template = EMPTY)
    public static void blockBecomesItems(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(TARGET, Blocks.COBBLESTONE);
        PrimedTnt tnt = tnt(helper);
        tnt.setFuse(5);
        helper.getLevel().addFreshEntity(tnt);
        helper.runAfterDelay(10, () -> {
            helper.assertBlockPresent(Blocks.AIR, TARGET);
            assertItems(helper, Items.FLINT, 3);
            assertItems(helper, Items.IRON_NUGGET, 1);
            assertItems(helper, Items.COBBLESTONE, 0);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void otherSourcesUseGeneralRecipe(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(TARGET, Blocks.COBBLESTONE);
        explode(helper, creeper(helper));
        helper.assertBlockPresent(Blocks.ANDESITE, TARGET);
        assertItems(helper, Items.FLINT, 0);
        helper.succeed();
    }

    /** As with creepers when mobGriefing is off. */
    @GameTest(template = EMPTY)
    public static void harmlessExplosionsLeaveBlocks(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(TARGET, Blocks.OAK_LOG);
        addItem(helper, MIDDLE.west(), Items.GUNPOWDER, 1);
        Vec3 pos = center(helper);
        helper.getLevel().explode(creeper(helper), pos.x, pos.y, pos.z, RADIUS, ExplosionInteraction.NONE);
        helper.assertBlockPresent(Blocks.OAK_LOG, TARGET);
        assertItems(helper, Items.BLAZE_POWDER, 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String stick = "{'item': 'minecraft:stick'}";
        String paper = "{'id': 'minecraft:paper'}";
        String items = "'type': 'creative_crafting:item_explosion', 'ingredients': [" + stick + "], 'results': [" + paper + "]";
        String block = "'type': 'creative_crafting:block_explosion', 'block': 'minecraft:stone'";
        String toBlock = ", 'result_block': 'minecraft:dirt'";
        String toItems = ", 'results': [" + paper + "]";
        for (String source : List.of("", ", 'source': 'minecraft:tnt'", ", 'source': ['minecraft:tnt', 'minecraft:creeper']",
                ", 'source': '#minecraft:skeletons'")) {
            assertSurvivesNetwork(helper, items + source);
            assertSurvivesNetwork(helper, block + toBlock + source);
            assertSurvivesNetwork(helper, block + toItems + source);
        }
        assertInvalid(helper, items + ", 'source': 'minecraft:nothing'", "an unknown source");
        assertInvalid(helper, items + ", 'source': []", "an empty list of sources");
        assertInvalid(helper, block, "no result");
        assertInvalid(helper, block + toBlock + toItems, "both kinds of results");
        assertInvalid(helper, block + ", 'result_block': 'minecraft:air'", "air as a result");
        assertInvalid(helper, "'type': 'creative_crafting:block_explosion', 'block': 'minecraft:air'" + toBlock, "air");
        helper.succeed();
    }

    private static void assertInvalid(GameTestHelper helper, String json, String what) {
        helper.assertTrue(parse(helper, json).isError(), what + " was accepted");
    }

    private static void assertSurvivesNetwork(GameTestHelper helper, String json) {
        Recipe<?> recipe = parse(helper, json).getOrThrow();
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        Recipe.STREAM_CODEC.encode(buffer, recipe);
        Recipe<?> received = Recipe.STREAM_CODEC.decode(buffer);
        helper.assertTrue(received.getClass() == recipe.getClass() && buffer.readableBytes() == 0, "garbled " + json);
    }

    private static DataResult<Recipe<?>> parse(GameTestHelper helper, String json) {
        return Recipe.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString("{" + json.replace('\'', '"') + "}"));
    }

    private static void floor(GameTestHelper helper) {
        BlockPos.betweenClosed(0, 0, 0, 8, 0, 4).forEach(pos -> helper.setBlock(pos, Blocks.OBSIDIAN));
    }

    private static Vec3 center(GameTestHelper helper) {
        return helper.absolutePos(MIDDLE).getCenter();
    }

    private static void explode(GameTestHelper helper, @Nullable Entity source) {
        Vec3 pos = center(helper);
        helper.getLevel().explode(source, pos.x, pos.y, pos.z, RADIUS, ExplosionInteraction.TNT);
    }

    private static Entity creeper(GameTestHelper helper) {
        return EntityType.CREEPER.create(helper.getLevel());
    }

    private static PrimedTnt tnt(GameTestHelper helper) {
        Vec3 pos = helper.absolutePos(MIDDLE).getBottomCenter();
        PrimedTnt tnt = new PrimedTnt(helper.getLevel(), pos.x, pos.y, pos.z, null);
        tnt.setDeltaMovement(Vec3.ZERO);
        return tnt;
    }

    private static void addItem(GameTestHelper helper, BlockPos at, Item item, int count) {
        Vec3 pos = helper.absolutePos(at).getBottomCenter();
        helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z,
                new ItemStack(item, count), 0, 0, 0));
    }

    private static void assertItems(GameTestHelper helper, Item item, int count) {
        int found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream()
                .filter(ItemEntity::isAlive).map(ItemEntity::getItem)
                .filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(found == count, "got " + found + " " + item + " instead of " + count);
    }

    @GameTest(template = EMPTY)
    public static void transformsMobs(GameTestHelper helper) {
        floor(helper);
        Slime slime = helper.spawnWithNoFreeWill(EntityType.SLIME, MIDDLE.east());
        slime.setSize(2, true);
        slime.setCustomName(Component.literal("Goo"));
        explode(helper, null);
        MagmaCube cube = InWorld.only(helper, EntityType.MAGMA_CUBE);
        helper.assertTrue(cube.getName().getString().equals("Goo"), "is called " + cube.getName());
        helper.assertTrue(cube.getHealth() == cube.getMaxHealth(), "got hurt");
        helper.succeed();
    }

    /** What it wears and carries isn't lost. */
    /** Such as when several TNT go off together. Nothing here can be hurt, so that it is still there to ask about. */
    @GameTest(template = EMPTY)
    public static void cancellingLastsForASecond(GameTestHelper helper) {
        floor(helper);
        Slime slime = helper.spawnWithNoFreeWill(EntityType.SLIME, MIDDLE.west());
        slime.setSize(2, true);
        slime.setInvulnerable(true);
        slime.getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(1);
        InWorld.addItem(helper, TARGET, Items.COAL_BLOCK, 2).setInvulnerable(true);
        InWorld.addItem(helper, TARGET, Items.GUNPOWDER, 1).setInvulnerable(true);
        var mobs = InWorld.cancel(helper, event -> event.getEntity() instanceof Slime);
        var items = InWorld.cancel(helper, event -> event.getEntity() instanceof ItemEntity);
        for (int i = 0; i < 3; i++)
            explode(helper, null);
        helper.assertTrue(items.size() == 1, "asked about items at " + items);
        helper.runAfterDelay(25, () -> {
            explode(helper, null);
            InWorld.assertRests(helper, mobs, 2);
            InWorld.only(helper, EntityType.SLIME);
            assertItems(helper, Items.DIAMOND, 0);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void transformsMobsIntoItems(GameTestHelper helper) {
        floor(helper);
        Donkey donkey = helper.spawnWithNoFreeWill(EntityType.DONKEY, MIDDLE.east());
        donkey.getSlot(499).set(new ItemStack(Items.CHEST));
        donkey.getSlot(500).set(new ItemStack(Items.DIAMOND, 7));
        explode(helper, tnt(helper));
        helper.assertTrue(donkey.isRemoved(), "still there");
        assertItems(helper, Items.BONE, 3);
        assertItems(helper, Items.CHEST, 1);
        assertItems(helper, Items.DIAMOND, 7);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void mobsNeedTheirSource(GameTestHelper helper) {
        floor(helper);
        Donkey donkey = helper.spawnWithNoFreeWill(EntityType.DONKEY, MIDDLE.east(2));
        explode(helper, creeper(helper));
        assertItems(helper, Items.BONE, 0);
        helper.assertTrue(donkey.getHealth() < donkey.getMaxHealth(), "isn't hurt");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void readsMobRecipes(GameTestHelper helper) {
        String recipe = "'type': 'creative_crafting:entity_explosion', 'entity': 'pig'";
        InWorld.assertSurvivesNetwork(helper, recipe + ", 'result_entity': 'cow', 'source': 'tnt'");
        InWorld.assertSurvivesNetwork(helper, recipe + ", 'results': [{'id': 'porkchop', 'count': 2, 'chance': 0.5}]");
        InWorld.assertInvalid(helper, recipe, "no result");
        InWorld.assertInvalid(helper, recipe + ", 'result_entity': 'cow', 'results': [{'id': 'porkchop'}]",
                "both a mob and items");
        InWorld.assertInvalid(helper, recipe + ", 'result_entity': 'arrow'", "something that isn't a mob");
        helper.succeed();
    }
}
