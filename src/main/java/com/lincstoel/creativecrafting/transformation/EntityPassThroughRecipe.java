package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.CodecSerializer;
import com.lincstoel.creativecrafting.recipe.EntityChange;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import com.lincstoel.creativecrafting.recipe.RecipeSets;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** For mobs that touch a {@code block} that isn't solid, such as a portal: an id, tag or list. */
public record EntityPassThroughRecipe(EntityChange change, HolderSet<Block> blocks) implements EntityRecipe {
    public static final RecipeSerializer<EntityPassThroughRecipe> SERIALIZER = new CodecSerializer<>(
            RecordCodecBuilder.<EntityPassThroughRecipe>mapCodec(instance -> instance.group(
                    EntityChange.CODEC.forGetter(EntityPassThroughRecipe::change),
                    RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("block")
                            .forGetter(EntityPassThroughRecipe::blocks)
            ).apply(instance, EntityPassThroughRecipe::new))
                    .validate(EntityPassThroughRecipe::validate),
            StreamCodec.composite(
                    EntityChange.STREAM_CODEC, EntityPassThroughRecipe::change,
                    RecipeSets.streamCodec(Registries.BLOCK), EntityPassThroughRecipe::blocks,
                    EntityPassThroughRecipe::new));

    /** In the order to try them. None if the config doesn't allow the mob. */
    static List<EntityPassThroughRecipe> findAll(Mob mob, Level level) {
        return EntityRecipe.findAll(AllCreativeCraftingRecipes.ENTITY_PASS_THROUGH_TRANSFORMATION,
                CreativeCraftingConfig.ENTITY_PASS_THROUGH_TRANSFORMATION, mob, level);
    }

    private DataResult<EntityPassThroughRecipe> validate() {
        List<String> errors = PassThroughRecipe.validateBlocks(blocks);
        return errors.isEmpty() ? DataResult.success(this) : DataResult.error(() -> String.join("\n", errors));
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return AllCreativeCraftingRecipes.ENTITY_PASS_THROUGH_TRANSFORMATION.getType();
    }
}
