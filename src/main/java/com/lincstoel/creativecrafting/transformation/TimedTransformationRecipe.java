package com.lincstoel.creativecrafting.transformation;

import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** For items that have to lie somewhere for a while. Has an optional {@code processing_time}, in ticks. */
public abstract class TimedTransformationRecipe extends TransformationRecipe {
    protected TimedTransformationRecipe(IRecipeTypeInfo type, ProcessingRecipeParams params, boolean levitates) {
        super(type, params, levitates);
    }

    protected abstract ModConfigSpec.IntValue defaultTime();

    /** How long it takes, in ticks. */
    public final int time() {
        return processingDuration > 0 ? processingDuration : CreativeCraftingConfig.getOrDefault(defaultTime());
    }

    @Override
    protected boolean canSpecifyDuration() {
        return true;
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (processingDuration < 0)
            errors.add("Recipe has a negative processing_time.");
        return errors;
    }
}
