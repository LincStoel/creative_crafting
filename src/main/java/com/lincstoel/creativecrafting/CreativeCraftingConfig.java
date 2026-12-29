package com.lincstoel.creativecrafting;

import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Saved as creative_crafting-server.toml, and sent to clients, which work out what fans do on their own. Has a section
 * for everything that the mod adds, named like its recipe type if it has one.
 */
public final class CreativeCraftingConfig {
    public enum ListMode { BLACKLIST, WHITELIST }

    /** Higher up, results would start off too fast to look like they float. */
    public static final int MAX_LEVITATION_HEIGHT = 64;
    /** As long as items last. */
    private static final int MAX_TICKS = 6000;

    public static final ModConfigSpec SPEC;

    public static final Section<Item> ROLLING;
    public static final Section<Item> ANVIL_PRESSING;
    public static final Section<Item> SPRAYING;
    public static final Section<Item> SANDBLASTING;
    public static final Section<Item> AQUEOUS_CRYSTALLIZATION;
    public static final Section<Item> BEACON_TRANSFORMATION;
    public static final Section<Item> PASS_THROUGH_TRANSFORMATION;
    public static final Section<Item> VOID_TRANSFORMATION;
    public static final Section<Item> ITEM_EXPLOSION;
    public static final Section<Block> BLOCK_EXPLOSION;
    public static final Section<Item> ITEM_LIGHTNING;
    public static final Section<Block> BLOCK_LIGHTNING;
    public static final Section<EntityType<?>> ENTITY_LIGHTNING;
    public static final Section<Item> ITEM_RESONANCE;
    public static final Section<EntityType<?>> ENTITY_RESONANCE;
    public static final Section<Item> LUNAR_TRANSFORMATION;
    public static final Section<Item> SOLAR_TRANSFORMATION;
    public static final Section<Item> DRIPSTONE_TRANSFORMATION;
    public static final Section<Block> BLOCK_LUNAR_TRANSFORMATION;
    public static final Section<Block> BLOCK_RESONANCE;
    public static final Section<EntityType<?>> ENTITY_BEACON_TRANSFORMATION;
    public static final Section<EntityType<?>> ENTITY_PASS_THROUGH_TRANSFORMATION;
    public static final Section<EntityType<?>> ENTITY_LUNAR_TRANSFORMATION;
    public static final Section<EntityType<?>> ENTITY_EXPLOSION;

    public static final Filter<Block> SANDS;
    public static final ModConfigSpec.IntValue BEACON_LEVITATION_HEIGHT;
    public static final ModConfigSpec.IntValue PASS_THROUGH_LEVITATION_HEIGHT;
    public static final ModConfigSpec.IntValue VOID_LEVITATION_HEIGHT;
    public static final ModConfigSpec.BooleanValue ENCASE_BELT;
    public static final ModConfigSpec.IntValue ANVIL_DEFAULT_HEIGHT;
    public static final ModConfigSpec.DoubleValue SANDBLASTING_TIME;
    public static final ModConfigSpec.DoubleValue CRYSTALLIZATION_REACH;
    public static final ModConfigSpec.IntValue COMBINE_TIME;
    public static final ModConfigSpec.IntValue BEACON_HOVER_TIME;
    public static final ModConfigSpec.IntValue PASS_THROUGH_HOVER_TIME;
    public static final ModConfigSpec.DoubleValue ITEM_EXPLOSION_REACH;
    public static final ModConfigSpec.IntValue ITEM_EXPLOSION_BLAST_PROOF_TIME;
    public static final ModConfigSpec.IntValue BLOCK_EXPLOSION_BLAST_PROOF_TIME;
    public static final ModConfigSpec.DoubleValue ITEM_LIGHTNING_REACH;
    public static final ModConfigSpec.IntValue ITEM_LIGHTNING_STRIKE_PROOF_TIME;
    public static final ModConfigSpec.IntValue BLOCK_LIGHTNING_STRIKE_PROOF_TIME;
    public static final ModConfigSpec.IntValue ENTITY_LIGHTNING_STRIKE_PROOF_TIME;
    public static final ModConfigSpec.DoubleValue ITEM_RESONANCE_RANGE;
    public static final ModConfigSpec.DoubleValue ITEM_RESONANCE_REACH;
    public static final ModConfigSpec.DoubleValue ENTITY_RESONANCE_RANGE;
    public static final ModConfigSpec.IntValue LUNAR_DEFAULT_TIME;
    public static final ModConfigSpec.IntValue LUNAR_LEVITATION_HEIGHT;
    public static final ModConfigSpec.IntValue LUNAR_HOVER_TIME;
    public static final ModConfigSpec.IntValue SOLAR_DEFAULT_TIME;
    public static final ModConfigSpec.IntValue SOLAR_LEVITATION_HEIGHT;
    public static final ModConfigSpec.IntValue SOLAR_HOVER_TIME;
    public static final ModConfigSpec.IntValue DRIPSTONE_DEFAULT_TIME;
    public static final ModConfigSpec.IntValue BLOCK_LUNAR_DEFAULT_TIME;
    public static final ModConfigSpec.IntValue ENTITY_LUNAR_DEFAULT_TIME;
    public static final ModConfigSpec.IntValue ENTITY_EXPLOSION_BLAST_PROOF_TIME;
    public static final ModConfigSpec.DoubleValue BLOCK_RESONANCE_RANGE;

    private static final Map<String, Section<Item>> ITEM_SECTIONS = new HashMap<>();

    static {
        var builder = new ModConfigSpec.Builder();

        ROLLING = items(builder, "rolling", "Pressing items on belts with a crushing wheel");
        ENCASE_BELT = builder.comment("Whether the belt below a crushing wheel gets a casing cover. Only for looks.")
                .define("encaseBelt", true);
        builder.pop();
        ANVIL_PRESSING = items(builder, "anvil_pressing", "Pressing items with falling anvils and other falling blocks");
        ANVIL_DEFAULT_HEIGHT = builder.comment(
                "How many blocks an anvil or other block has to fall for recipes that don't say so, such as the mod's own.")
                .defineInRange("defaultHeight", 3, 1, 256);
        builder.pop();
        SPRAYING = items(builder, "spraying", "Fans that blow through fluids that have spraying recipes");
        builder.pop();
        SANDBLASTING = items(builder, "sandblasting", "Fans that blow through sand");
        SANDS = new Filter<>(builder, "sandListMode", "sandList", BuiltInRegistries.BLOCK, "minecraft:red_sand",
                "Block ids such as \"minecraft:red_sand\", or block tags such as \"#c:sands/red\".",
                "BLACKLIST: every block tagged as sand works, except for the ones in sandList.",
                "WHITELIST: only blocks tagged as sand that are in sandList work.");
        SANDBLASTING_TIME = builder.comment("How many times as long as washing it takes.")
                .defineInRange("timeMultiplier", 2., .1, 100);
        builder.pop();
        AQUEOUS_CRYSTALLIZATION = items(builder, "aqueous_crystallization",
                "Combining items in fluids. Seed crystals that are already there stop growing while this is off.");
        CRYSTALLIZATION_REACH = reach(builder);
        COMBINE_TIME = builder.comment(
                "How long items have to be around before they combine, in ticks, so that all of them can get there.")
                .defineInRange("combineTime", 20, 0, MAX_TICKS);
        builder.pop();
        BEACON_TRANSFORMATION = items(builder, "beacon_transformation", "Transforming items in the beams of beacons");
        BEACON_LEVITATION_HEIGHT = levitationHeight(builder, 12);
        BEACON_HOVER_TIME = hoverTime(builder);
        builder.pop();
        PASS_THROUGH_TRANSFORMATION = items(builder, "pass_through_transformation",
                "Transforming items that pass through blocks, such as portals");
        PASS_THROUGH_LEVITATION_HEIGHT = levitationHeight(builder, 12);
        PASS_THROUGH_HOVER_TIME = hoverTime(builder);
        builder.pop();
        VOID_TRANSFORMATION = items(builder, "void_transformation", "Transforming items that fall into the void");
        VOID_LEVITATION_HEIGHT = levitationHeight(builder, 4);
        builder.pop();
        LUNAR_TRANSFORMATION = items(builder, "lunar_transformation", "Transforming items that are left out under the moon");
        LUNAR_DEFAULT_TIME = defaultTime(builder, 1200);
        LUNAR_LEVITATION_HEIGHT = levitationHeight(builder, 12);
        LUNAR_HOVER_TIME = hoverTime(builder);
        builder.pop();
        SOLAR_TRANSFORMATION = items(builder, "solar_transformation", "Transforming items that are left out in the sun");
        SOLAR_DEFAULT_TIME = defaultTime(builder, 1200);
        SOLAR_LEVITATION_HEIGHT = levitationHeight(builder, 12);
        SOLAR_HOVER_TIME = hoverTime(builder);
        builder.pop();
        DRIPSTONE_TRANSFORMATION = items(builder, "dripstone_transformation",
                "Transforming items below pointed dripstone that drips");
        DRIPSTONE_DEFAULT_TIME = defaultTime(builder, 2400);
        builder.pop();
        ITEM_EXPLOSION = items(builder, "item_explosion", "Transforming items with explosions");
        ITEM_EXPLOSION_REACH = reach(builder);
        ITEM_EXPLOSION_BLAST_PROOF_TIME = blastProofTime(builder);
        builder.pop();

        BLOCK_EXPLOSION = blocks(builder, "block_explosion", "Transforming blocks with explosions");
        BLOCK_EXPLOSION_BLAST_PROOF_TIME = blastProofTime(builder);
        builder.pop();
        ITEM_LIGHTNING = items(builder, "item_lightning", "Transforming items with lightning");
        ITEM_LIGHTNING_REACH = reach(builder);
        ITEM_LIGHTNING_STRIKE_PROOF_TIME = strikeProofTime(builder, 600);
        builder.pop();
        BLOCK_LIGHTNING = blocks(builder, "block_lightning", "Transforming the block that lightning strikes");
        BLOCK_LIGHTNING_STRIKE_PROOF_TIME = strikeProofTime(builder, 600);
        builder.pop();
        ENTITY_LIGHTNING = entities(builder, "entity_lightning", "Transforming mobs with lightning");
        ENTITY_LIGHTNING_STRIKE_PROOF_TIME = builder.comment(
                "How long lightning can't hurt or transform the resulting mobs, in ticks. The one that made them strikes for "
                        + "up to 40.").defineInRange("strikeProofTime", 100, 0, MAX_TICKS);
        builder.pop();
        ITEM_RESONANCE = items(builder, "item_resonance", "Transforming items with sound");
        ITEM_RESONANCE_RANGE = range(builder);
        ITEM_RESONANCE_REACH = reach(builder);
        builder.pop();
        ENTITY_RESONANCE = entities(builder, "entity_resonance", "Transforming mobs with sound");
        ENTITY_RESONANCE_RANGE = range(builder);
        builder.pop();
        BLOCK_LUNAR_TRANSFORMATION = blocks(builder, "block_lunar_transformation",
                "Transforming blocks that are out under the moon");
        BLOCK_LUNAR_DEFAULT_TIME = defaultTime(builder, 6000);
        builder.pop();
        BLOCK_RESONANCE = blocks(builder, "block_resonance", "Transforming blocks with sound");
        BLOCK_RESONANCE_RANGE = builder.comment(
                "How far from the middle of what makes the sound this works, in blocks. With 1, only blocks that touch it.")
                .defineInRange("range", 1., 1, 8);
        builder.pop();
        ENTITY_BEACON_TRANSFORMATION = entities(builder, "entity_beacon_transformation",
                "Transforming mobs in the beams of beacons");
        builder.pop();
        ENTITY_PASS_THROUGH_TRANSFORMATION = entities(builder, "entity_pass_through_transformation",
                "Transforming mobs that pass through blocks, such as portals");
        builder.pop();
        ENTITY_LUNAR_TRANSFORMATION = entities(builder, "entity_lunar_transformation",
                "Transforming mobs that are out under the moon");
        ENTITY_LUNAR_DEFAULT_TIME = defaultTime(builder, 1200);
        builder.pop();
        ENTITY_EXPLOSION = entities(builder, "entity_explosion", "Transforming mobs with explosions");
        ENTITY_EXPLOSION_BLAST_PROOF_TIME = blastProofTime(builder);
        builder.pop();

        SPEC = builder.build();
    }

    private CreativeCraftingConfig() {}

    /** The section for one of the mod's recipe types that take items. */
    public static Section<Item> of(IRecipeTypeInfo type) {
        Section<Item> section = ITEM_SECTIONS.get(type.getId().getPath());
        if (section == null)
            throw new IllegalArgumentException("No config for " + type.getId());
        return section;
    }

    /** Leaves the section open for more. */
    private static Section<Item> items(ModConfigSpec.Builder builder, String name, String comment) {
        builder.comment(comment).push(name);
        var section = new Section<>(enabled(builder), new Filter<>(builder, "itemListMode", "itemList",
                BuiltInRegistries.ITEM, "minecraft:iron_ingot",
                "Item ids such as \"minecraft:iron_ingot\", or item tags such as \"#c:ingots\".",
                "BLACKLIST: works on every item that has a recipe, except for the ones in itemList.",
                "WHITELIST: only works on the items in itemList that have a recipe."));
        ITEM_SECTIONS.put(name, section);
        return section;
    }

    /** Leaves the section open for more, as does {@link #entities}. */
    private static Section<Block> blocks(ModConfigSpec.Builder builder, String name, String comment) {
        builder.comment(comment).push(name);
        return new Section<>(enabled(builder), new Filter<>(builder, "blockListMode", "blockList",
                BuiltInRegistries.BLOCK, "minecraft:cobblestone",
                "Block ids such as \"minecraft:cobblestone\", or block tags such as \"#minecraft:logs\".",
                "BLACKLIST: works on every block that has a recipe, except for the ones in blockList.",
                "WHITELIST: only works on the blocks in blockList that have a recipe."));
    }

    private static Section<EntityType<?>> entities(ModConfigSpec.Builder builder, String name, String comment) {
        builder.comment(comment).push(name);
        return new Section<>(enabled(builder), new Filter<>(builder, "entityListMode", "entityList",
                BuiltInRegistries.ENTITY_TYPE, "minecraft:pig",
                "Entity ids such as \"minecraft:pig\", or entity tags such as \"#minecraft:skeletons\".",
                "BLACKLIST: works on every mob that has a recipe, except for the ones in entityList.",
                "WHITELIST: only works on the mobs in entityList that have a recipe."));
    }

    private static ModConfigSpec.BooleanValue enabled(ModConfigSpec.Builder builder) {
        return builder.comment("Whether this works at all.").define("enabled", true);
    }

    private static ModConfigSpec.IntValue levitationHeight(ModConfigSpec.Builder builder, int height) {
        return builder.comment("How many blocks levitating results float up, unless there is a ceiling.")
                .defineInRange("levitationHeight", height, 0, MAX_LEVITATION_HEIGHT);
    }

    private static ModConfigSpec.IntValue hoverTime(ModConfigSpec.Builder builder) {
        return builder.comment("How long levitating results stay at the top before they drop, in ticks.")
                .defineInRange("hoverTime", 60, 0, MAX_TICKS);
    }

    private static ModConfigSpec.IntValue defaultTime(ModConfigSpec.Builder builder, int ticks) {
        return builder.comment("How long it takes for recipes that don't say so, in ticks.")
                .defineInRange("defaultTime", ticks, 1, 24000);
    }

    private static ModConfigSpec.DoubleValue reach(ModConfigSpec.Builder builder) {
        return builder.comment("How far apart the ingredients of a recipe can be, in blocks.")
                .defineInRange("reach", 1., 0, 8);
    }

    private static ModConfigSpec.DoubleValue range(ModConfigSpec.Builder builder) {
        return builder.comment("How far from the middle of what makes the sound this works, in blocks.")
                .defineInRange("range", 4., 1, 32);
    }

    /** The fires that lightning starts can go on for a while. */
    private static ModConfigSpec.IntValue strikeProofTime(ModConfigSpec.Builder builder, int ticks) {
        return builder.comment("How long lightning and fire can't hurt the resulting items, in ticks.")
                .defineInRange("strikeProofTime", ticks, 0, MAX_TICKS);
    }

    private static ModConfigSpec.IntValue blastProofTime(ModConfigSpec.Builder builder) {
        return builder.comment("How long other explosions can't hurt the results, in ticks.")
                .defineInRange("blastProofTime", 100, 0, MAX_TICKS);
    }

    /** For what can be needed without a world, and so without a server config, such as in Ponder scenes. */
    public static <T> T getOrDefault(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    /** Whether something works, and on what. */
    public record Section<T>(ModConfigSpec.BooleanValue enabled, Filter<T> inputs) {
        public boolean isEnabled() {
            return getOrDefault(enabled);
        }

        /** Never while it is disabled. */
        public boolean allows(Holder<T> input) {
            return isEnabled() && inputs.allows(input);
        }
    }

    /** A blacklist or whitelist of ids and tags. */
    public static final class Filter<T> {
        private final ResourceKey<? extends Registry<T>> registry;
        public final ModConfigSpec.EnumValue<ListMode> mode;
        public final ModConfigSpec.ConfigValue<List<? extends String>> list;
        /** Items in the world are checked all the time, so the list is only parsed when it changes. */
        private volatile Parsed<T> parsed = new Parsed<>(List.of(), Set.of(), List.of());

        private record Parsed<T>(List<? extends String> source, Set<ResourceLocation> ids, List<TagKey<T>> tags) {}

        private Filter(ModConfigSpec.Builder builder, String modeName, String listName, Registry<T> registry,
                String example, String listComment, String... modeComment) {
            this.registry = registry.key();
            mode = builder.comment(modeComment).defineEnum(modeName, ListMode.BLACKLIST);
            list = builder.comment(listComment)
                    .defineListAllowEmpty(listName, List.of(), () -> example, Filter::isIdOrTag);
        }

        public boolean allows(Holder<T> holder) {
            if (!SPEC.isLoaded())
                return true;
            return contains(holder) == (mode.get() == ListMode.WHITELIST);
        }

        private boolean contains(Holder<T> holder) {
            Parsed<T> current = parsed;
            List<? extends String> source = list.get();
            if (current.source != source)
                parsed = current = parse(source);
            return holder.unwrapKey().map(ResourceKey::location).filter(current.ids::contains).isPresent()
                    || current.tags.stream().anyMatch(holder::is);
        }

        private Parsed<T> parse(List<? extends String> source) {
            Set<ResourceLocation> ids = new HashSet<>();
            source.stream().filter(entry -> !entry.startsWith("#")).map(ResourceLocation::parse).forEach(ids::add);
            Stream<TagKey<T>> tags = source.stream().filter(entry -> entry.startsWith("#"))
                    .map(entry -> TagKey.create(registry, ResourceLocation.parse(entry.substring(1))));
            return new Parsed<>(source, ids, tags.toList());
        }

        private static boolean isIdOrTag(Object entry) {
            return entry instanceof String id && !id.isEmpty() && !id.equals("#")
                    && ResourceLocation.tryParse(id.startsWith("#") ? id.substring(1) : id) != null;
        }
    }
}
