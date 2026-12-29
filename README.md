# Creative Crafting

An addon for [Create](https://modrinth.com/mod/create) 6.0.10+ on NeoForge 1.21.1.

## Features

- **Rolling with a crushing wheel**: a single crushing wheel, placed directly on top of a belt and turning in the opposite direction to the belt's pulleys, presses items as they pass underneath, one at a time and as fast as a mechanical press at the same speed. The belt below it gets a casing cover.
- **Pressing with a falling anvil**: an anvil that falls 3 or more blocks presses everything it lands on at once, whole stacks included. It makes iron, golden and copper sheets, and data packs can [add more](#anvil-pressing-recipes). This works on items on the ground, on depots and on belts. As in vanilla, an anvil landing on a block that isn't full, such as a depot or a belt, drops as an item. Recipes can also ask for any other falling block instead, such as sand. They are listed in JEI under Anvil Pressing.
- **Spraying with a fan**: data packs can make an encased fan process items by blowing through any fluid, the way Create washes them with water. The air takes on the colors of the fluid. There are no recipes for this by default, see [below](#spraying-recipes). Every fluid with recipes gets its own page in JEI.
- **Sandblasting with a fan**: an encased fan that blows through sand does to items what sandpaper does, using the same recipes. Data packs can add recipes [only for sandblasting](#sandblasting-recipes). It takes twice as long as washing. Any block tagged as sand works, and the [config](#config) can leave some out. Air passes through these blocks, which are solid to fans otherwise. Recipes are listed in JEI under Bulk Sandblasting.
- **Aqueous crystallization**: data packs can make items combine when they are dropped into a fluid together. They turn into a seed crystal in the color of what it becomes, which has to stay submerged for a while to grow into the result. There are no recipes for this by default, see [below](#aqueous-crystallization-recipes). Every fluid with recipes gets its own page in JEI.
- **Beacon transformation**: data packs can make items turn into something else when they pass through the beam of an active beacon, whether thrown, dropped or launched by a weighted ejector. The result keeps its horizontal velocity while it slowly floats up, stays there for a few seconds and drops, or simply flies on if the recipe says so. There are no recipes for this by default, see [below](#beacon-transformation-recipes). Mobs in the beam can turn into other mobs or items, too. Recipes are listed in JEI under Beacon Transformation and Mob Beacon Beam.
- **Pass-through transformation**: the same with any block that isn't solid, such as nether portals, cobwebs or the Aether's aerclouds. Transformed items come out on the other side of a portal instead of being teleported. There are no recipes for this by default either, see [below](#pass-through-transformation-recipes). This also works for mobs. Recipes are listed in JEI under Pass-Through and Mob Pass-Through.
- **Void transformation**: data packs can make items turn into one or more others when they fall into the void, in the End or any other dimension. The results shoot back up to the height of the player who threw the item, then slowly float up. There are no recipes for this by default, see [below](#void-transformation-recipes). Recipes are listed in JEI under Void Transformation.
- **Explosions**: data packs can make explosions turn items into other items, and blocks and mobs into others or into items. Recipes can ask for a certain source, such as TNT, a creeper or a ghast. There are no recipes for this by default, see [below](#explosion-recipes). Recipes are listed in JEI under Item, Block and Mob Explosion.
- **Lightning**: data packs can make lightning turn items into other items, and the block or mobs it strikes into others or into items. There are no recipes for this by default, see [below](#lightning-recipes). Recipes are listed in JEI under Item, Block and Mob Lightning Strike.
- **Resonance**: data packs can make note blocks, bells and steam whistles transform items and mobs near them, and blocks next to them, if they play the right note. Items can also be on depots and belts. There are no recipes for this by default, see [below](#resonance-recipes). Recipes are listed in JEI under Item, Block and Mob Resonance.
- **Lunar transformation**: data packs can make items turn into something else when they are left out at night under a certain phase of the moon. There are no recipes for this by default, see [below](#lunar-transformation-recipes). This also works for blocks and mobs. Recipes are listed in JEI under Lunar Transformation, Lunar Blocks and Lunar Mobs.
- **Solar transformation**: the same in the sun, if need be only at a certain time of day. A bar on the item shows how far along it is. There are no recipes for this by default, see [below](#solar-transformation-recipes). Recipes are listed in JEI under Solar Transformation.
- **Dripstone transformation**: data packs can make items turn into something else below a stalactite that drips water or lava. There are no recipes for this by default, see [below](#dripstone-transformation-recipes). Recipes are listed in JEI under Dripstone Transformation.
- **More steps for sequenced assemblies**: spraying, sandblasting and item resonance can be steps of Create's sequenced assemblies, see [below](#sequenced-assembly-recipes).
- **Incomplete items**: data packs can use one item for the unfinished stages of all their sequenced assemblies, which looks like what it becomes, see [below](#sequenced-assembly-recipes).
- **Conditions**: every recipe can be limited to dimensions, biomes, heights and weather, see [below](#conditions).
- **KubeJS support**: server scripts can add all of these recipes, and react to or prevent what they do, see [below](#kubejs).

## Config

`config/creative_crafting-server.toml`, or the mod's config screen while in a world. Servers send theirs to clients.

There is a section for each recipe type, named like it, and one called `rolling` for crushing wheels on belts. All of them have:

- `enabled`: `false` turns the recipe type off entirely, including its pages in JEI. Everything then behaves as it does without this mod: fans stop at sand, for example, and belts ignore crushing wheels. Seed crystals that are already there stop growing and keep their progress.
- `itemListMode`: with `BLACKLIST`, the default, it works on every item that has a recipe, except for the ones in `itemList`. With `WHITELIST`, only on the ones in `itemList`.
- `itemList`: item ids such as `"minecraft:iron_ingot"`, or item tags such as `"#c:ingots"`. Empty by default. These are the items that go in, not the results. Items that aren't allowed are never used up as one of several ingredients either.

The sections that start with `block_` have `blockListMode` and `blockList` instead, for the blocks that are transformed. The ones that start with `entity_` have `entityListMode` and `entityList`, for the mobs.

Some sections have more:

- `levitationHeight`, in `beacon_transformation`, `pass_through_transformation`, `lunar_transformation`, `solar_transformation` and `void_transformation`: how many blocks levitating results float up, from 0 to 64. 12 by default, and 4 for the void. Higher ones start off faster.
- `hoverTime`, in `beacon_transformation`, `pass_through_transformation`, `lunar_transformation` and `solar_transformation`: how long levitating results stay at the top before they drop, in ticks (20 per second). 60 by default.
- `encaseBelt`, in `rolling`: whether the belt below the wheel gets a casing cover. `true` by default.
- `defaultHeight`, in `anvil_pressing`: how many blocks an anvil or other block has to fall for recipes without a `height`, which includes the mod's own. 3 by default.
- `combineTime`, in `aqueous_crystallization`: how long items have to be around before they combine, in ticks. 20 by default.
- `reach`, in `aqueous_crystallization`, `item_explosion`, `item_lightning` and `item_resonance`: how far apart ingredients can be, in blocks. 1 by default.
- `blastProofTime`, in `item_explosion`, `block_explosion` and `entity_explosion`: how long other explosions can't hurt the results, in ticks. 100 by default.
- `strikeProofTime`, in `item_lightning`, `block_lightning` and `entity_lightning`: how long lightning can't hurt or transform the results, in ticks. Fire can't hurt resulting items for as long either, as lightning starts fires. 600 by default, and 100 for mobs.
- `range`, in `item_resonance` and `entity_resonance`: how far from the middle of the block that makes the sound it works, in blocks. 4 by default. For `block_resonance` it is 1, so only blocks that touch it, and up to 8.
- `defaultTime`, in the sections for the moon, the sun and dripstone: how long it takes for recipes without a `processing_time`, in ticks. 1200 by default, 2400 for dripstone, and 6000 for blocks under the moon.

In `sandblasting`:

- `timeMultiplier`: how many times as long as washing it takes. 2 by default.
- `sandListMode`: with `BLACKLIST`, the default, fans sandblast with every block tagged as sand except for the ones in `sandList`. With `WHITELIST`, only with the ones in `sandList`, which still have to be tagged as sand.
- `sandList`: block ids such as `"minecraft:red_sand"`, or block tags such as `"#c:sands/red"`. Empty by default.

Fans stop at sands that are left out, as at any other solid block. Blocks count as sand if they are in `#minecraft:sand` or `#c:sands`. Data packs can add others to the block tag `creative_crafting:fan_processing_catalysts/sandblasting`.

JEI shows changes to the config after rejoining the world.

Each player also has `config/creative_crafting-client.toml`, which is in the config screen as well:

- `showTransformationBars`: whether items in the world have a bar above them that shows how far along their transformation is. On by default. The bar on items in inventories always shows.

## Conditions

Every recipe type below can have these, all of them optional:

```json
"dimension": "minecraft:the_nether",
"biome": "#minecraft:is_forest",
"min_y": 0,
"max_y": 64,
"weather": ["rain", "thunder"]
```

- `dimension`: a dimension, or a list of them.
- `biome`: a biome, a tag or a list of biomes.
- `min_y` and `max_y`: the lowest and highest block it works at.
- `weather`: `clear`, `rain` or `thunder`, or a list of them. Thunderstorms count as rain as well. This is the weather of the whole world, so it can be `rain` in a desert.

They have to be met where the item, block or mob is, or for explosions, lightning and sound, where those come from. Recipes with conditions come before ones without, so the same item can become something special in one place and something else everywhere else. JEI marks them with a map, which lists the conditions.

## Anvil pressing recipes

Data packs can add recipes of the type `creative_crafting:anvil_pressing`, in `data/<namespace>/recipe/`. They are separate from Create's `create:pressing` recipes and written the same way, plus an optional `falling_block` and `height`:

```json
{
  "type": "creative_crafting:anvil_pressing",
  "ingredients": [{ "tag": "c:ingots/brass" }],
  "results": [{ "id": "create:brass_sheet" }],
  "height": 5
}
```

- `ingredients`: exactly one item or tag.
- `results`: up to two items, each with an optional `count` and `chance`.
- `falling_block`: what has to fall. A block, a tag such as `"#minecraft:sand"`, or a list of blocks. Any anvil if it is left out. It can be any block that falls, such as sand, gravel, concrete powder or a dragon egg.
- `height`: how many blocks it has to fall, as a whole number from 1. If it is left out, it is `defaultHeight` in the [config](#config), which is 3 by default. If an item has several recipes for the block, the one with the greatest height that it fell far enough for is used, and among those, one that names the block.

The mod's own recipes are `creative_crafting:anvil_pressing/iron_ingot`, `gold_ingot` and `copper_ingot`. Replace a file at the same path to change one.

## Spraying recipes

Data packs can add recipes of the type `creative_crafting:spraying`, in `data/<namespace>/recipe/`. They are written like Create's `create:splashing` recipes, plus a `fluid`:

```json
{
  "type": "creative_crafting:spraying",
  "fluid": "create:honey",
  "ingredients": [{ "item": "minecraft:apple" }],
  "results": [{ "id": "create:honeyed_apple" }]
}
```

- `fluid`: what the fan has to blow through, still or flowing. A fluid, a tag such as `"#c:honey"`, or a list of fluids. It has to be a fluid that can be placed in the world.
- `ingredients`: exactly one item or tag.
- `results`: up to 12 items, each with an optional `count` and `chance`.

Water and lava don't work here, as fans already wash and smelt with them. Use `create:splashing` and smelting recipes for those. The same goes for any other fluid in one of Create's `fan_processing_catalysts` tags.

## Sandblasting recipes

Everything that sandpaper can do, meaning recipes of the type `create:sandpaper_polishing`, also works by sandblasting. Data packs can add recipes that only work by sandblasting, with the type `creative_crafting:sandblasting`, in `data/<namespace>/recipe/`:

```json
{
  "type": "creative_crafting:sandblasting",
  "ingredients": [{ "item": "minecraft:sandstone" }],
  "results": [{ "id": "minecraft:smooth_sandstone" }]
}
```

- `ingredients`: exactly one item or tag.
- `results`: exactly one item, with an optional `count` and `chance`.

If an item has both kinds of recipe, this one is used.

## Aqueous crystallization recipes

Data packs can add recipes of the type `creative_crafting:aqueous_crystallization`, in `data/<namespace>/recipe/`. They are written like Create's `create:mixing` recipes, plus a `fluid`:

```json
{
  "type": "creative_crafting:aqueous_crystallization",
  "fluid": "minecraft:water",
  "ingredients": [
    { "tag": "c:gems/quartz" },
    { "item": "minecraft:redstone" },
    { "item": "minecraft:redstone" }
  ],
  "results": [{ "id": "create:rose_quartz", "count": 2 }],
  "processing_time": 1200
}
```

- `fluid`: what the items have to be in, still or flowing. A fluid, a tag such as `"#c:honey"`, or a list of fluids. It has to be a fluid that can be placed in the world. Water and lava work too.
- `ingredients`: 1 to 9 items or tags. Repeat one to need more of it.
- `results`: 1 to 9 items, each with an optional `count` and `chance`. The seed crystal gets its color from the first one.
- `processing_time`: how long the seed crystal has to be submerged, in ticks (20 per second).

The ingredients have to be within about a block of each other, and combine after a second. Whole stacks combine at once, into a stack of seed crystals that grows as fast as a single one. If several recipes fit, the one with the most ingredients is used.

A seed crystal shows its progress as a bar. It can be picked up and put back at any time: it only grows while it is in the right fluid, and keeps its progress otherwise. It doesn't despawn while it grows.

Lava burns ingredients and results as usual, so recipes in lava should only use items that are fireproof, such as netherite. Seed crystals are fireproof.

## Beacon transformation recipes

Data packs can add recipes of the type `creative_crafting:beacon_transformation`, in `data/<namespace>/recipe/`:

```json
{
  "type": "creative_crafting:beacon_transformation",
  "ingredients": [{ "item": "minecraft:quartz" }],
  "results": [{ "id": "minecraft:amethyst_shard" }]
}
```

- `ingredients`: exactly one item or tag.
- `results`: exactly one item, with an optional `count` and `chance`.
- `levitate`: whether the result floats up, `true` if it is left out. With `false` it falls as usual, and keeps the vertical velocity of the item as well as the horizontal one.

Whole stacks are transformed at once. The result keeps the horizontal velocity of the item. If it levitates, it always floats up at the same speed: about 12 blocks, which the [config](#config) can change, or up to the ceiling. There is little to slow it down in the air, so fast items end up far behind the beacon. It isn't transformed again, even if there is a recipe for it, until it has been picked up or, for example, a fan has turned it into something else.

### Mobs in beams

Recipes of the type `creative_crafting:entity_beacon_transformation` do the same to mobs:

```json
{
  "type": "creative_crafting:entity_beacon_transformation",
  "entity": "minecraft:vex",
  "result_entity": "minecraft:allay"
}
```

- `entity`, and `result_entity` or `results`: as for [lightning](#mobs). Mobs keep the same things.

The result doesn't float up. It isn't transformed again until it has left the beam.

## Pass-through transformation recipes

Data packs can add recipes of the type `creative_crafting:pass_through_transformation`, in `data/<namespace>/recipe/`. They are written the same way as [beacon transformation recipes](#beacon-transformation-recipes), plus the `block` to pass through:

```json
{
  "type": "creative_crafting:pass_through_transformation",
  "block": "#aether:aerclouds",
  "ingredients": [{ "item": "minecraft:quartz" }],
  "results": [{ "id": "minecraft:amethyst_shard" }],
  "levitate": false
}
```

- `block`: a block, a tag or a list of blocks. Items have to be able to get inside, so solid blocks never work.
- `ingredients`, `results` and `levitate`: as for beacons. The same item can become different things in different blocks.

Items are transformed as soon as they touch the block. Without `levitate`, the result has the velocity that the item has at that moment, including what the block did to it: blue aerclouds still throw it up, and cobwebs still stop it.

For nether portals, use `minecraft:nether_portal`. They work in any dimension, unless the recipe has [conditions](#conditions). If the result is too slow to leave the portal, it stays there, and doesn't go to the Nether. Items without a recipe go through the portal as usual.

### Mobs in blocks

Recipes of the type `creative_crafting:entity_pass_through_transformation` do the same to mobs:

```json
{
  "type": "creative_crafting:entity_pass_through_transformation",
  "entity": "minecraft:pig",
  "result_entity": "minecraft:hoglin",
  "block": "minecraft:nether_portal"
}
```

- `block`: as for items.
- `entity`, and `result_entity` or `results`: as for [lightning](#mobs). Mobs keep the same things.

Mobs are transformed as soon as they touch the block, and not again until they have left it. In a portal, the result stays in this dimension.

## Void transformation recipes

Data packs can add recipes of the type `creative_crafting:void_transformation`, in `data/<namespace>/recipe/`:

```json
{
  "type": "creative_crafting:void_transformation",
  "ingredients": [{ "item": "minecraft:iron_block" }],
  "results": [
    { "id": "minecraft:netherite_scrap" },
    { "id": "minecraft:obsidian", "count": 2, "chance": 0.5 }
  ],
  "dimension": "minecraft:the_end"
}
```

- `ingredients`: exactly one item or tag.
- `results`: 1 to 9 items, each with an optional `count` and `chance`.
- `dimension`: the dimension whose void it has to fall into, or a list of them. `minecraft:the_end` if it is left out. The other [conditions](#conditions) work as well, except for `min_y` and `max_y`.

Whole stacks are transformed at once, as soon as they are below the lowest height for blocks. The results go straight up, through any blocks in the way. They stop at the height that the player who threw the item is at by then. If it wasn't thrown by a player, or they are gone, in another dimension or in the void themselves, that is the height that the item came from instead. If there are blocks at that height, they go on until they are out of them.

From there, they slowly float up about 4 blocks, which the [config](#config) can change, or up to the ceiling. Unlike the results of beacons, they don't drop, as they would fall back into the void. They stay at the top until they are picked up or despawn after the usual 5 minutes. They aren't transformed again until they have been picked up.

## Explosion recipes

Data packs can add recipes for items, blocks and mobs, in `data/<namespace>/recipe/`. All of them can have a `source`:

- `source`: what has to explode. An entity, a tag such as `"#minecraft:skeletons"`, or a list of entities. Any explosion works if it is left out. Some examples are `minecraft:tnt`, `minecraft:tnt_minecart`, `minecraft:creeper`, `minecraft:end_crystal` and `minecraft:wither_skull`. A projectile also counts as whoever shot it, so `minecraft:ghast` works, while `minecraft:fireball` includes fireballs that weren't shot by a ghast. Beds and respawn anchors aren't entities, so they only work for recipes without a source.

Recipes with a source come before ones without. Wind charges don't count as explosions.

### Items

Recipes of the type `creative_crafting:item_explosion` are written like Create's `create:mixing` recipes:

```json
{
  "type": "creative_crafting:item_explosion",
  "ingredients": [
    { "item": "minecraft:coal_block" },
    { "item": "minecraft:coal_block" },
    { "item": "minecraft:gunpowder" }
  ],
  "results": [
    { "id": "minecraft:diamond" },
    { "id": "minecraft:charcoal", "count": 2, "chance": 0.5 }
  ],
  "source": ["minecraft:creeper", "minecraft:ghast"]
}
```

- `ingredients`: 1 to 9 items or tags. Repeat one to need more of it.
- `results`: 1 to 9 items, each with an optional `count` and `chance`.

The ingredients have to be lying in the world within about a block of each other, and one explosion has to hit all of them: they have to be within twice the power of the explosion (8 blocks for TNT) and not behind a wall. Whole stacks are transformed at once. If several recipes fit, the one with the most ingredients goes first, and the others get what is left. Whatever isn't used is blown up as usual.

### Blocks

Recipes of the type `creative_crafting:block_explosion` turn a block into another one in the same place, or into items:

```json
{
  "type": "creative_crafting:block_explosion",
  "block": "#minecraft:oak_logs",
  "result_block": "minecraft:basalt"
}
```

```json
{
  "type": "creative_crafting:block_explosion",
  "block": "minecraft:cobblestone",
  "results": [{ "id": "minecraft:flint", "count": 3 }],
  "source": "minecraft:tnt"
}
```

- `block`: a block, a tag or a list of blocks. What is in chests, shulker boxes and the like drops.
- `result_block`: the block that replaces it. It keeps properties that both have, such as the direction of a log.
- `results`: up to 9 items to drop instead of the usual ones, each with an optional `count` and `chance`. A recipe has either this or a `result_block`.

This happens to blocks that the explosion would have destroyed, so not to ones that are too blast resistant or, for mobs, when the `mobGriefing` game rule is off.

Items made by explosions can't be hurt by others for 5 seconds, so that they survive several TNT going off together. Blocks can be.

### Mobs in explosions

Recipes of the type `creative_crafting:entity_explosion` turn a mob into another one, or into items:

```json
{
  "type": "creative_crafting:entity_explosion",
  "entity": "minecraft:slime",
  "result_entity": "minecraft:magma_cube",
  "source": "minecraft:tnt"
}
```

- `entity`, and `result_entity` or `results`: as for [lightning](#mobs). Mobs keep the same things.

This works on every mob that the explosion would hurt, which it then doesn't. Other explosions can't hurt or transform the result for 5 seconds either.

## Lightning recipes

Data packs can add recipes for items, blocks and mobs, in `data/<namespace>/recipe/`. Any lightning works, from storms, tridents with Channeling or commands, but not lightning that is only for looks.

### Items

Recipes of the type `creative_crafting:item_lightning` are written like the ones for [explosions](#items), without a `source`:

```json
{
  "type": "creative_crafting:item_lightning",
  "ingredients": [
    { "item": "minecraft:copper_ingot" },
    { "item": "minecraft:copper_ingot" },
    { "item": "minecraft:redstone" }
  ],
  "results": [{ "id": "create:electron_tube" }]
}
```

- `ingredients`: 1 to 9 items or tags. Repeat one to need more of it.
- `results`: 1 to 9 items, each with an optional `count` and `chance`.

The ingredients have to be lying in the world within about a block of each other, and within 3 blocks of where the lightning strikes. Whole stacks are transformed at once. If several recipes fit, the one with the most ingredients goes first. Whatever isn't used is destroyed as usual.

### Blocks

Recipes of the type `creative_crafting:block_lightning` turn the block that is struck into another one, or into items:

```json
{
  "type": "creative_crafting:block_lightning",
  "block": "#minecraft:sand",
  "result_block": "minecraft:glass"
}
```

- `block`: a block, a tag or a list of blocks.
- `result_block` or `results`: as for [explosions](#blocks).

A lightning rod passes it on to the block that it is attached to, unless there is a recipe for the rod itself.

### Mobs

Recipes of the type `creative_crafting:entity_lightning` turn a mob into another one, or into items:

```json
{
  "type": "creative_crafting:entity_lightning",
  "entity": ["minecraft:zombie", "minecraft:husk"],
  "result_entity": "minecraft:stray"
}
```

- `entity`: an entity, a tag such as `"#minecraft:skeletons"`, or a list of entities.
- `result_entity`: the mob that it becomes.
- `results`: up to 9 items that it turns into, each with an optional `count` and `chance`. A recipe has either this or a `result_entity`. The mob leaves nothing else, apart from what it was given: equipment that it always drops, saddles, leads and the contents of chests.

This works on every mob within 3 blocks of where the lightning strikes, and replaces what lightning does to them otherwise, such as turning pigs into zombified piglins. The new mob isn't hurt.

A mob keeps the name, equipment, effects, share of health and tags of the old one, whether it is a baby, its owner and its leash, as far as it can have them. It also stays in its vehicle, and doesn't despawn if the old one wouldn't. Saddles and the contents of chests drop. Only mobs work, so not players, armor stands or minecarts.

Results can't be hurt or transformed by lightning for a while, as each one strikes several times. Items are also safe from the fires that it starts. The [config](#config) can change for how long.

## Resonance recipes

Data packs can add recipes for items, blocks and mobs, in `data/<namespace>/recipe/`:

```json
{
  "type": "creative_crafting:item_resonance",
  "ingredients": [{ "item": "minecraft:amethyst_shard" }],
  "results": [{ "id": "minecraft:echo_shard" }],
  "source": "minecraft:note_block",
  "note": 12
}
```

```json
{
  "type": "creative_crafting:entity_resonance",
  "entity": "minecraft:cow",
  "result_entity": "minecraft:mooshroom",
  "source": ["minecraft:bell", "create:peculiar_bell"]
}
```

```json
{
  "type": "creative_crafting:block_resonance",
  "block": "minecraft:stone_bricks",
  "result_block": "minecraft:cracked_stone_bricks"
}
```

- `ingredients` and `results`: as for [lightning](#items-1).
- `entity`, and `result_entity` or `results`: as for [lightning](#mobs). Mobs keep the same things.
- `block`, and `result_block` or `results`: as for [explosions](#blocks).
- `source`: what has to make the sound. A block, a tag or a list of blocks. Any of the ones below if it is left out.
- `note`: the note it has to play, from 0 to 24 as on a note block. Any note, or none, if it is left out.

These make sounds:

- Note blocks. With a mob head on top they always sound the same, so they don't have a note.
- Bells, including Create's peculiar and haunted bells. They don't have a note.
- Create's steam whistles, when they turn on and once per second while they are on. Without extensions they play note 24, and one less for every half block that they are taller. The size doesn't matter.

This works on items and mobs within 4 blocks of the source, and on blocks that touch it, which the [config](#config) can change. Recipes with a note come first, then ones with a source. Each sound transforms something only once, so if there is a recipe for the result as well, the next sound does that.

Items can lie on the ground, on a depot or on a belt. For a stack on a depot or belt, further ingredients have to lie on the ground next to it.

## Lunar transformation recipes

Data packs can add recipes of the type `creative_crafting:lunar_transformation`, in `data/<namespace>/recipe/`:

```json
{
  "type": "creative_crafting:lunar_transformation",
  "phase": "full_moon",
  "ingredients": [{ "item": "minecraft:quartz" }],
  "results": [{ "id": "minecraft:amethyst_shard" }],
  "processing_time": 2400
}
```

- `phase`: `full_moon`, `waning_gibbous`, `third_quarter`, `waning_crescent`, `new_moon`, `waxing_crescent`, `first_quarter` or `waxing_gibbous`, or a list of them. The moon goes through them in this order, one per night, and new worlds start with a full moon.
- `processing_time`: how long the item has to be out, in ticks (20 per second). If it is left out, it is `defaultTime` in the [config](#config), which is 1200 by default. A night has about 11000.
- `ingredients`, `results` and `levitate`: as for [beacons](#beacon-transformation-recipes).

The item has to lie in the world at night, with nothing between it and the sky, and it can't be raining. It keeps its progress when the moon is gone, but not when it is picked up. It doesn't despawn while the moon shines on it. This only works in dimensions with a day and night.

### Blocks under the moon

Recipes of the type `creative_crafting:block_lunar_transformation` do the same to blocks:

```json
{
  "type": "creative_crafting:block_lunar_transformation",
  "block": "minecraft:copper_block",
  "result_block": "minecraft:oxidized_copper",
  "phase": ["full_moon", "new_moon"]
}
```

- `block`, and `result_block` or `results`: as for [explosions](#blocks).
- `processing_time`: how long it takes on average, 6000 ticks by default. Like copper that oxidizes, each block changes at its own time, and doesn't keep track of how long it has been out.

It has to be the highest block, with nothing above it, near a player.

### Mobs under the moon

Recipes of the type `creative_crafting:entity_lunar_transformation` do the same to mobs:

```json
{
  "type": "creative_crafting:entity_lunar_transformation",
  "entity": "minecraft:villager",
  "result_entity": "minecraft:witch",
  "phase": "full_moon"
}
```

- `entity`, and `result_entity` or `results`: as for [lightning](#mobs). Mobs keep the same things.
- `phase` and `processing_time`: as for items. Mobs keep their progress when they go inside.

## Solar transformation recipes

Data packs can add recipes of the type `creative_crafting:solar_transformation`, in `data/<namespace>/recipe/`:

```json
{
  "type": "creative_crafting:solar_transformation",
  "ingredients": [{ "item": "minecraft:kelp" }],
  "results": [{ "id": "minecraft:dried_kelp" }],
  "processing_time": 2400,
  "min_time": 4000,
  "max_time": 8000
}
```

- `processing_time`: how long the item has to be out, in ticks (20 per second). If it is left out, it is `defaultTime` in the [config](#config), which is 1200 by default.
- `min_time` and `max_time`: the time of day in which this works, as in `/time set`: 0 is sunrise, 6000 noon and 12000 sunset. Both are optional, and the whole day works without them. If `min_time` is later than `max_time`, it goes on over midnight, though the sun still has to be up.
- `ingredients`, `results` and `levitate`: as for [beacons](#beacon-transformation-recipes).

The item has to lie in the world by day, with nothing between it and the sky, and it can't be raining. A bar above it, and on it in inventories, shows how long it has been out. Unlike under the moon, it keeps this when it is picked up, so it only stacks with items that have been out for as long. It doesn't despawn while the sun shines on it. This only works in dimensions with a day and night.

## Dripstone transformation recipes

Data packs can add recipes of the type `creative_crafting:dripstone_transformation`, in `data/<namespace>/recipe/`:

```json
{
  "type": "creative_crafting:dripstone_transformation",
  "ingredients": [{ "item": "minecraft:cobblestone" }],
  "results": [{ "id": "minecraft:mossy_cobblestone" }],
  "fluid": "minecraft:water"
}
```

- `fluid`: what has to drip, `minecraft:water`, `minecraft:lava` or a list.
- `processing_time`: how long it takes, in ticks. If it is left out, it is `defaultTime` in the [config](#config), which is 2400 by default.
- `ingredients` and `results`: as for [beacons](#beacon-transformation-recipes).

The item has to lie where a cauldron would fill up: at most 11 blocks below the tip of a stalactite of pointed dripstone, with the fluid above the block that the stalactite hangs from. The result stays there. Progress is lost when the item is picked up, and it doesn't despawn meanwhile.

## Sequenced assembly recipes

`creative_crafting:spraying`, `creative_crafting:sandblasting` and `creative_crafting:item_resonance` recipes can be steps in the `sequence` of Create's sequenced assemblies, on belts, on depots and on the ground:

```json
{
  "type": "creative_crafting:spraying",
  "fluid": "create:honey",
  "ingredients": [{ "item": "creative_crafting:incomplete_item" }],
  "results": [{ "id": "creative_crafting:incomplete_item" }]
}
```


Resonance steps can have more ingredients after the transitional item, up to 9 in all:

```json
{
  "type": "creative_crafting:item_resonance",
  "source": "minecraft:note_block",
  "note": 12,
  "ingredients": [{ "item": "creative_crafting:incomplete_item" }, { "item": "minecraft:echo_shard" }],
  "results": [{ "id": "creative_crafting:incomplete_item" }]
}
```

The others have to lie on the ground within about a block of the item, even if that is on a belt or depot. Each sound does one step to every item it reaches that has all it needs. Incomplete items don't stack, so put items on depots one at a time, as for other sequenced assemblies. Depots and belts have to be within the `range` of the sound, like items.

Sequenced assemblies need a transitional item, which usually means adding one per recipe. Data packs can use `creative_crafting:incomplete_item` for all of theirs instead:

```json
{
  "type": "create:sequenced_assembly",
  "ingredient": { "item": "minecraft:smooth_stone" },
  "transitional_item": { "id": "creative_crafting:incomplete_item" },
  "sequence": [
    {
      "type": "create:deploying",
      "ingredients": [{ "item": "creative_crafting:incomplete_item" }, { "item": "minecraft:coal" }],
      "results": [{ "id": "creative_crafting:incomplete_item" }]
    }
  ],
  "loops": 2,
  "results": [{ "id": "minecraft:furnace" }]
}
```

It is named after the first of the `results`, here "Incomplete Furnace", and looks like it: blocks have a hole with gears in one corner, and other items are a box in the same color. So are blocks that have no room for the hole, such as stairs, or that aren't drawn from a normal model, such as chests.

Recipes with the same `ingredient` need different first steps, or only one of them can ever be made. That goes for any transitional item.

## KubeJS

With [KubeJS](https://modrinth.com/mod/kubejs) and [KubeJS Create](https://modrinth.com/mod/kubejs-create) 2101.3.1+ installed, server scripts can add all of these recipes. They go in `kubejs/server_scripts/`:

```js
ServerEvents.recipes(event => {
  const cc = event.recipes.creative_crafting

  // Results, ingredient
  cc.anvil_pressing('create:brass_sheet', '#c:ingots/brass').height(5)
  cc.anvil_pressing('minecraft:bread', 'minecraft:wheat').fallingBlock('#minecraft:sand')
  cc.sandblasting('minecraft:smooth_sandstone', 'minecraft:sandstone')
  cc.beacon_transformation('minecraft:amethyst_shard', 'minecraft:quartz').levitate(false)
  cc.void_transformation(['minecraft:netherite_scrap', CreateItem.of('2x minecraft:obsidian', 0.5)], 'minecraft:iron_block')
    .dimension('minecraft:overworld')
  cc.solar_transformation('minecraft:dried_kelp', 'minecraft:kelp').minTime(4000).maxTime(8000)

  // Results, ingredient, fluid
  cc.spraying('create:honeyed_apple', 'minecraft:apple', 'create:honey')

  cc.dripstone_transformation('minecraft:mossy_cobblestone', 'minecraft:cobblestone', 'minecraft:water')

  // Results, ingredient, block
  cc.pass_through_transformation('minecraft:amethyst_shard', 'minecraft:quartz', 'minecraft:nether_portal').levitate(false)

  // Results, ingredients, fluid, processing time
  cc.aqueous_crystallization('2x create:rose_quartz', ['#c:gems/quartz', '2x minecraft:redstone'], 'minecraft:water', '60s')

  // Results, ingredients
  cc.item_explosion(['minecraft:diamond', CreateItem.of('2x minecraft:charcoal', 0.5)], ['2x minecraft:coal_block', 'minecraft:gunpowder'])
    .source(['minecraft:creeper', 'minecraft:ghast'])

  cc.item_lightning('create:electron_tube', ['2x minecraft:copper_ingot', 'minecraft:redstone'])
  cc.item_resonance('minecraft:echo_shard', 'minecraft:amethyst_shard').source('minecraft:note_block').note(12)

  // Results, ingredient, phase, and optionally a processing time
  cc.lunar_transformation('minecraft:amethyst_shard', 'minecraft:quartz', 'full_moon', '120s')

  // Resulting mob, mob
  cc.entity_lightning('minecraft:stray', ['minecraft:zombie', 'minecraft:husk'])
  cc.entity_resonance('minecraft:mooshroom', 'minecraft:cow').source('minecraft:bell')
  cc.entity_explosion('minecraft:magma_cube', 'minecraft:slime')
  cc.entity_beacon_transformation('minecraft:allay', 'minecraft:vex')
  cc.entity_pass_through_transformation('minecraft:hoglin', 'minecraft:pig', 'minecraft:nether_portal')
  cc.entity_lunar_transformation('minecraft:witch', 'minecraft:villager', 'full_moon')
  // Or a mob alone, for items
  cc.entity_lightning('minecraft:creeper').results('5x minecraft:gunpowder')

  // Block, and then either a result block or results
  cc.block_lightning('#minecraft:sand').resultBlock('minecraft:glass')
  cc.block_explosion('#minecraft:oak_logs').resultBlock('minecraft:basalt')
  cc.block_explosion('minecraft:cobblestone').results('3x minecraft:flint').source('minecraft:tnt')
  cc.block_resonance('minecraft:stone_bricks').resultBlock('minecraft:cracked_stone_bricks')
  cc.block_lunar_transformation('minecraft:copper_block', 'full_moon').resultBlock('minecraft:oxidized_copper')

  // Conditions, for any of them
  cc.item_lightning('minecraft:diamond', 'minecraft:coal_block').dimension('minecraft:overworld')
    .biome('#minecraft:is_mountain').minY(100).weather('thunder')
})
```

Everything means the same as in the JSON recipes above, with the same limits and defaults:

- `height`, `fallingBlock`, `levitate`, `source`, `note`, `processingTime` for the moon, the sun and dripstone, and the conditions are optional.
- Results and ingredients can be a single one or a list. `'3x minecraft:redstone'` as an ingredient is the same as repeating it 3 times.
- Set `results` or `resultBlock` for blocks, and `results` for mobs, with a function if they turn into items.
- `CreateItem.of(item, chance)` is a result with a chance from 0 to 1.
- Fluids, blocks, mobs and sources can be an id, a tag such as `'#c:honey'`, or a list of ids.
- `processing_time` is a number of ticks, or a duration such as `'60s'`.

Seed crystals remember the id of their recipe, so give crystallization recipes a fixed one by adding, for example, `.id('mypack:rose_quartz')`. Otherwise it can change along with the script, and seed crystals that are already there stop growing.

`event.remove` works on these recipes too, for example `event.remove({ id: 'creative_crafting:anvil_pressing/iron_ingot' })`, as do `event.replaceInput` and `event.replaceOutput` for the items in them.

### Events

`CreativeCraftingEvents.transform` fires right before something is transformed. Scripts can prevent it with `event.cancel()`, or make more happen, such as giving the player a stage:

```js
CreativeCraftingEvents.transform('item_lightning', event => {
  const player = event.player ?? event.getNearestPlayer(16)
  if (!player || !player.stages.has('storms')) event.cancel()
})
```

The recipe type can be left out to hear about all of them. The event has:

- `type`, `recipe` and `recipeId`.
- `level`, `x`, `y`, `z` and `block`: where it happens.
- `items`: copies of the items that go in, empty for blocks and mobs.
- `entity`: the mob, or the item in the world. `null` for blocks, and for items on depots and belts.
- `player`: who threw the item or owns the mob, or `null`.
- `getNearestPlayer(range)`: the closest player within that many blocks, or `null`.

Items and mobs that it was cancelled for are left alone for a second before it fires for them again. Those that need time start over. Explosions and lightning do what they usually do instead. It doesn't fire for crushing wheels on belts.

Mods can listen to `TransformationEvent` on NeoForge's event bus.

### Incomplete items

[Incomplete items](#sequenced-assembly-recipes) work in KubeJS Create's sequenced assemblies:

```js
ServerEvents.recipes(event => {
  const incomplete = 'creative_crafting:incomplete_item'
  event.recipes.create.sequenced_assembly('minecraft:furnace', 'minecraft:smooth_stone', [
    event.recipes.create.deploying(incomplete, [incomplete, 'minecraft:coal'])
  ]).transitionalItem(incomplete).loops(2)
})
```

## Development

- `.\run-client.ps1` builds the mod and starts the dev client.
- `.\gradlew.bat build` builds the jar into `build/libs`.
- `.\gradlew.bat runGameTestServer` runs the GameTests in `src/gametest`.
- `.\gradlew.bat runScreenshots` builds a demo in a new world, saves screenshots of it to `run-screenshots/screenshots` and quits. The environment variable `CREATIVE_CRAFTING_SHOTS`, a regular expression such as `7_jei_4.`, picks some of them.

## License

GPL-3.0-or-later. See [LICENSE](LICENSE).
