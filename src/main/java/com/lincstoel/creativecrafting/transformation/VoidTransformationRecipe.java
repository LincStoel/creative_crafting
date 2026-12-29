package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.List;

/** For items that fall into the void of a {@code dimension}, the End by default. Can have several results. */
public final class VoidTransformationRecipe extends TransformationRecipe {
    private static final int MAX_RESULTS = 9;

    public VoidTransformationRecipe(ProcessingRecipeParams params) {
        super(AllCreativeCraftingRecipes.VOID_TRANSFORMATION, params, true);
    }

    /** The ones in its conditions, or else the End. */
    public List<ResourceKey<Level>> dimensions() {
        List<ResourceKey<Level>> dimensions = Conditions.of(this).dimensions();
        return dimensions.isEmpty() ? List.of(Level.END) : dimensions;
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (Conditions.of(this).hasHeight())
            errors.add("A min_y or max_y has no impact on this type of recipe, as it works below the world.");
        return errors;
    }

    @Override
    public boolean worksAt(Level level, BlockPos pos) {
        return worksIn(level) && pos.getY() < level.getMinBuildHeight();
    }

    boolean worksIn(Level level) {
        return dimensions().contains(level.dimension());
    }

    @Override
    protected int getMaxOutputCount() {
        return MAX_RESULTS;
    }
}
