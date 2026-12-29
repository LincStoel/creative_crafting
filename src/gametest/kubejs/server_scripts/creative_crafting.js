// Every recipe type of the mod, for KubeJsTests. Copied to run-gametest by the runGameTestServer task.
ServerEvents.recipes(event => {
  const cc = event.recipes.creative_crafting

  cc.anvil_pressing('minecraft:clay_ball', 'minecraft:clay').id('kubejs_test:anvil_pressing')
  cc.anvil_pressing(['2x minecraft:brick', CreateItem.of('minecraft:flint', 0.5)], '#minecraft:terracotta')
    .height(5)
    .id('kubejs_test:anvil_pressing_height')
  cc.anvil_pressing('minecraft:cookie', 'minecraft:cocoa_beans').fallingBlock(['minecraft:sand', 'minecraft:gravel'])
    .id('kubejs_test:anvil_pressing_block')

  cc.spraying('minecraft:dried_kelp', 'minecraft:kelp', 'create:honey').id('kubejs_test:spraying')
  cc.spraying([CreateItem.of('3x minecraft:green_dye', 0.25)], 'minecraft:cactus', '#c:chocolate')
    .id('kubejs_test:spraying_tag')

  cc.sandblasting('minecraft:flint', 'minecraft:cobbled_deepslate').id('kubejs_test:sandblasting')

  cc.aqueous_crystallization('2x minecraft:prismarine_crystals', ['minecraft:prismarine_shard', '3x minecraft:glowstone_dust'],
    'minecraft:water', 1200).id('kubejs_test:aqueous_crystallization')
  cc.aqueous_crystallization('minecraft:prismarine', 'minecraft:prismarine_shard', ['minecraft:water', 'create:honey'], '10s')
    .id('kubejs_test:aqueous_crystallization_list')

  cc.beacon_transformation('minecraft:glow_ink_sac', 'minecraft:ink_sac').id('kubejs_test:beacon_transformation')
  cc.beacon_transformation('minecraft:glow_berries', 'minecraft:beetroot').levitate(false)
    .id('kubejs_test:beacon_transformation_falls')

  cc.pass_through_transformation('minecraft:crying_obsidian', 'minecraft:obsidian', 'minecraft:nether_portal')
    .id('kubejs_test:pass_through_transformation')
  cc.pass_through_transformation('minecraft:poisonous_potato', 'minecraft:potato', '#minecraft:small_flowers')
    .levitate(false)
    .id('kubejs_test:pass_through_transformation_falls')

  cc.void_transformation(['minecraft:end_stone', '4x minecraft:ender_pearl'], 'minecraft:moss_block')
    .id('kubejs_test:void_transformation')
  cc.void_transformation('minecraft:sculk', 'minecraft:mud').dimension('minecraft:overworld')
    .id('kubejs_test:void_transformation_dimension')

  cc.item_explosion('minecraft:bone_block', '9x minecraft:bone').id('kubejs_test:item_explosion')
  cc.item_explosion('minecraft:popped_chorus_fruit', ['minecraft:chorus_flower', '#minecraft:candles'])
    .source(['minecraft:creeper', 'minecraft:ghast'])
    .id('kubejs_test:item_explosion_source')

  cc.block_explosion('minecraft:pumpkin').resultBlock('minecraft:carved_pumpkin').id('kubejs_test:block_explosion')
  cc.block_explosion('#minecraft:wool').results(['4x minecraft:string', CreateItem.of('minecraft:feather', 0.5)])
    .source('#minecraft:skeletons')
    .id('kubejs_test:block_explosion_items')

  cc.item_lightning(['minecraft:glowstone_dust', '2x minecraft:redstone'], ['minecraft:lapis_lazuli', '2x minecraft:coal'])
    .id('kubejs_test:item_lightning')
  cc.block_lightning('minecraft:clay').resultBlock('minecraft:terracotta').id('kubejs_test:block_lightning')
  cc.block_lightning('#minecraft:planks').results('2x minecraft:charcoal').id('kubejs_test:block_lightning_items')
  cc.entity_lightning('minecraft:witch', ['minecraft:villager', 'minecraft:wandering_trader'])
    .id('kubejs_test:entity_lightning')

  cc.item_resonance('minecraft:echo_shard', '4x minecraft:amethyst_shard').id('kubejs_test:item_resonance')
  cc.item_resonance('minecraft:sculk', 'minecraft:moss_block').source('#minecraft:planks').note(0)
    .id('kubejs_test:item_resonance_note')
  cc.entity_resonance('minecraft:allay', 'minecraft:vex').source(['minecraft:bell', 'minecraft:note_block']).note(24)
    .id('kubejs_test:entity_resonance')

  cc.lunar_transformation('minecraft:glow_ink_sac', 'minecraft:ink_sac', 'full_moon')
    .id('kubejs_test:lunar_transformation')
  cc.lunar_transformation('minecraft:sculk', 'minecraft:mud', ['new_moon', 'waning_crescent'], '60s').levitate(false)
    .id('kubejs_test:lunar_transformation_phases')

  cc.solar_transformation('minecraft:glow_ink_sac', 'minecraft:ink_sac').id('kubejs_test:solar_transformation')
  cc.solar_transformation('minecraft:sculk', 'minecraft:mud', '60s').minTime(23000).maxTime(1000).levitate(false)
    .id('kubejs_test:solar_transformation_times')
  cc.dripstone_transformation('minecraft:glow_ink_sac', 'minecraft:ink_sac', 'minecraft:lava', 100)
    .id('kubejs_test:dripstone_transformation')

  cc.block_resonance('minecraft:clay').resultBlock('minecraft:terracotta').note(3).id('kubejs_test:block_resonance')
  cc.block_lunar_transformation('minecraft:clay', 'new_moon').results('minecraft:flint').processingTime(300)
    .id('kubejs_test:block_lunar_transformation')
  cc.entity_explosion('minecraft:goat', 'minecraft:frog').source('minecraft:creeper')
    .id('kubejs_test:entity_explosion')
  cc.entity_beacon_transformation('minecraft:frog').results(['2x minecraft:slime_ball'])
    .id('kubejs_test:entity_beacon_transformation')
  cc.entity_pass_through_transformation('minecraft:goat', 'minecraft:frog', 'minecraft:end_portal')
    .id('kubejs_test:entity_pass_through_transformation')
  cc.entity_lunar_transformation('minecraft:frog', ['new_moon', 'full_moon']).results('minecraft:lily_pad')
    .processingTime(100)
    .id('kubejs_test:entity_lunar_transformation')

  cc.anvil_pressing('minecraft:clay_ball', 'minecraft:mud_bricks').dimension('minecraft:the_nether')
    .biome(['minecraft:desert', 'minecraft:plains']).minY(-5).maxY(60).weather('thunder')
    .id('kubejs_test:conditions')
  cc.entity_lightning('minecraft:witch', 'minecraft:frog').weather(['rain', 'clear']).minY(100)
    .id('kubejs_test:conditions_entity')

  // For the events at the end.
  cc.item_resonance('minecraft:sponge', 'minecraft:sea_pickle').id('kubejs_test:cancelled')

  event.recipes.create.sequenced_assembly('minecraft:target', 'minecraft:white_wool', [
    cc.sandblasting('creative_crafting:incomplete_item', 'creative_crafting:incomplete_item'),
    cc.spraying('creative_crafting:incomplete_item', 'creative_crafting:incomplete_item', 'create:honey'),
    cc.item_resonance('creative_crafting:incomplete_item', ['creative_crafting:incomplete_item', 'minecraft:redstone'])
      .source('minecraft:note_block').note(3)
  ]).transitionalItem('creative_crafting:incomplete_item').loops(1).id('kubejs_test:sequenced_own_steps')

  // Without ids of their own.
  cc.sandblasting('minecraft:gravel', 'minecraft:mossy_cobblestone')
  cc.block_explosion(['minecraft:melon', 'minecraft:hay_block']).resultBlock('minecraft:target')

  event.recipes.create.sequenced_assembly('minecraft:jukebox', 'minecraft:note_block', [
    event.recipes.create.pressing('creative_crafting:incomplete_item', 'creative_crafting:incomplete_item'),
    event.recipes.create.deploying('creative_crafting:incomplete_item',
      ['creative_crafting:incomplete_item', 'minecraft:diamond'])
  ]).transitionalItem('creative_crafting:incomplete_item').loops(1).id('kubejs_test:sequenced_assembly')

  // Changes to recipes from data packs.
  event.remove({ id: 'creative_crafting:kubejs/removed' })
  event.replaceInput({ id: 'creative_crafting:kubejs/replaced' }, 'minecraft:bamboo', 'minecraft:sugar_cane')
  event.replaceOutput({ id: 'creative_crafting:kubejs/replaced' }, 'minecraft:paper', '2x minecraft:map')
})

CreativeCraftingEvents.transform('item_resonance', event => {
  if (event.items[0].id != 'minecraft:sea_pickle') return
  if (event.items[0].count > 1) event.cancel()
  event.block.down.set('minecraft:gold_block')
})

CreativeCraftingEvents.transform(event => {
  if (event.type == 'creative_crafting:entity_resonance' && event.entity.name.string == 'Protected') event.cancel()
})
