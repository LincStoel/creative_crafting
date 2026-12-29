package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.fluid.RecipeFluids;
import com.lincstoel.creativecrafting.recipe.CodecSerializer;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * For items below a stalactite of pointed dripstone that drips. The {@code fluid} is what is above the block that it
 * hangs from: anything that could fill a cauldron there, so water or lava, unless other mods add more.
 */
public final class DripstoneTransformationRecipe extends TimedTransformationRecipe {
    public static final RecipeSerializer<DripstoneTransformationRecipe> SERIALIZER = new CodecSerializer<>(
            RecordCodecBuilder.<DripstoneTransformationRecipe>mapCodec(instance -> instance.group(
                    ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                    RecipeFluids.CODEC.fieldOf("fluid").forGetter(DripstoneTransformationRecipe::fluids)
            ).apply(instance, DripstoneTransformationRecipe::new)).validate(TransformationRecipe::validated),
            StreamCodec.composite(
                    ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                    RecipeFluids.STREAM_CODEC, DripstoneTransformationRecipe::fluids,
                    DripstoneTransformationRecipe::new));

    private final RecipeFluids fluids;

    public DripstoneTransformationRecipe(ProcessingRecipeParams params, RecipeFluids fluids) {
        super(AllCreativeCraftingRecipes.DRIPSTONE_TRANSFORMATION, params, false);
        this.fluids = fluids;
    }

    public RecipeFluids fluids() {
        return fluids;
    }

    @Override
    protected ModConfigSpec.IntValue defaultTime() {
        return CreativeCraftingConfig.DRIPSTONE_DEFAULT_TIME;
    }

    @Override
    public boolean worksAt(Level level, BlockPos pos) {
        Fluid dripping = drippingOn(level, pos);
        return dripping != Fluids.EMPTY && fluids.contains(dripping);
    }

    /** The same as for a cauldron in that place. Empty if nothing drips. */
    static Fluid drippingOn(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !level.isLoaded(pos))
            return Fluids.EMPTY;
        BlockPos tip = PointedDripstoneBlock.findStalactiteTipAboveCauldron(level, pos);
        return tip == null ? Fluids.EMPTY
                : RecipeFluids.still(PointedDripstoneBlock.getCauldronFillFluidType(server, tip));
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (fluids.isEmptyList())
            errors.add("Recipe has no fluid.");
        for (Holder<Fluid> fluid : fluids.known()) {
            if (fluid.value().getFluidType().getDripInfo() == null)
                errors.add("Dripstone doesn't drip " + fluid.getRegisteredName() + ".");
        }
        return errors;
    }
}
