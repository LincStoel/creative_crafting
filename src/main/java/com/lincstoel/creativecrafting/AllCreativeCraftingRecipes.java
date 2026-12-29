package com.lincstoel.creativecrafting;

import com.lincstoel.creativecrafting.crystallization.CrystallizationRecipe;
import com.lincstoel.creativecrafting.explosion.BlockExplosionRecipe;
import com.lincstoel.creativecrafting.explosion.EntityExplosionRecipe;
import com.lincstoel.creativecrafting.explosion.ItemExplosionRecipe;
import com.lincstoel.creativecrafting.lightning.BlockLightningRecipe;
import com.lincstoel.creativecrafting.lightning.EntityLightningRecipe;
import com.lincstoel.creativecrafting.lightning.ItemLightningRecipe;
import com.lincstoel.creativecrafting.pressing.AnvilPressingRecipe;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.lincstoel.creativecrafting.resonance.BlockResonanceRecipe;
import com.lincstoel.creativecrafting.resonance.EntityResonanceRecipe;
import com.lincstoel.creativecrafting.resonance.ItemResonanceRecipe;
import com.lincstoel.creativecrafting.sandblasting.SandblastingRecipe;
import com.lincstoel.creativecrafting.spraying.SprayingRecipe;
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
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** The mod's own recipe types, which data packs can add recipes to. */
public final class AllCreativeCraftingRecipes {
    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, CreativeCrafting.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreativeCrafting.MOD_ID);

    public static final IRecipeTypeInfo ANVIL_PRESSING = register("anvil_pressing", AnvilPressingRecipe.Serializer::new);
    public static final IRecipeTypeInfo SPRAYING = register("spraying", SprayingRecipe.Serializer::new);
    public static final IRecipeTypeInfo SANDBLASTING =
            register("sandblasting", () -> ConditionalParams.serializer(SandblastingRecipe::new));
    public static final IRecipeTypeInfo AQUEOUS_CRYSTALLIZATION =
            register("aqueous_crystallization", CrystallizationRecipe.Serializer::new);
    public static final IRecipeTypeInfo BEACON_TRANSFORMATION =
            register("beacon_transformation", BeaconTransformationRecipe.Serializer::new);
    public static final IRecipeTypeInfo PASS_THROUGH_TRANSFORMATION =
            register("pass_through_transformation", PassThroughRecipe.Serializer::new);
    public static final IRecipeTypeInfo VOID_TRANSFORMATION =
            register("void_transformation", () -> ConditionalParams.serializer(VoidTransformationRecipe::new));
    public static final IRecipeTypeInfo LUNAR_TRANSFORMATION =
            register("lunar_transformation", LunarTransformationRecipe.Serializer::new);
    public static final IRecipeTypeInfo ITEM_EXPLOSION = register("item_explosion", ItemExplosionRecipe.Serializer::new);
    public static final IRecipeTypeInfo BLOCK_EXPLOSION =
            register("block_explosion", BlockExplosionRecipe.Serializer::new);
    public static final IRecipeTypeInfo ITEM_LIGHTNING =
            register("item_lightning", () -> ConditionalParams.serializer(ItemLightningRecipe::new));
    public static final IRecipeTypeInfo BLOCK_LIGHTNING =
            register("block_lightning", BlockLightningRecipe.Serializer::new);
    public static final IRecipeTypeInfo ENTITY_LIGHTNING =
            register("entity_lightning", EntityLightningRecipe.Serializer::new);
    public static final IRecipeTypeInfo ITEM_RESONANCE = register("item_resonance", ItemResonanceRecipe.Serializer::new);
    public static final IRecipeTypeInfo ENTITY_RESONANCE =
            register("entity_resonance", EntityResonanceRecipe.Serializer::new);

    public static final IRecipeTypeInfo SOLAR_TRANSFORMATION =
            register("solar_transformation", () -> SolarTransformationRecipe.SERIALIZER);
    public static final IRecipeTypeInfo DRIPSTONE_TRANSFORMATION =
            register("dripstone_transformation", () -> DripstoneTransformationRecipe.SERIALIZER);
    public static final IRecipeTypeInfo BLOCK_LUNAR_TRANSFORMATION =
            register("block_lunar_transformation", () -> BlockLunarRecipe.SERIALIZER);
    public static final IRecipeTypeInfo ENTITY_BEACON_TRANSFORMATION =
            register("entity_beacon_transformation", () -> EntityBeaconRecipe.SERIALIZER);
    public static final IRecipeTypeInfo ENTITY_PASS_THROUGH_TRANSFORMATION =
            register("entity_pass_through_transformation", () -> EntityPassThroughRecipe.SERIALIZER);
    public static final IRecipeTypeInfo ENTITY_LUNAR_TRANSFORMATION =
            register("entity_lunar_transformation", () -> EntityLunarRecipe.SERIALIZER);
    public static final IRecipeTypeInfo ENTITY_EXPLOSION =
            register("entity_explosion", () -> EntityExplosionRecipe.SERIALIZER);
    public static final IRecipeTypeInfo BLOCK_RESONANCE =
            register("block_resonance", () -> BlockResonanceRecipe.SERIALIZER);

    private AllCreativeCraftingRecipes() {}

    static void register(IEventBus modBus) {
        TYPES.register(modBus);
        SERIALIZERS.register(modBus);
    }

    private static IRecipeTypeInfo register(String name, Supplier<RecipeSerializer<?>> serializer) {
        return new TypeInfo(TYPES.register(name, id -> RecipeType.simple(id)), SERIALIZERS.register(name, serializer));
    }

    private record TypeInfo(DeferredHolder<RecipeType<?>, RecipeType<?>> type,
            DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> serializer) implements IRecipeTypeInfo {
        @Override
        public ResourceLocation getId() {
            return type.getId();
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends RecipeSerializer<?>> T getSerializer() {
            return (T) serializer.get();
        }

        @Override
        @SuppressWarnings("unchecked")
        public <I extends RecipeInput, R extends Recipe<I>> RecipeType<R> getType() {
            return (RecipeType<R>) type.get();
        }
    }
}
