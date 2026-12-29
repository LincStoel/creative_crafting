package com.lincstoel.creativecrafting.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.resonance.ItemResonanceRecipe;
import com.lincstoel.creativecrafting.resonance.Resonance;
import com.lincstoel.creativecrafting.sandblasting.SandblastingRecipe;
import com.lincstoel.creativecrafting.spraying.SprayingRecipe;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Compares the recipes that src/gametest/kubejs adds with the same ones written as in a data pack. */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KubeJsTests {
    private static final String EMPTY = "empty";

    private KubeJsTests() {}

    @GameTest(template = EMPTY)
    public static void addsAnvilPressing(GameTestHelper helper) {
        expect(helper, "anvil_pressing", "anvil_pressing",
                "'ingredients': [{'item': 'clay'}], 'results': [{'id': 'clay_ball'}]");
        expect(helper, "anvil_pressing_height", "anvil_pressing", "'ingredients': [{'tag': 'terracotta'}],"
                + "'results': [{'id': 'brick', 'count': 2}, {'id': 'flint', 'chance': 0.5}], 'height': 5");
        expect(helper, "anvil_pressing_block", "anvil_pressing", "'ingredients': [{'item': 'cocoa_beans'}],"
                + "'results': [{'id': 'cookie'}], 'falling_block': ['sand', 'gravel']");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsSpraying(GameTestHelper helper) {
        expect(helper, "spraying", "spraying",
                "'fluid': 'create:honey', 'ingredients': [{'item': 'kelp'}], 'results': [{'id': 'dried_kelp'}]");
        expect(helper, "spraying_tag", "spraying", "'fluid': '#c:chocolate', 'ingredients': [{'item': 'cactus'}],"
                + "'results': [{'id': 'green_dye', 'count': 3, 'chance': 0.25}]");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsSandblasting(GameTestHelper helper) {
        expect(helper, "sandblasting", "sandblasting",
                "'ingredients': [{'item': 'cobbled_deepslate'}], 'results': [{'id': 'flint'}]");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsCrystallization(GameTestHelper helper) {
        String glowstone = "{'item': 'glowstone_dust'}";
        expect(helper, "aqueous_crystallization", "aqueous_crystallization", "'fluid': 'water', 'ingredients': ["
                + "{'item': 'prismarine_shard'}," + glowstone + "," + glowstone + "," + glowstone + "],"
                + "'results': [{'id': 'prismarine_crystals', 'count': 2}], 'processing_time': 1200");
        expect(helper, "aqueous_crystallization_list", "aqueous_crystallization",
                "'fluid': ['water', 'create:honey'], 'ingredients': [{'item': 'prismarine_shard'}],"
                        + "'results': [{'id': 'prismarine'}], 'processing_time': 200");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsTransformations(GameTestHelper helper) {
        expect(helper, "beacon_transformation", "beacon_transformation",
                "'ingredients': [{'item': 'ink_sac'}], 'results': [{'id': 'glow_ink_sac'}]");
        expect(helper, "beacon_transformation_falls", "beacon_transformation",
                "'ingredients': [{'item': 'beetroot'}], 'results': [{'id': 'glow_berries'}], 'levitate': false");
        expect(helper, "pass_through_transformation", "pass_through_transformation", "'block': 'nether_portal',"
                + "'ingredients': [{'item': 'obsidian'}], 'results': [{'id': 'crying_obsidian'}]");
        expect(helper, "pass_through_transformation_falls", "pass_through_transformation", "'block': '#small_flowers',"
                + "'ingredients': [{'item': 'potato'}], 'results': [{'id': 'poisonous_potato'}], 'levitate': false");
        expect(helper, "void_transformation", "void_transformation", "'ingredients': [{'item': 'moss_block'}],"
                + "'results': [{'id': 'end_stone'}, {'id': 'ender_pearl', 'count': 4}]");
        expect(helper, "void_transformation_dimension", "void_transformation",
                "'ingredients': [{'item': 'mud'}], 'results': [{'id': 'sculk'}], 'dimension': 'overworld'");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsExplosions(GameTestHelper helper) {
        expect(helper, "item_explosion", "item_explosion", "'ingredients': ["
                + "{'item': 'bone'},".repeat(8) + "{'item': 'bone'}], 'results': [{'id': 'bone_block'}]");
        expect(helper, "item_explosion_source", "item_explosion",
                "'ingredients': [{'item': 'chorus_flower'}, {'tag': 'candles'}],"
                        + "'results': [{'id': 'popped_chorus_fruit'}], 'source': ['creeper', 'ghast']");
        expect(helper, "block_explosion", "block_explosion", "'block': 'pumpkin', 'result_block': 'carved_pumpkin'");
        expect(helper, "block_explosion_items", "block_explosion", "'block': '#wool', 'results': ["
                + "{'id': 'string', 'count': 4}, {'id': 'feather', 'chance': 0.5}], 'source': '#skeletons'");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsLightning(GameTestHelper helper) {
        expect(helper, "item_lightning", "item_lightning", "'ingredients': ["
                + "{'item': 'lapis_lazuli'}, {'item': 'coal'}, {'item': 'coal'}],"
                + "'results': [{'id': 'glowstone_dust'}, {'id': 'redstone', 'count': 2}]");
        expect(helper, "block_lightning", "block_lightning", "'block': 'clay', 'result_block': 'terracotta'");
        expect(helper, "block_lightning_items", "block_lightning",
                "'block': '#planks', 'results': [{'id': 'charcoal', 'count': 2}]");
        expect(helper, "entity_lightning", "entity_lightning",
                "'entity': ['villager', 'wandering_trader'], 'result_entity': 'witch'");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsResonance(GameTestHelper helper) {
        String shard = "{'item': 'amethyst_shard'}";
        expect(helper, "item_resonance", "item_resonance", "'ingredients': [" + (shard + ",").repeat(3) + shard
                + "], 'results': [{'id': 'echo_shard'}]");
        expect(helper, "item_resonance_note", "item_resonance", "'ingredients': [{'item': 'moss_block'}],"
                + "'results': [{'id': 'sculk'}], 'source': '#planks', 'note': 0");
        expect(helper, "entity_resonance", "entity_resonance",
                "'entity': 'vex', 'result_entity': 'allay', 'source': ['bell', 'note_block'], 'note': 24");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsLunarTransformation(GameTestHelper helper) {
        expect(helper, "lunar_transformation", "lunar_transformation", "'phase': 'full_moon',"
                + "'ingredients': [{'item': 'ink_sac'}], 'results': [{'id': 'glow_ink_sac'}]");
        expect(helper, "lunar_transformation_phases", "lunar_transformation",
                "'phase': ['new_moon', 'waning_crescent'], 'ingredients': [{'item': 'mud'}],"
                        + "'results': [{'id': 'sculk'}], 'processing_time': 1200, 'levitate': false");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void ownStepsWorkInSequencedAssemblies(GameTestHelper helper) {
        Recipe<?> recipe = get(helper, ResourceLocation.fromNamespaceAndPath("kubejs_test", "sequenced_own_steps"));
        helper.assertTrue(recipe instanceof SequencedAssemblyRecipe assembly && assembly.getSequence().size() == 3
                && assembly.getSequence().get(0).getRecipe() instanceof SandblastingRecipe
                && assembly.getSequence().get(1).getRecipe() instanceof SprayingRecipe
                && assembly.getSequence().get(2).getRecipe() instanceof ItemResonanceRecipe step
                && step.getIngredients().size() == 2 && step.tone().note().orElse(-1) == 3, "got " + recipe);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void idsAreOptional(GameTestHelper helper) {
        expectSome(helper, AllCreativeCraftingRecipes.SANDBLASTING,
                "'ingredients': [{'item': 'mossy_cobblestone'}], 'results': [{'id': 'gravel'}]");
        expectSome(helper, AllCreativeCraftingRecipes.BLOCK_EXPLOSION,
                "'block': ['melon', 'hay_block'], 'result_block': 'target'");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void changesRecipes(GameTestHelper helper) {
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(CreativeCrafting.rl("kubejs/removed")).isEmpty(),
                "not removed");
        expect(helper, CreativeCrafting.rl("kubejs/replaced"), "spraying",
                "'fluid': ['create:honey', 'create:chocolate'], 'ingredients': [{'item': 'sugar_cane'}],"
                        + "'results': [{'id': 'map', 'count': 2, 'chance': 0.5}]");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void incompleteItemsWork(GameTestHelper helper) {
        Recipe<?> recipe = get(helper, ResourceLocation.fromNamespaceAndPath("kubejs_test", "sequenced_assembly"));
        helper.assertTrue(recipe instanceof SequencedAssemblyRecipe assembly
                && assembly.getTransitionalItem().is(AllCreativeCraftingItems.INCOMPLETE_ITEM)
                && assembly.getSequence().size() == 2, "got " + recipe);
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, String id, String type, String fields) {
        expect(helper, ResourceLocation.fromNamespaceAndPath("kubejs_test", id), type, fields);
    }

    private static void expect(GameTestHelper helper, ResourceLocation id, String type, String fields) {
        JsonElement actual = write(helper, get(helper, id));
        JsonElement expected = normalized(helper, type, fields);
        helper.assertTrue(actual.equals(expected), id + " is " + actual + " instead of " + expected);
    }

    private static void expectSome(GameTestHelper helper, IRecipeTypeInfo type, String fields) {
        JsonElement expected = normalized(helper, type.getId().getPath(), fields);
        helper.assertTrue(helper.getLevel().getRecipeManager().getRecipes().stream().map(RecipeHolder::value)
                .filter(recipe -> recipe.getType() == type.getType())
                .anyMatch(recipe -> write(helper, recipe).equals(expected)), "no " + expected);
    }

    private static Recipe<?> get(GameTestHelper helper, ResourceLocation id) {
        var recipe = helper.getLevel().getRecipeManager().byKey(id);
        helper.assertTrue(recipe.isPresent(), "no recipe " + id);
        return recipe.orElseThrow().value();
    }

    /** Read and written again, so that defaults and ids look the same. */
    private static JsonElement normalized(GameTestHelper helper, String type, String fields) {
        String json = "{'type': 'creative_crafting:" + type + "', " + fields + "}";
        return write(helper, Recipe.CODEC.parse(ops(helper), JsonParser.parseString(json.replace('\'', '"')))
                .getOrThrow());
    }

    private static JsonElement write(GameTestHelper helper, Recipe<?> recipe) {
        return Recipe.CODEC.encodeStart(ops(helper), recipe).getOrThrow();
    }

    private static RegistryOps<JsonElement> ops(GameTestHelper helper) {
        return helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
    }

    @GameTest(template = EMPTY)
    public static void addsTimedTransformations(GameTestHelper helper) {
        String glow = "'ingredients': [{'item': 'ink_sac'}], 'results': [{'id': 'glow_ink_sac'}]";
        expect(helper, "solar_transformation", "solar_transformation", glow);
        expect(helper, "solar_transformation_times", "solar_transformation", "'ingredients': [{'item': 'mud'}],"
                + "'results': [{'id': 'sculk'}], 'processing_time': 1200, 'min_time': 23000, 'max_time': 1000,"
                + "'levitate': false");
        expect(helper, "dripstone_transformation", "dripstone_transformation",
                glow + ", 'fluid': 'lava', 'processing_time': 100");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsMoreForBlocksAndMobs(GameTestHelper helper) {
        expect(helper, "block_resonance", "block_resonance", "'block': 'clay', 'result_block': 'terracotta', 'note': 3");
        expect(helper, "block_lunar_transformation", "block_lunar_transformation",
                "'block': 'clay', 'results': [{'id': 'flint'}], 'phase': 'new_moon', 'processing_time': 300");
        expect(helper, "entity_explosion", "entity_explosion",
                "'entity': 'frog', 'result_entity': 'goat', 'source': 'creeper'");
        expect(helper, "entity_beacon_transformation", "entity_beacon_transformation",
                "'entity': 'frog', 'results': [{'id': 'slime_ball', 'count': 2}]");
        expect(helper, "entity_pass_through_transformation", "entity_pass_through_transformation",
                "'entity': 'frog', 'result_entity': 'goat', 'block': 'end_portal'");
        expect(helper, "entity_lunar_transformation", "entity_lunar_transformation", "'entity': 'frog',"
                + "'results': [{'id': 'lily_pad'}], 'phase': ['new_moon', 'full_moon'], 'processing_time': 100");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void addsConditions(GameTestHelper helper) {
        expect(helper, "conditions", "anvil_pressing", "'ingredients': [{'item': 'mud_bricks'}],"
                + "'results': [{'id': 'clay_ball'}], 'dimension': 'the_nether', 'biome': ['desert', 'plains'],"
                + "'min_y': -5, 'max_y': 60, 'weather': 'thunder'");
        expect(helper, "conditions_entity", "entity_lightning", "'entity': 'frog', 'result_entity': 'witch',"
                + "'weather': ['rain', 'clear'], 'min_y': 100");
        helper.succeed();
    }

    /** The script puts gold below, and cancels it for more than one. */
    @GameTest(template = EMPTY)
    public static void eventsCanCancel(GameTestHelper helper) {
        InWorld.floor(helper);
        BlockPos bell = new BlockPos(4, 1, 2);
        helper.setBlock(bell, Blocks.BELL);
        InWorld.addItem(helper, bell.east(2), Items.SEA_PICKLE, 1);
        Resonance.onBell(helper.getLevel(), helper.absolutePos(bell));
        InWorld.assertItems(helper, Items.SPONGE, 1);
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, bell.east(2).below());

        InWorld.addItem(helper, bell.west(2), Items.SEA_PICKLE, 2);
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, bell.south());
        cow.setCustomName(Component.literal("Protected"));
        Mob other = helper.spawnWithNoFreeWill(EntityType.COW, bell.north());
        Resonance.onBell(helper.getLevel(), helper.absolutePos(bell));
        InWorld.assertItems(helper, Items.SEA_PICKLE, 2);
        InWorld.assertItems(helper, Items.SPONGE, 1);
        helper.assertTrue(cow.isAlive(), "the event doesn't protect mobs");
        helper.assertFalse(other.isAlive(), "the event protects every mob");
        helper.succeed();
    }
}
