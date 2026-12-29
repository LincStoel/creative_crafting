package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.crystallization.SeedGrowth;
import com.lincstoel.creativecrafting.explosion.BlockExplosionRecipe;
import com.lincstoel.creativecrafting.explosion.EntityExplosionRecipe;
import com.lincstoel.creativecrafting.explosion.ItemExplosionRecipe;
import com.lincstoel.creativecrafting.lightning.BlockLightningRecipe;
import com.lincstoel.creativecrafting.lightning.EntityLightningRecipe;
import com.lincstoel.creativecrafting.lightning.ItemLightningRecipe;
import com.lincstoel.creativecrafting.pressing.AnvilPressingRecipe;
import com.lincstoel.creativecrafting.resonance.BlockResonanceRecipe;
import com.lincstoel.creativecrafting.resonance.EntityResonanceRecipe;
import com.lincstoel.creativecrafting.resonance.ItemResonanceRecipe;
import com.lincstoel.creativecrafting.transformation.BeaconTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.BlockLunarRecipe;
import com.lincstoel.creativecrafting.transformation.DripstoneTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.EntityBeaconRecipe;
import com.lincstoel.creativecrafting.transformation.EntityLunarRecipe;
import com.lincstoel.creativecrafting.transformation.EntityPassThroughRecipe;
import com.lincstoel.creativecrafting.transformation.LunarTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.PassThroughRecipe;
import com.lincstoel.creativecrafting.transformation.SolarTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.VoidTransformationRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Stream;

/** Only loaded by JEI, which is optional. */
@JeiPlugin
public final class CreativeCraftingJei implements IModPlugin {
    private CreateRecipeCategory<AnvilPressingRecipe> anvilPressing;
    private List<CreateRecipeCategory<?>> transformation = List.of();
    private List<CreateRecipeCategory<?>> scenes = List.of();
    private List<SandblastingCategory> sandblasting = List.of();
    private List<SprayingCategory> spraying = List.of();
    private List<CrystallizationCategory> crystallization = List.of();

    @Override
    public ResourceLocation getPluginUid() {
        return CreativeCrafting.rl("jei");
    }

    /** Seed crystals of different recipes are different things to look up, however far they have grown. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(AllCreativeCraftingItems.SEED_CRYSTAL.get(), new ISubtypeInterpreter<>() {
            @Override
            @Nullable
            public Object getSubtypeData(ItemStack seed, UidContext context) {
                SeedGrowth growth = seed.get(AllCreativeCraftingItems.SEED_GROWTH);
                return growth == null ? null : growth.recipe();
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack seed, UidContext context) {
                Object recipe = getSubtypeData(seed, context);
                return recipe == null ? "" : recipe.toString();
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        anvilPressing = new CreateRecipeCategory.Builder<AnvilPressingRecipe>(AnvilPressingRecipe.class)
                .addTypedRecipesIf(AllCreativeCraftingRecipes.ANVIL_PRESSING::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.ANVIL_PRESSING, recipe.value()))
                .catalyst(() -> Blocks.ANVIL)
                .catalyst(() -> Blocks.CHIPPED_ANVIL)
                .catalyst(() -> Blocks.DAMAGED_ANVIL)
                .doubleItemIcon(Blocks.ANVIL, AllItems.IRON_SHEET.get())
                .emptyBackground(AnvilPressingCategory.WIDTH, AnvilPressingCategory.HEIGHT)
                .build(AnvilPressingCategory.ID, AnvilPressingCategory::new);
        registration.addRecipeCategories(anvilPressing);
        sandblasting = SandblastingCategory.forLoadedRecipes();
        sandblasting.forEach(registration::addRecipeCategories);
        spraying = SprayingCategory.forLoadedRecipes();
        spraying.forEach(registration::addRecipeCategories);
        crystallization = CrystallizationCategory.forLoadedRecipes();
        crystallization.forEach(registration::addRecipeCategories);
        transformation = List.of(
                new CreateRecipeCategory.Builder<BeaconTransformationRecipe>(BeaconTransformationRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.BEACON_TRANSFORMATION::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.BEACON_TRANSFORMATION, recipe.value()))
                        .catalyst(() -> Blocks.BEACON)
                        .itemIcon(Blocks.BEACON)
                        .emptyBackground(TransformationCategory.WIDTH, TransformationCategory.HEIGHT)
                        .build(TransformationCategory.BEACON, TransformationCategory.Beacon::new),
                new CreateRecipeCategory.Builder<PassThroughRecipe>(PassThroughRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.PASS_THROUGH_TRANSFORMATION::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.PASS_THROUGH_TRANSFORMATION, recipe.value()))
                        .doubleItemIcon(Blocks.OBSIDIAN, Items.FLINT_AND_STEEL)
                        .emptyBackground(TransformationCategory.WIDTH, TransformationCategory.HEIGHT)
                        .build(TransformationCategory.PASS_THROUGH, TransformationCategory.PassThrough::new),
                new CreateRecipeCategory.Builder<VoidTransformationRecipe>(VoidTransformationRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.VOID_TRANSFORMATION::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.VOID_TRANSFORMATION, recipe.value()))
                        .doubleItemIcon(Blocks.END_STONE, Items.ENDER_PEARL)
                        .emptyBackground(TransformationCategory.WIDTH, TransformationCategory.HEIGHT)
                        .build(TransformationCategory.VOID, TransformationCategory.Void::new),
                new CreateRecipeCategory.Builder<LunarTransformationRecipe>(LunarTransformationRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.LUNAR_TRANSFORMATION::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.LUNAR_TRANSFORMATION, recipe.value()))
                        .doubleItemIcon(Items.CLOCK, Blocks.SEA_LANTERN)
                        .emptyBackground(TransformationCategory.WIDTH, TransformationCategory.HEIGHT)
                        .build(TransformationCategory.LUNAR, TransformationCategory.Lunar::new),
                new CreateRecipeCategory.Builder<SolarTransformationRecipe>(SolarTransformationRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.SOLAR_TRANSFORMATION::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.SOLAR_TRANSFORMATION, recipe.value()))
                        .doubleItemIcon(Items.CLOCK, Blocks.SUNFLOWER)
                        .emptyBackground(TransformationCategory.WIDTH, TransformationCategory.HEIGHT)
                        .build(TransformationCategory.SOLAR, TransformationCategory.Solar::new),
                new CreateRecipeCategory.Builder<DripstoneTransformationRecipe>(DripstoneTransformationRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.DRIPSTONE_TRANSFORMATION::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.DRIPSTONE_TRANSFORMATION, recipe.value()))
                        .catalyst(() -> Blocks.POINTED_DRIPSTONE)
                        .doubleItemIcon(Blocks.POINTED_DRIPSTONE, Items.WATER_BUCKET)
                        .emptyBackground(TransformationCategory.WIDTH, TransformationCategory.HEIGHT)
                        .build(TransformationCategory.DRIPSTONE, TransformationCategory.Dripstone::new));
        transformation.forEach(registration::addRecipeCategories);
        scenes = List.of(
                new CreateRecipeCategory.Builder<ItemExplosionRecipe>(ItemExplosionRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ITEM_EXPLOSION::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.ITEM_EXPLOSION, recipe.value()))
                        .catalyst(() -> Blocks.TNT)
                        .doubleItemIcon(Blocks.TNT, Items.GUNPOWDER)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(ExplosionCategory.ITEMS, ExplosionCategory.Items::new),
                new CreateRecipeCategory.Builder<BlockExplosionRecipe>(BlockExplosionRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.BLOCK_EXPLOSION::getType,
                                recipe -> recipe.value() instanceof BlockExplosionRecipe explosion && explosion.blocks()
                                        .stream().anyMatch(CreativeCraftingConfig.BLOCK_EXPLOSION::allows))
                        .catalyst(() -> Blocks.TNT)
                        .doubleItemIcon(Blocks.TNT, Blocks.COBBLESTONE)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(ExplosionCategory.BLOCKS, ExplosionCategory.Blocks::new),
                new CreateRecipeCategory.Builder<ItemLightningRecipe>(ItemLightningRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ITEM_LIGHTNING::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.ITEM_LIGHTNING, recipe.value()))
                        .catalyst(() -> Blocks.LIGHTNING_ROD)
                        .doubleItemIcon(Blocks.LIGHTNING_ROD, Items.IRON_INGOT)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(LightningCategory.ITEMS, LightningCategory.Items::new),
                new CreateRecipeCategory.Builder<BlockLightningRecipe>(BlockLightningRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.BLOCK_LIGHTNING::getType,
                                recipe -> recipe.value() instanceof BlockLightningRecipe lightning && lightning.blocks()
                                        .stream().anyMatch(CreativeCraftingConfig.BLOCK_LIGHTNING::allows))
                        .catalyst(() -> Blocks.LIGHTNING_ROD)
                        .doubleItemIcon(Blocks.LIGHTNING_ROD, Blocks.COBBLESTONE)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(LightningCategory.BLOCKS, LightningCategory.Blocks::new),
                new CreateRecipeCategory.Builder<EntityLightningRecipe>(EntityLightningRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ENTITY_LIGHTNING::getType,
                                recipe -> recipe.value() instanceof EntityLightningRecipe change
                                        && MobSlots.allow(CreativeCraftingConfig.ENTITY_LIGHTNING, change))
                        .catalyst(() -> Blocks.LIGHTNING_ROD)
                        .doubleItemIcon(Blocks.LIGHTNING_ROD, Items.PIG_SPAWN_EGG)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(LightningCategory.ENTITIES, LightningCategory.Entities::new),
                new CreateRecipeCategory.Builder<ItemResonanceRecipe>(ItemResonanceRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ITEM_RESONANCE::getType,
                                recipe -> AllowedInputs.allow(CreativeCraftingConfig.ITEM_RESONANCE, recipe.value()))
                        .catalyst(() -> Blocks.NOTE_BLOCK)
                        .catalyst(() -> Blocks.BELL)
                        .catalyst(AllBlocks.STEAM_WHISTLE::get)
                        .doubleItemIcon(Blocks.NOTE_BLOCK, Items.AMETHYST_SHARD)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(ResonanceCategory.ITEMS, ResonanceCategory.Items::new),
                new CreateRecipeCategory.Builder<EntityResonanceRecipe>(EntityResonanceRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ENTITY_RESONANCE::getType,
                                recipe -> recipe.value() instanceof EntityResonanceRecipe change
                                        && MobSlots.allow(CreativeCraftingConfig.ENTITY_RESONANCE, change))
                        .catalyst(() -> Blocks.NOTE_BLOCK)
                        .catalyst(() -> Blocks.BELL)
                        .catalyst(AllBlocks.STEAM_WHISTLE::get)
                        .doubleItemIcon(Blocks.NOTE_BLOCK, Items.PIG_SPAWN_EGG)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(ResonanceCategory.ENTITIES, ResonanceCategory.Entities::new),
                new CreateRecipeCategory.Builder<EntityExplosionRecipe>(EntityExplosionRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ENTITY_EXPLOSION::getType,
                                recipe -> recipe.value() instanceof EntityExplosionRecipe change
                                        && MobSlots.allow(CreativeCraftingConfig.ENTITY_EXPLOSION, change))
                        .catalyst(() -> Blocks.TNT)
                        .doubleItemIcon(Blocks.TNT, Items.PIG_SPAWN_EGG)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(ExplosionCategory.ENTITIES, ExplosionCategory.Entities::new),
                new CreateRecipeCategory.Builder<BlockResonanceRecipe>(BlockResonanceRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.BLOCK_RESONANCE::getType,
                                recipe -> recipe.value() instanceof BlockResonanceRecipe change && change.blocks().stream()
                                        .anyMatch(CreativeCraftingConfig.BLOCK_RESONANCE::allows))
                        .catalyst(() -> Blocks.NOTE_BLOCK)
                        .catalyst(() -> Blocks.BELL)
                        .catalyst(AllBlocks.STEAM_WHISTLE::get)
                        .doubleItemIcon(Blocks.NOTE_BLOCK, Blocks.COBBLESTONE)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(ResonanceCategory.BLOCKS, ResonanceCategory.Blocks::new),
                new CreateRecipeCategory.Builder<BlockLunarRecipe>(BlockLunarRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.BLOCK_LUNAR_TRANSFORMATION::getType,
                                recipe -> recipe.value() instanceof BlockLunarRecipe change && change.blocks().stream()
                                        .anyMatch(CreativeCraftingConfig.BLOCK_LUNAR_TRANSFORMATION::allows))
                        .doubleItemIcon(Items.CLOCK, Blocks.COBBLESTONE)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(BlockLunarCategory.ID, BlockLunarCategory::new),
                new CreateRecipeCategory.Builder<EntityLunarRecipe>(EntityLunarRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ENTITY_LUNAR_TRANSFORMATION::getType,
                                recipe -> recipe.value() instanceof EntityLunarRecipe change
                                        && MobSlots.allow(CreativeCraftingConfig.ENTITY_LUNAR_TRANSFORMATION, change))
                        .doubleItemIcon(Items.CLOCK, Items.PIG_SPAWN_EGG)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(MobTransformationCategory.LUNAR, MobTransformationCategory.Lunar::new),
                new CreateRecipeCategory.Builder<EntityBeaconRecipe>(EntityBeaconRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ENTITY_BEACON_TRANSFORMATION::getType,
                                recipe -> recipe.value() instanceof EntityBeaconRecipe change
                                        && MobSlots.allow(CreativeCraftingConfig.ENTITY_BEACON_TRANSFORMATION, change))
                        .catalyst(() -> Blocks.BEACON)
                        .doubleItemIcon(Blocks.BEACON, Items.PIG_SPAWN_EGG)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(MobTransformationCategory.BEACON, MobTransformationCategory.Beacon::new),
                new CreateRecipeCategory.Builder<EntityPassThroughRecipe>(EntityPassThroughRecipe.class)
                        .addTypedRecipesIf(AllCreativeCraftingRecipes.ENTITY_PASS_THROUGH_TRANSFORMATION::getType,
                                recipe -> recipe.value() instanceof EntityPassThroughRecipe change
                                        && MobSlots.allow(CreativeCraftingConfig.ENTITY_PASS_THROUGH_TRANSFORMATION, change))
                        .doubleItemIcon(Blocks.OBSIDIAN, Items.PIG_SPAWN_EGG)
                        .emptyBackground(SceneCategory.WIDTH, SceneCategory.HEIGHT)
                        .build(MobTransformationCategory.PASS_THROUGH, MobTransformationCategory.PassThrough::new));
        scenes.forEach(registration::addRecipeCategories);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        anvilPressing.registerRecipes(registration);
        sandblasting.forEach(category -> category.registerRecipes(registration));
        spraying.forEach(category -> category.registerRecipes(registration));
        crystallization.forEach(category -> category.registerRecipes(registration));
        transformation.forEach(category -> category.registerRecipes(registration));
        scenes.forEach(category -> category.registerRecipes(registration));
    }

    /** On every page of the mod. */
    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        Stream.of(List.of(anvilPressing), sandblasting, spraying, crystallization, transformation, scenes)
                .flatMap(List::stream)
                .forEach(category -> decorate(registration, category));
    }

    private static <T> void decorate(IAdvancedRegistration registration, IRecipeCategory<T> category) {
        registration.addRecipeCategoryDecorator(category.getRecipeType(), new ConditionsDecorator<>());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        anvilPressing.registerCatalysts(registration);
        sandblasting.forEach(category -> category.registerCatalysts(registration));
        spraying.forEach(category -> category.registerCatalysts(registration));
        crystallization.forEach(category -> category.registerCatalysts(registration));
        transformation.forEach(category -> category.registerCatalysts(registration));
        scenes.forEach(category -> category.registerCatalysts(registration));
    }
}
