package com.lincstoel.creativecrafting.gametest;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.pressing.AnvilPressingRecipe;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.Weather;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Uses the recipes in src/gametest/resources/data/creative_crafting/recipe/conditions. Tests run in the Overworld. */
@GameTestHolder(CreativeCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConditionsTests {
    private static final String EMPTY = "empty";
    private static final BlockPos MIDDLE = new BlockPos(4, 1, 2);

    private ConditionsTests() {}

    @GameTest(template = EMPTY)
    public static void decideWhatIsMade(GameTestHelper helper) {
        expect(helper, Items.HONEYCOMB, Items.HONEY_BOTTLE);
        // There is one without conditions as well, but that is the last resort.
        expect(helper, Items.NAUTILUS_SHELL, Items.HEART_OF_THE_SEA);
        expect(helper, Items.TURTLE_SCUTE, Items.AIR);
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, Item input, Item output) {
        Item found = AnvilPressingRecipe.find(new ItemStack(input), Blocks.ANVIL.defaultBlockState(), 5,
                helper.getLevel(), helper.absolutePos(MIDDLE))
                .map(recipe -> recipe.value().getResultItem(helper.getLevel().registryAccess()).getItem())
                .orElse(Items.AIR);
        helper.assertTrue(found == output, input + " becomes " + found + " instead of " + output);
    }

    /** Within a tick, so that other tests don't notice. */
    @GameTest(template = EMPTY)
    public static void followWeather(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        float rain = level.getRainLevel(1);
        float thunder = level.getThunderLevel(1);
        try {
            set(level, 0, 0);
            expect(helper, "clear", true, false, false);
            set(level, 1, 0);
            expect(helper, "rain", false, true, false);
            set(level, 1, 1);
            expect(helper, "thunder", false, true, true);
        } finally {
            set(level, rain, thunder);
        }
        helper.succeed();
    }

    private static void set(ServerLevel level, float rain, float thunder) {
        level.setRainLevel(rain);
        level.setThunderLevel(thunder);
    }

    private static void expect(GameTestHelper helper, String now, boolean clear, boolean rain, boolean thunder) {
        boolean[] expected = {clear, rain, thunder};
        for (Weather weather : Weather.values()) {
            Conditions conditions = new Conditions(List.of(), Optional.empty(), Optional.empty(), Optional.empty(),
                    List.of(weather));
            helper.assertTrue(conditions.areMet(helper.getLevel(), helper.absolutePos(MIDDLE))
                    == expected[weather.ordinal()], "wrong for " + weather + " in " + now);
        }
    }

    @GameTest(template = EMPTY)
    public static void workInEveryType(GameTestHelper helper) {
        String items = "'ingredients': [{'item': 'stick'}], 'results': [{'id': 'paper'}]";
        String block = "'block': 'stone', 'result_block': 'dirt'";
        String mob = "'entity': 'pig', 'result_entity': 'cow'";
        String height = ", 'min_y': -10, 'max_y': 70";
        String others = ", 'dimension': ['overworld', 'the_end'], 'biome': '#is_forest', 'weather': ['rain', 'clear']";
        Map<String, String> types = new LinkedHashMap<>();
        for (String type : List.of("anvil_pressing", "sandblasting", "beacon_transformation", "item_explosion",
                "item_lightning", "item_resonance", "solar_transformation"))
            types.put(type, items);
        types.put("spraying", items + ", 'fluid': 'create:honey'");
        types.put("aqueous_crystallization", items + ", 'fluid': 'water', 'processing_time': 100");
        types.put("dripstone_transformation", items + ", 'fluid': 'water'");
        types.put("pass_through_transformation", items + ", 'block': 'fern'");
        types.put("lunar_transformation", items + ", 'phase': 'full_moon'");
        for (String type : List.of("block_explosion", "block_lightning", "block_resonance"))
            types.put(type, block);
        types.put("block_lunar_transformation", block + ", 'phase': 'full_moon'");
        for (String type : List.of("entity_explosion", "entity_lightning", "entity_resonance",
                "entity_beacon_transformation"))
            types.put(type, mob);
        types.put("entity_pass_through_transformation", mob + ", 'block': 'fern'");
        types.put("entity_lunar_transformation", mob + ", 'phase': 'full_moon'");
        types.forEach((type, fields) -> {
            String recipe = "'type': 'creative_crafting:" + type + "', " + fields;
            InWorld.assertSurvivesNetwork(helper, recipe);
            InWorld.assertSurvivesNetwork(helper, recipe + height + others);
            InWorld.assertInvalid(helper, recipe + ", 'weather': 'snow'", type + " with unknown weather");
            InWorld.assertInvalid(helper, recipe + ", 'min_y': 5, 'max_y': 4", type + " with no height left");
        });
        String fall = "'type': 'creative_crafting:void_transformation', " + items;
        InWorld.assertSurvivesNetwork(helper, fall + others);
        InWorld.assertInvalid(helper, fall + height, "a height in the void");
        helper.succeed();
    }
}
