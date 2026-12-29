package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Uses the recipes in src/gametest/resources. Lightning makes electron tubes and glowstone out of copper and redstone, glass
 * out of sand, raw iron out of iron ore, cows out of pigs and strays out of zombies.
 */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LightningTests {
    private static final String EMPTY = "empty";
    private static final BlockPos GROUND = new BlockPos(4, 0, 2);
    private static final BlockPos ABOVE = GROUND.above();
    /** By when lightning is over. */
    private static final int OVER = 60;

    private LightningTests() {}

    @GameTest(template = EMPTY)
    public static void combinesItemsWhichSurvive(GameTestHelper helper) {
        InWorld.floor(helper);
        InWorld.addItem(helper, ABOVE.east(), Items.COPPER_INGOT, 7);
        InWorld.addItem(helper, ABOVE.east(), Items.REDSTONE, 5);
        strike(helper, ABOVE, false);
        helper.runAfterDelay(OVER, () -> {
            InWorld.assertItems(helper, AllItems.ELECTRON_TUBE.get(), 3);
            InWorld.assertItems(helper, Items.GLOWSTONE_DUST, 6);
            // Struck as usual.
            InWorld.assertItems(helper, Items.COPPER_INGOT, 0);
            InWorld.assertItems(helper, Items.REDSTONE, 0);
            helper.succeed();
        });
    }

    /** Such as from tridents of other mods and commands. */
    @GameTest(template = EMPTY)
    public static void lightningForLooksDoesNothing(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(GROUND, Blocks.IRON_ORE);
        InWorld.addItem(helper, ABOVE.east(), Items.COPPER_INGOT, 2);
        InWorld.addItem(helper, ABOVE.east(), Items.REDSTONE, 1);
        strike(helper, ABOVE, true);
        helper.runAfterDelay(OVER, () -> {
            helper.assertBlockPresent(Blocks.IRON_ORE, GROUND);
            InWorld.assertItems(helper, Items.COPPER_INGOT, 2);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void struckBlockBecomesItems(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(ABOVE, Blocks.IRON_ORE);
        helper.setBlock(ABOVE.east(), Blocks.IRON_ORE);
        strike(helper, ABOVE.above(), false);
        helper.runAfterDelay(OVER, () -> {
            helper.assertBlockPresent(Blocks.IRON_ORE, ABOVE.east());
            InWorld.assertItems(helper, Items.RAW_IRON, 3);
            InWorld.assertItems(helper, Items.IRON_ORE, 0);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void rodPassesItOn(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(ABOVE, Blocks.SAND);
        helper.setBlock(ABOVE.above(), Blocks.LIGHTNING_ROD.defaultBlockState()
                .setValue(LightningRodBlock.FACING, Direction.UP));
        strike(helper, ABOVE.above(2), false);
        helper.runAfterDelay(OVER, () -> {
            helper.assertBlockPresent(Blocks.GLASS, ABOVE);
            helper.assertBlockPresent(Blocks.LIGHTNING_ROD, ABOVE.above());
            helper.succeed();
        });
    }

    /** Instead of a zombified piglin. */
    @GameTest(template = EMPTY)
    public static void pigBecomesCow(GameTestHelper helper) {
        InWorld.floor(helper);
        Mob pig = helper.spawnWithNoFreeWill(EntityType.PIG, ABOVE);
        pig.setCustomName(Component.literal("Technoblade"));
        pig.setBaby(true);
        strike(helper, ABOVE, false);
        helper.runAfterDelay(OVER, () -> {
            var cow = InWorld.only(helper, EntityType.COW);
            helper.assertTrue(cow.getName().getString().equals("Technoblade"), "is called " + cow.getName());
            helper.assertTrue(cow.isBaby(), "grew up");
            helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "was hurt");
            helper.assertTrue(helper.getEntities(EntityType.PIG).isEmpty()
                    && helper.getEntities(EntityType.ZOMBIFIED_PIGLIN).isEmpty(), "is still there");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void mobsKeepWhatTheyHave(GameTestHelper helper) {
        InWorld.floor(helper);
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, ABOVE);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SHOVEL));
        zombie.setGuaranteedDrop(EquipmentSlot.HEAD);
        zombie.setNoAi(true);
        zombie.setPersistenceRequired();
        zombie.addTag("kept");
        zombie.setHealth(zombie.getMaxHealth() / 2);
        strike(helper, ABOVE, false);
        helper.runAfterDelay(OVER, () -> {
            var stray = InWorld.only(helper, EntityType.STRAY);
            helper.assertTrue(stray.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)
                    && stray.getMainHandItem().is(Items.GOLDEN_SHOVEL), "lost its equipment");
            helper.assertTrue(stray.isPersistenceRequired() && stray.getTags().contains("kept") && stray.isNoAi(),
                    "lost its settings");
            helper.assertTrue(stray.getHealth() == stray.getAttributeValue(Attributes.MAX_HEALTH) / 2,
                    "has " + stray.getHealth() + " health");
            InWorld.assertItems(helper, Items.DIAMOND_HELMET, 0);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void readsRecipes(GameTestHelper helper) {
        String items = "'type': 'creative_crafting:item_lightning', 'results': [{'id': 'paper'}]";
        String block = "'type': 'creative_crafting:block_lightning', 'block': '#minecraft:logs'";
        String mob = "'type': 'creative_crafting:entity_lightning', 'entity': ";
        InWorld.assertSurvivesNetwork(helper, items + ", 'ingredients': [{'item': 'stick'}, {'tag': 'planks'}]");
        InWorld.assertSurvivesNetwork(helper, block + ", 'result_block': 'dirt'");
        InWorld.assertSurvivesNetwork(helper, block + ", 'results': [{'id': 'paper', 'chance': 0.5}]");
        for (String entity : new String[] {"'pig'", "['pig', 'cow']", "'#skeletons'"})
            InWorld.assertSurvivesNetwork(helper, mob + entity + ", 'result_entity': 'villager'");
        InWorld.assertInvalid(helper, items + ", 'ingredients': []", "no ingredients");
        InWorld.assertInvalid(helper, block, "no result");
        InWorld.assertInvalid(helper, mob + "'pig'", "no resulting mob");
        InWorld.assertInvalid(helper, mob + "'pig', 'result_entity': 'arrow'", "an arrow");
        InWorld.assertInvalid(helper, mob + "'nothing', 'result_entity': 'pig'", "an unknown mob");
        InWorld.assertInvalid(helper, mob + "[], 'result_entity': 'pig'", "an empty list");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void droppedSaddleSurvives(GameTestHelper helper) {
        InWorld.floor(helper);
        var horse = helper.spawnWithNoFreeWill(EntityType.HORSE, ABOVE);
        horse.setTamed(true);
        horse.equipSaddle(new ItemStack(Items.SADDLE), null);
        strike(helper, ABOVE, false);
        helper.runAfterDelay(OVER, () -> {
            InWorld.only(helper, EntityType.ZOMBIE_HORSE);
            InWorld.assertItems(helper, Items.SADDLE, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void contentsOfContainersSurvive(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(ABOVE, Blocks.BARREL);
        ((Container) helper.getBlockEntity(ABOVE)).setItem(4, new ItemStack(Items.DIAMOND, 40));
        strike(helper, ABOVE.above(), false);
        helper.runAfterDelay(OVER, () -> {
            helper.assertBlockPresent(Blocks.SMOOTH_STONE, ABOVE);
            InWorld.assertItems(helper, Items.DIAMOND, 40);
            helper.succeed();
        });
    }

    /** These aren't containers, and drop it on their own. */
    @GameTest(template = EMPTY)
    public static void booksOnLecternsSurvive(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.setBlock(ABOVE, Blocks.LECTERN);
        LecternBlock.tryPlaceBook(null, helper.getLevel(), helper.absolutePos(ABOVE), helper.getBlockState(ABOVE),
                new ItemStack(Items.WRITABLE_BOOK));
        strike(helper, ABOVE.above(), false);
        helper.runAfterDelay(OVER, () -> {
            helper.assertBlockPresent(Blocks.SMOOTH_STONE, ABOVE);
            InWorld.assertItems(helper, Items.WRITABLE_BOOK, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void cancellingLastsForTheBolt(GameTestHelper helper) {
        InWorld.floor(helper);
        helper.spawnWithNoFreeWill(EntityType.ZOMBIE, ABOVE);
        var asked = InWorld.cancel(helper, event -> event.getEntity() instanceof Mob);
        strike(helper, ABOVE, false);
        helper.runAfterDelay(OVER, () -> {
            InWorld.assertRests(helper, asked, 1);
            helper.assertTrue(helper.getEntities(EntityType.STRAY).isEmpty(), "was transformed");
            helper.succeed();
        });
    }

    private static void strike(GameTestHelper helper, BlockPos at, boolean visualOnly) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        bolt.moveTo(helper.absolutePos(at).getBottomCenter());
        bolt.setVisualOnly(visualOnly);
        helper.getLevel().addFreshEntity(bolt);
    }
}
