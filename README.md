# Creative Crafting

Howdy! Creative Crafting is an addon for [Create](https://modrinth.com/mod/create) 6.0.10+ on NeoForge 1.21.1. It gives you a pile of new ways to craft things in the world, like dropping anvils on them, blowing them up, leaving them out under a full moon, or playing them the right note.

Most of these recipe types ship empty on purpose. You decide what they make, using a data pack or KubeJS, and this guide covers how.

**Contents**

- [What works out of the box](#what-works-out-of-the-box)
- [Pick a recipe type](#pick-a-recipe-type)
- [Your first recipe](#your-first-recipe)
- [Fields that show up everywhere](#fields-that-show-up-everywhere)
- [Conditions](#conditions)
- Recipe types
  - [Anvil pressing](#anvil-pressing)
  - [Spraying](#spraying)
  - [Sandblasting](#sandblasting)
  - [Aqueous crystallization](#aqueous-crystallization)
  - [Beacon transformation](#beacon-transformation)
  - [Pass-through transformation](#pass-through-transformation)
  - [Void transformation](#void-transformation)
  - [Explosions](#explosions)
  - [Lightning](#lightning)
  - [Resonance](#resonance)
  - [Lunar transformation](#lunar-transformation)
  - [Solar transformation](#solar-transformation)
  - [Dripstone transformation](#dripstone-transformation)
- [Sequenced assemblies](#sequenced-assemblies)
- [KubeJS](#kubejs)
- [Config](#config)
- [Development](#development)

## What works out of the box

Three things work with no setup at all. You can turn any of them off in the [config](#config).

- **Rolling with a crushing wheel.** Put a single crushing wheel directly on top of a belt and turn it in the opposite direction to the belt's pulleys. Items get pressed as they pass underneath, one at a time, as fast as a mechanical press at the same speed. The belt below it gets a casing cover.
- **Pressing with a falling anvil.** Drop an anvil 3 or more blocks onto iron, gold, or copper ingots and you get sheets. Whole stacks get pressed at once.
- **Sandblasting with a fan.** Point an encased fan through sand and it does what sandpaper does, using the same recipes. Sandblasting takes twice as long as washing.

Everything else needs recipes from you.

## Pick a recipe type

All of these types start with `creative_crafting:`. The JEI pages show up once there are recipes for them.

| What the player does | Items | Blocks | Mobs |
| --- | --- | --- | --- |
| Drops an anvil (or sand, gravel, etc.) on it | `anvil_pressing` | | |
| Blows a fan through a fluid | `spraying` | | |
| Blows a fan through sand | `sandblasting` | | |
| Drops items into a fluid together | `aqueous_crystallization` | | |
| Sends it through a beacon beam | `beacon_transformation` | | `entity_beacon_transformation` |
| Sends it through a portal, cobweb, or other non-solid block | `pass_through_transformation` | | `entity_pass_through_transformation` |
| Throws it into the void | `void_transformation` | | |
| Blows it up | `item_explosion` | `block_explosion` | `entity_explosion` |
| Gets it struck by lightning | `item_lightning` | `block_lightning` | `entity_lightning` |
| Plays a note block, bell, or steam whistle at it | `item_resonance` | `block_resonance` | `entity_resonance` |
| Leaves it out under the moon | `lunar_transformation` | `block_lunar_transformation` | `entity_lunar_transformation` |
| Leaves it out in the sun | `solar_transformation` | | |
| Leaves it under dripping dripstone | `dripstone_transformation` | | |

Spraying, sandblasting, and item resonance can also be steps in Create's [sequenced assemblies](#sequenced-assemblies).

## Your first recipe

Let's make a falling anvil turn brass ingots into brass sheets. You can do this two ways, and they give you the same result.

**With a data pack**, put this in `data/<namespace>/recipe/brass_sheet.json`:

```json
{
  "type": "creative_crafting:anvil_pressing",
  "ingredients": [{ "tag": "c:ingots/brass" }],
  "results": [{ "id": "create:brass_sheet" }],
  "height": 5
}
```

**With KubeJS**, put this in a file in `kubejs/server_scripts/`:

```js
ServerEvents.recipes(event => {
  const cc = event.recipes.creative_crafting

  cc.anvil_pressing('create:brass_sheet', '#c:ingots/brass').height(5)
})
```

Drop an anvil 5 blocks onto some brass and you're done! KubeJS also needs KubeJS Create, see [KubeJS](#kubejs).

Want more to copy from? The [example data pack](example-datapack) has three recipes for every type. It isn't part of the mod, so nothing in it is active unless you add it yourself. To try it out, copy the `example-datapack` folder into the `datapacks` folder of a test world. Some of its recipes change blocks and mobs on their own, so keep it out of worlds you care about.

The rest of this guide shows both versions for each type. To save space, the KubeJS snippets leave out the `ServerEvents.recipes` wrapper and the `cc` line.

## Fields that show up everywhere

These work the same way in every type that has them. The sections below only cover what is different.

| Field | What it takes |
| --- | --- |
| `ingredients` | Items or tags, such as `{ "item": "minecraft:quartz" }` or `{ "tag": "c:gems/quartz" }`. Types that take several want one entry per item, so repeat an entry to need more of it. |
| `results` | Items, each with an optional `count` and a `chance` from 0 to 1. |
| `block`, `fluid`, `entity`, `source` | One id, a tag such as `"#minecraft:oak_logs"`, or a list of ids. |
| `result_block` | The block that replaces the old one. It keeps the properties that both have, such as the direction of a log. |
| `result_entity` | The mob that replaces the old one. |
| `processing_time` | A number of ticks. There are 20 per second, so 1200 is one minute. |
| `levitate` | Whether the result floats up. `true` by default. |

Block recipes need either a `result_block` or `results`, and mob recipes need either a `result_entity` or `results`. You can't use both in one recipe. With `results`, the block or mob turns into up to 9 items.

### What blocks and mobs keep

**Blocks** drop whatever is inside them, such as the contents of a chest or shulker box. If you use `results`, those drop in place of the usual ones.

**Mobs** keep their name, equipment, effects, share of health, tags, owner, and leash, and whether they are a baby, as far as the new mob can have them. The new mob stays in its vehicle, and won't despawn if the old one wouldn't. Saddles and the contents of chests drop.

A mob that turns into items leaves nothing else, apart from what it was given. That covers equipment that it always drops, saddles, leads, and the contents of chests.

Only mobs work here. Players, armor stands, and minecarts don't.

## Conditions

Every recipe type can be limited to certain places and weather. All of these are optional:

```json
"dimension": "minecraft:the_nether",
"biome": "#minecraft:is_forest",
"min_y": 0,
"max_y": 64,
"weather": ["rain", "thunder"]
```

```js
cc.item_lightning('minecraft:diamond', 'minecraft:coal_block')
  .dimension('minecraft:overworld').biome('#minecraft:is_mountain').minY(100).weather('thunder')
```

| Field | What it takes |
| --- | --- |
| `dimension` | A dimension, or a list of them. |
| `biome` | A biome, a tag, or a list of biomes. |
| `min_y`, `max_y` | The lowest and highest block it works at. |
| `weather` | `clear`, `rain`, `thunder`, or a list of them. |

- Conditions are checked where the item, block, or mob is. Explosions, lightning, and sound check where those come from.
- Recipes with conditions come before ones without. You can make an item turn into something special in one biome and something ordinary everywhere else.
- Thunderstorms count as rain too.
- Weather is for the whole world, so it can be `rain` in a desert.
- JEI marks these recipes with a map that lists the conditions, so your players can look them up.

## Anvil pressing

A falling block presses everything it lands on, whole stacks included. Items can be on the ground, on a depot, or on a belt.

```json
{
  "type": "creative_crafting:anvil_pressing",
  "ingredients": [{ "item": "minecraft:wheat" }],
  "results": [{ "id": "minecraft:bread" }],
  "falling_block": "#minecraft:sand"
}
```

```js
// Results, ingredient
cc.anvil_pressing('minecraft:bread', 'minecraft:wheat').fallingBlock('#minecraft:sand')
```

| Field | What it takes |
| --- | --- |
| `ingredients` | Exactly one. |
| `results` | Up to two. |
| `falling_block` | Optional. Any block that falls, such as sand, gravel, concrete powder, or a dragon egg. Takes a block, a tag, or a list. Any anvil works if you leave it out. |
| `height` | Optional. How many blocks it has to fall, as a whole number from 1. Uses `defaultHeight` from the [config](#config) if you leave it out, which is 3. |

- You can give one item several recipes at different heights. The highest one that the block fell far enough for is used. If there is a tie, a recipe that names the block wins.
- Like in vanilla, an anvil that lands on a block that isn't full (such as a depot or belt) drops as an item.
- These are separate from Create's `create:pressing` recipes, so adding one here doesn't add it to the mechanical press.
- To change the built-in recipes, replace the files at `creative_crafting:anvil_pressing/iron_ingot`, `gold_ingot`, and `copper_ingot`, or remove them with KubeJS.

## Spraying

An encased fan blows through any fluid and processes items, the way Create washes them with water. The air takes on the colors of the fluid, and each fluid with recipes gets its own page in JEI.

```json
{
  "type": "creative_crafting:spraying",
  "fluid": "create:honey",
  "ingredients": [{ "item": "minecraft:apple" }],
  "results": [{ "id": "create:honeyed_apple" }]
}
```

```js
// Results, ingredient, fluid
cc.spraying('create:honeyed_apple', 'minecraft:apple', 'create:honey')
```

| Field | What it takes |
| --- | --- |
| `fluid` | What the fan blows through, still or flowing. The fluid has to be one that can be placed in the world. |
| `ingredients` | Exactly one. |
| `results` | Up to 12. |

**Water and lava don't work here,** since fans already wash and smelt with them. Use `create:splashing` and smelting recipes for those. The same goes for any other fluid in one of Create's `fan_processing_catalysts` tags.

## Sandblasting

Every `create:sandpaper_polishing` recipe already works by sandblasting. Use this type for recipes that should only work with a fan.

```json
{
  "type": "creative_crafting:sandblasting",
  "ingredients": [{ "item": "minecraft:sandstone" }],
  "results": [{ "id": "minecraft:smooth_sandstone" }]
}
```

```js
// Results, ingredient
cc.sandblasting('minecraft:smooth_sandstone', 'minecraft:sandstone')
```

Takes exactly one ingredient and one result. If an item has both kinds of recipe, the sandblasting one is used.

- Any block in `#minecraft:sand` or `#c:sands` works. Add other blocks with the block tag `creative_crafting:fan_processing_catalysts/sandblasting`, or leave some out with the [config](#config).
- Air passes through these blocks. Sands that you leave out stop a fan like any other solid block.
- JEI lists these under Bulk Sandblasting.

## Aqueous crystallization

Items dropped into a fluid together combine into a seed crystal, which has to stay submerged for a while to grow into the result. Each fluid with recipes gets its own page in JEI.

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

```js
// Results, ingredients, fluid, processing time
cc.aqueous_crystallization('2x create:rose_quartz', ['#c:gems/quartz', '2x minecraft:redstone'], 'minecraft:water', '60s')
  .id('mypack:rose_quartz')
```

| Field | What it takes |
| --- | --- |
| `fluid` | What the items have to be in, still or flowing. The fluid has to be one that can be placed in the world. Water and lava both work here. |
| `ingredients` | 1 to 9. |
| `results` | 1 to 9. The seed crystal gets its color from the first one. |
| `processing_time` | How long the seed crystal has to be submerged. |

- Ingredients have to be within about a block of each other, and combine after a second.
- Whole stacks combine at once, and a stack of seed crystals grows as fast as a single one.
- If several recipes fit, the one with the most ingredients is used.
- Players can pick up a seed crystal and put it back any time. It only grows in the right fluid, but keeps its progress (shown as a bar) everywhere else. It doesn't despawn while it grows.
- **Lava still burns things.** For recipes in lava, stick to fireproof ingredients and results, such as netherite. Seed crystals are fireproof.
- **Give KubeJS recipes a fixed `.id()`.** Seed crystals remember the id of their recipe. Without a fixed one it can change along with your script, and crystals that are already in the world stop growing.

## Beacon transformation

Items turn into something else when they pass through the beam of an active beacon, whether they are thrown, dropped, or launched by a weighted ejector.

```json
{
  "type": "creative_crafting:beacon_transformation",
  "ingredients": [{ "item": "minecraft:quartz" }],
  "results": [{ "id": "minecraft:amethyst_shard" }]
}
```

```js
// Results, ingredient
cc.beacon_transformation('minecraft:amethyst_shard', 'minecraft:quartz')
```

| Field | What it takes |
| --- | --- |
| `ingredients` | Exactly one. |
| `results` | Exactly one. |
| `levitate` | Optional. With `true`, the default, the result slowly floats up about 12 blocks (or to the ceiling), stays there for a few seconds, and drops. With `false`, it flies on as if nothing happened. |

- Whole stacks are transformed at once.
- Results keep their horizontal velocity either way. Very little slows them down in the air, so fast items end up far behind the beacon.
- You can't chain two beacon recipes in one throw. The result has to be picked up first, or turned into something else by, for example, a fan.
- The [config](#config) can change how high results float and how long they stay up.

### Mobs in beacon beams

```json
{
  "type": "creative_crafting:entity_beacon_transformation",
  "entity": "minecraft:vex",
  "result_entity": "minecraft:allay"
}
```

```js
// Resulting mob, mob
cc.entity_beacon_transformation('minecraft:allay', 'minecraft:vex')
```

Mobs don't float up. They aren't transformed again until they have left the beam. JEI lists these under Mob Beacon Beam.

## Pass-through transformation

This is the same idea as the beacon, with any block that isn't solid. Nether portals, cobwebs, and the Aether's aerclouds all work.

```json
{
  "type": "creative_crafting:pass_through_transformation",
  "block": "#aether:aerclouds",
  "ingredients": [{ "item": "minecraft:quartz" }],
  "results": [{ "id": "minecraft:amethyst_shard" }],
  "levitate": false
}
```

```js
// Results, ingredient, block
cc.pass_through_transformation('minecraft:amethyst_shard', 'minecraft:quartz', '#aether:aerclouds').levitate(false)
```

`block` is what the items pass through. Items have to be able to get inside, so solid blocks never work. `ingredients`, `results`, and `levitate` are the same as for [beacons](#beacon-transformation), and one item can become different things in different blocks.

- Items are transformed as soon as they touch the block.
- With `levitate` set to `false`, the result keeps whatever the block did to the item's speed. Blue aerclouds still throw it up, and cobwebs still stop it.
- For nether portals, use `minecraft:nether_portal`. Transformed items come out the other side of the portal instead of going to the Nether. If one is too slow to leave, it just stays there. Items without a recipe go through as usual.
- Portal recipes work in any dimension unless you add [conditions](#conditions).

### Mobs in pass-through blocks

```json
{
  "type": "creative_crafting:entity_pass_through_transformation",
  "entity": "minecraft:pig",
  "result_entity": "minecraft:hoglin",
  "block": "minecraft:nether_portal"
}
```

```js
// Resulting mob, mob, block
cc.entity_pass_through_transformation('minecraft:hoglin', 'minecraft:pig', 'minecraft:nether_portal')
```

Mobs are transformed as soon as they touch the block, and not again until they have left it. In a portal, the new mob stays in this dimension.

## Void transformation

Items that fall into the void come back as something else. The results shoot back up to the height of the player who threw them, then slowly float there until someone grabs them.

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

```js
// Results, ingredient
cc.void_transformation(['minecraft:netherite_scrap', CreateItem.of('2x minecraft:obsidian', 0.5)], 'minecraft:iron_block')
  .dimension('minecraft:the_end')
```

| Field | What it takes |
| --- | --- |
| `ingredients` | Exactly one. |
| `results` | 1 to 9. |
| `dimension` | Optional. Whose void it has to fall into, as one dimension or a list. **Only the End if you leave it out.** |

- The other [conditions](#conditions) work too, except for `min_y` and `max_y`.
- Whole stacks are transformed at once, as soon as they are below the lowest height for blocks.
- Results go straight up through any blocks in the way. If there are blocks at the player's height, they keep going until they are clear.
- If no player threw the item, or that player is gone, in another dimension, or in the void themselves, results go to the height that the item came from.
- From there they float up about 4 more blocks (or to the ceiling), which the [config](#config) can change. They never drop, since they would fall right back in. They despawn after the usual 5 minutes.
- Results aren't transformed again until they have been picked up.

## Explosions

Explosions can transform items, blocks, and mobs. All three types can have a `source`, which is the entity that has to explode. Any explosion works if you leave it out.

| To require | Use |
| --- | --- |
| TNT | `minecraft:tnt` or `minecraft:tnt_minecart` |
| A creeper | `minecraft:creeper` |
| An end crystal | `minecraft:end_crystal` |
| A wither skull | `minecraft:wither_skull` |
| A fireball that a ghast shot | `minecraft:ghast` |
| Any fireball, whoever shot it | `minecraft:fireball` |

- Recipes with a source come before ones without.
- Beds and respawn anchors aren't entities, so they only work for recipes without a source.
- Wind charges don't count as explosions.

### Items in explosions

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

```js
// Results, ingredients
cc.item_explosion(['minecraft:diamond', CreateItem.of('2x minecraft:charcoal', 0.5)], ['2x minecraft:coal_block', 'minecraft:gunpowder'])
  .source(['minecraft:creeper', 'minecraft:ghast'])
```

Takes 1 to 9 ingredients and 1 to 9 results.

- Ingredients have to be lying in the world within about a block of each other.
- One explosion has to hit all of them. They need to be within twice the power of the explosion (8 blocks for TNT) and not behind a wall.
- Whole stacks are transformed at once. If several recipes fit, the one with the most ingredients goes first and the others get what is left.
- Anything that isn't used gets blown up as usual.
- Results are safe from other explosions for 5 seconds, so they survive several TNT going off together.

### Blocks in explosions

```json
{
  "type": "creative_crafting:block_explosion",
  "block": "minecraft:cobblestone",
  "results": [{ "id": "minecraft:flint", "count": 3 }],
  "source": "minecraft:tnt"
}
```

```js
// Block, and then either a result block or results
cc.block_explosion('minecraft:cobblestone').results('3x minecraft:flint').source('minecraft:tnt')
cc.block_explosion('#minecraft:oak_logs').resultBlock('minecraft:basalt')
```

Only blocks that the explosion would have destroyed are transformed. Blocks that are too blast resistant are left alone, and so is everything when a mob explodes with the `mobGriefing` game rule off. Unlike items, the new blocks can be hurt by other explosions right away.

### Mobs in explosions

```json
{
  "type": "creative_crafting:entity_explosion",
  "entity": "minecraft:slime",
  "result_entity": "minecraft:magma_cube",
  "source": "minecraft:tnt"
}
```

```js
// Resulting mob, mob
cc.entity_explosion('minecraft:magma_cube', 'minecraft:slime').source('minecraft:tnt')
```

Works on every mob that the explosion would hurt, and the explosion doesn't hurt them. Other explosions can't hurt or transform the result for 5 seconds either.

## Lightning

Any real lightning works, whether it comes from a storm, a trident with Channeling, or a command. Lightning that is only for looks doesn't count.

Results can't be hurt or transformed by lightning for a while, since each bolt strikes several times. Items are also safe from the fires that it starts. The [config](#config) can change for how long.

### Items and lightning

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

```js
// Results, ingredients
cc.item_lightning('create:electron_tube', ['2x minecraft:copper_ingot', 'minecraft:redstone'])
```

Takes 1 to 9 ingredients and 1 to 9 results.

- Ingredients have to be lying in the world within about a block of each other, and within 3 blocks of the strike.
- Whole stacks are transformed at once. If several recipes fit, the one with the most ingredients goes first.
- Anything that isn't used is destroyed as usual.

### Blocks and lightning

```json
{
  "type": "creative_crafting:block_lightning",
  "block": "#minecraft:sand",
  "result_block": "minecraft:glass"
}
```

```js
// Block, and then either a result block or results
cc.block_lightning('#minecraft:sand').resultBlock('minecraft:glass')
```

This transforms the block that is struck. A lightning rod passes the strike on to the block that it is attached to, unless you add a recipe for the rod itself.

### Mobs and lightning

```json
{
  "type": "creative_crafting:entity_lightning",
  "entity": ["minecraft:zombie", "minecraft:husk"],
  "result_entity": "minecraft:stray"
}
```

```js
// Resulting mob, mob
cc.entity_lightning('minecraft:stray', ['minecraft:zombie', 'minecraft:husk'])
// Or a mob alone, for items
cc.entity_lightning('minecraft:creeper').results('5x minecraft:gunpowder')
```

Works on every mob within 3 blocks of the strike, and the new mob isn't hurt. Your recipe replaces what lightning normally does to that mob, such as turning pigs into zombified piglins.

## Resonance

Note blocks, bells, and steam whistles transform items and mobs near them, and blocks that touch them.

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
  "type": "creative_crafting:block_resonance",
  "block": "minecraft:stone_bricks",
  "result_block": "minecraft:cracked_stone_bricks"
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

```js
cc.item_resonance('minecraft:echo_shard', 'minecraft:amethyst_shard').source('minecraft:note_block').note(12)
cc.block_resonance('minecraft:stone_bricks').resultBlock('minecraft:cracked_stone_bricks')
cc.entity_resonance('minecraft:mooshroom', 'minecraft:cow').source(['minecraft:bell', 'create:peculiar_bell'])
```

| Field | What it takes |
| --- | --- |
| `ingredients`, `results` | 1 to 9 of each, for items. |
| `source` | Optional. The block that has to make the sound. Any of the ones below if you leave it out. |
| `note` | Optional. The note it has to play, from 0 to 24 as on a note block. Any note, or none, if you leave it out. |

| Source | Notes |
| --- | --- |
| Note blocks | 0 to 24. With a mob head on top they always sound the same, so they don't have a note. |
| Bells, including Create's peculiar and haunted bells | None, so don't set a `note` for these. |
| Create's steam whistles | 24 without extensions, and one less for every half block that they are taller. The size doesn't matter. They sound when they turn on, and once per second while they are on. |

- The sound reaches items and mobs within 4 blocks, and blocks that touch the source. The [config](#config) can change both.
- Items can be on the ground, on a depot, or on a belt. For a stack on a depot or belt, any further ingredients have to lie on the ground next to it.
- Recipes with a note come first, then ones with a source.
- Each sound transforms something only once. If the result has a recipe too, the next sound does that one, so you can chain them.

## Lunar transformation

Items left out at night turn into something else under the right phase of the moon.

```json
{
  "type": "creative_crafting:lunar_transformation",
  "phase": "full_moon",
  "ingredients": [{ "item": "minecraft:quartz" }],
  "results": [{ "id": "minecraft:amethyst_shard" }],
  "processing_time": 2400
}
```

```js
// Results, ingredient, phase, and optionally a processing time
cc.lunar_transformation('minecraft:amethyst_shard', 'minecraft:quartz', 'full_moon', '120s')
```

| Field | What it takes |
| --- | --- |
| `phase` | One phase or a list. In order, they are `full_moon`, `waning_gibbous`, `third_quarter`, `waning_crescent`, `new_moon`, `waxing_crescent`, `first_quarter`, and `waxing_gibbous`. |
| `processing_time` | Optional. How long the item has to be out. Uses `defaultTime` from the [config](#config) if you leave it out, which is 1200. |
| `ingredients`, `results`, `levitate` | Same as for [beacons](#beacon-transformation). |

- The moon moves one phase per night, and new worlds start with a full moon. A single phase only comes around every 8 nights, so list a few if you don't want players to wait that long.
- A night has about 11000 ticks to work with.
- Items need a clear view of the sky, and it can't be raining.
- Progress is kept when the moon is gone, but lost when the item is picked up. Items don't despawn while the moon shines on them.
- Only works in dimensions with a day and night.

### Blocks under the moon

```json
{
  "type": "creative_crafting:block_lunar_transformation",
  "block": "minecraft:copper_block",
  "result_block": "minecraft:oxidized_copper",
  "phase": ["full_moon", "new_moon"]
}
```

```js
// Block, phase, and then either a result block or results
cc.block_lunar_transformation('minecraft:copper_block', ['full_moon', 'new_moon']).resultBlock('minecraft:oxidized_copper')
```

Here `processing_time` is an average, 6000 ticks by default. Each block changes at its own time, like copper that oxidizes, and doesn't keep track of how long it has been out. It has to be the highest block, with nothing above it, near a player.

### Mobs under the moon

```json
{
  "type": "creative_crafting:entity_lunar_transformation",
  "entity": "minecraft:villager",
  "result_entity": "minecraft:witch",
  "phase": "full_moon"
}
```

```js
// Resulting mob, mob, phase
cc.entity_lunar_transformation('minecraft:witch', 'minecraft:villager', 'full_moon')
```

`phase` and `processing_time` work as they do for items. Mobs keep their progress when they go inside.

## Solar transformation

Items left out in the sun turn into something else, at a certain time of day if you want.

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

```js
// Results, ingredient, and optionally a processing time
cc.solar_transformation('minecraft:dried_kelp', 'minecraft:kelp', '120s').minTime(4000).maxTime(8000)
```

| Field | What it takes |
| --- | --- |
| `processing_time` | Optional. How long the item has to be out. Uses `defaultTime` from the [config](#config) if you leave it out, which is 1200. |
| `min_time`, `max_time` | Optional. The time of day it works in, as in `/time set`. 0 is sunrise, 6000 is noon, and 12000 is sunset. The whole day works if you leave them out. |
| `ingredients`, `results`, `levitate` | Same as for [beacons](#beacon-transformation). |

- Items need a clear view of the sky, and it can't be raining.
- A bar on the item shows how far along it is.
- Unlike under the moon, items keep their progress when they are picked up. They only stack with items that have been out for as long.
- Items don't despawn while the sun shines on them.
- If `min_time` is later than `max_time`, the window goes on over midnight, though the sun still has to be up.
- Only works in dimensions with a day and night.

## Dripstone transformation

Items turn into something else below a stalactite that drips water or lava.

```json
{
  "type": "creative_crafting:dripstone_transformation",
  "ingredients": [{ "item": "minecraft:cobblestone" }],
  "results": [{ "id": "minecraft:mossy_cobblestone" }],
  "fluid": "minecraft:water"
}
```

```js
// Results, ingredient, fluid, and optionally a processing time
cc.dripstone_transformation('minecraft:mossy_cobblestone', 'minecraft:cobblestone', 'minecraft:water')
```

| Field | What it takes |
| --- | --- |
| `fluid` | `minecraft:water`, `minecraft:lava`, or a list of both. |
| `processing_time` | Optional. Uses `defaultTime` from the [config](#config) if you leave it out, which is 2400. |
| `ingredients`, `results` | Exactly one of each. |

- The setup is the same as for filling a cauldron. Put the fluid above the block that the stalactite hangs from, and the item at most 11 blocks below the tip.
- The result stays where it is.
- Progress is lost when the item is picked up. It doesn't despawn in the meantime.

## Sequenced assemblies

### New steps

`spraying`, `sandblasting`, and `item_resonance` can be steps in the `sequence` of Create's sequenced assemblies. They work on belts, on depots, and on the ground.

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

- The extra ingredients have to lie on the ground within about a block of the item, even if that is on a belt or depot.
- Each sound does one step to every item it reaches that has all it needs.
- Depots and belts have to be within the `range` of the sound, like items.
- Incomplete items don't stack, so put items on depots one at a time, as for other sequenced assemblies.

### One incomplete item for your whole pack

Sequenced assemblies need a transitional item, which usually means registering a new one per recipe. You can skip all of that and use `creative_crafting:incomplete_item` for every one of yours:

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

```js
ServerEvents.recipes(event => {
  const incomplete = 'creative_crafting:incomplete_item'
  event.recipes.create.sequenced_assembly('minecraft:furnace', 'minecraft:smooth_stone', [
    event.recipes.create.deploying(incomplete, [incomplete, 'minecraft:coal'])
  ]).transitionalItem(incomplete).loops(2)
})
```

The name and look come from the first of the `results`, so this one is called "Incomplete Furnace". Blocks get a hole with gears in one corner. Other items become a box in the same color, and so do blocks that have no room for the hole (stairs) or aren't drawn from a normal model (chests).

**Recipes with the same `ingredient` need different first steps.** Otherwise only one of them can ever be made. That goes for any transitional item, not just this one.

## KubeJS

You need [KubeJS](https://modrinth.com/mod/kubejs) and [KubeJS Create](https://modrinth.com/mod/kubejs-create) 2101.3.1+. Every recipe type above has a KubeJS example next to its JSON, and everything means the same in both, with the same limits and defaults.

A few things are easier to write in KubeJS:

- A single result or ingredient doesn't need a list.
- `'3x minecraft:redstone'` as an ingredient is the same as repeating it 3 times.
- `CreateItem.of(item, chance)` is a result with a chance from 0 to 1.
- Processing times can be a number of ticks, or a duration such as `'60s'`.

Optional fields are functions you chain on the end, in camel case. These are `height`, `fallingBlock`, `levitate`, `source`, `note`, `minTime`, `maxTime`, `processingTime` (for the moon, the sun, and dripstone), and the [conditions](#conditions).

### Changing and removing recipes

`event.remove`, `event.replaceInput`, and `event.replaceOutput` all work on these recipes:

```js
event.remove({ id: 'creative_crafting:anvil_pressing/iron_ingot' })
```

### Gating recipes behind stages

`CreativeCraftingEvents.transform` fires right before something is transformed. You can stop it with `event.cancel()`, or make more happen, such as giving the player a stage.

```js
CreativeCraftingEvents.transform('item_lightning', event => {
  const player = event.player ?? event.getNearestPlayer(16)
  if (!player || !player.stages.has('storms')) event.cancel()
})
```

Leave out the recipe type to hear about all of them.

| On the event | What it is |
| --- | --- |
| `type`, `recipe`, `recipeId` | The recipe that is about to happen. |
| `level`, `x`, `y`, `z`, `block` | Where it happens. |
| `items` | Copies of the items that go in. Empty for blocks and mobs. |
| `entity` | The mob, or the item in the world. `null` for blocks, and for items on depots and belts. |
| `player` | Who threw the item or owns the mob, or `null`. |
| `getNearestPlayer(range)` | The closest player within that many blocks, or `null`. |

- After you cancel, the item or mob is left alone for a second before the event fires for it again. Recipes that take time start over.
- Explosions and lightning do what they usually do if you cancel them, so the items can still be destroyed.
- The event doesn't fire for crushing wheels on belts.

Writing a mod instead? Listen to `TransformationEvent` on NeoForge's event bus.

## Config

Edit `config/creative_crafting-server.toml`, or use the mod's config screen while in a world. Servers send theirs to clients. JEI shows your changes after you rejoin the world.

Each recipe type has its own section with the same name, and crushing wheels on belts are under `rolling`.

### Turning things off

Every section has these:

| Option | Default | What it does |
| --- | --- | --- |
| `enabled` | `true` | `false` turns the recipe type off entirely, including its JEI pages. Everything then acts like the mod isn't there, so fans stop at sand and belts ignore crushing wheels. Seed crystals stop growing and keep their progress. |
| `itemListMode` | `BLACKLIST` | `BLACKLIST` allows every item with a recipe except the ones in `itemList`. `WHITELIST` allows only the ones in `itemList`. |
| `itemList` | Empty | Item ids such as `"minecraft:iron_ingot"`, or tags such as `"#c:ingots"`. |

The lists are for the items that go in, not the results. Items that aren't allowed are never used up as one of several ingredients either.

Sections that start with `block_` have `blockListMode` and `blockList` instead, and sections that start with `entity_` have `entityListMode` and `entityList`.

### Tuning

Times are in ticks, and distances are in blocks.

| Option | Sections | Default | What it does |
| --- | --- | --- | --- |
| `encaseBelt` | `rolling` | `true` | Whether the belt below the wheel gets a casing cover. |
| `defaultHeight` | `anvil_pressing` | 3 | How far a block has to fall for recipes without a `height`, including the built-in ones. |
| `combineTime` | `aqueous_crystallization` | 20 | How long items have to be around before they combine. |
| `reach` | `aqueous_crystallization`, `item_explosion`, `item_lightning`, `item_resonance` | 1 | How far apart ingredients can be. |
| `levitationHeight` | `beacon_transformation`, `pass_through_transformation`, `lunar_transformation`, `solar_transformation`, `void_transformation` | 12, or 4 for the void | How far results float up, from 0 to 64. Higher ones start off faster. |
| `hoverTime` | `beacon_transformation`, `pass_through_transformation`, `lunar_transformation`, `solar_transformation` | 60 | How long results stay at the top before they drop. |
| `blastProofTime` | `item_explosion`, `block_explosion`, `entity_explosion` | 100 | How long other explosions can't hurt the results. |
| `strikeProofTime` | `item_lightning`, `block_lightning`, `entity_lightning` | 600, or 100 for mobs | How long lightning can't hurt or transform the results. Items are safe from fire for as long too. |
| `range` | `item_resonance`, `entity_resonance`, `block_resonance` | 4, or 1 for blocks | How far the sound reaches from the middle of the block that makes it. Up to 8 for blocks, where 1 means only the ones that touch it. |
| `defaultTime` | The moon, sun, and dripstone sections | 1200, 2400 for dripstone, or 6000 for blocks under the moon | How long recipes without a `processing_time` take. |

`sandblasting` has a few more:

| Option | Default | What it does |
| --- | --- | --- |
| `timeMultiplier` | 2 | How many times as long as washing it takes. |
| `sandListMode` | `BLACKLIST` | `BLACKLIST` allows every block tagged as sand except the ones in `sandList`. `WHITELIST` allows only the ones in `sandList`, which still have to be tagged as sand. |
| `sandList` | Empty | Block ids such as `"minecraft:red_sand"`, or tags such as `"#c:sands/red"`. |

### Client config

Each player also has `config/creative_crafting-client.toml`, which is in the config screen too. `showTransformationBars` sets whether items in the world have a progress bar above them, and is on by default. The bar on items in inventories always shows.

## Development

- `.\run-client.ps1` builds the mod and starts the dev client.
- `.\gradlew.bat build` builds the jar into `build/libs`.
- `.\gradlew.bat runGameTestServer` runs the GameTests in `src/gametest`.
- `.\gradlew.bat runScreenshots` builds a demo in a new world, saves screenshots of it to `run-screenshots/screenshots`, and quits. Set the environment variable `CREATIVE_CRAFTING_SHOTS` to a regular expression such as `7_jei_4.` to pick some of them.
- `example-datapack` is only a reference and must not be bundled into the jar, so keep it out of `src/main/resources`. Leave it out of the GameTest world too, since its recipes clash with the ones in the tests.

## License

GPL-3.0-or-later. See [LICENSE](LICENSE).
