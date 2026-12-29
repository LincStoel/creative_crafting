package com.lincstoel.creativecrafting.spraying;

import com.lincstoel.creativecrafting.fluid.RecipeFluids;
import com.simibubi.create.AllTags.AllFluidTags;
import com.simibubi.create.api.registry.CreateRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers a {@link SprayingType} for every fluid. Create saves only the id of the type on items that are being
 * processed, and its types can't be added once recipes load, so there can't be one for all fluids or one per recipe.
 */
public final class SprayingTypes {
    private SprayingTypes() {}

    /** Create's registry comes after all of Minecraft's, so all fluids are there by now. */
    public static void register(RegisterEvent event) {
        event.register(CreateRegistries.FAN_PROCESSING_TYPE, helper -> {
            for (Fluid fluid : BuiltInRegistries.FLUID) {
                if (fluid != Fluids.EMPTY && RecipeFluids.still(fluid) == fluid)
                    helper.register(id(fluid), new SprayingType(fluid));
            }
        });
    }

    /** Also the id of the fluid's JEI page. */
    public static ResourceLocation id(Fluid still) {
        return RecipeFluids.id("spraying", still);
    }

    /** Whether fans can spray with it at all, rather than do what Create makes them do in it. */
    public static boolean canSpray(Fluid still) {
        return RecipeFluids.canBePlaced(still)
                && !AllFluidTags.FAN_PROCESSING_CATALYSTS_SPLASHING.matches(still)
                && !AllFluidTags.FAN_PROCESSING_CATALYSTS_BLASTING.matches(still)
                && !AllFluidTags.FAN_PROCESSING_CATALYSTS_SMOKING.matches(still)
                && !AllFluidTags.FAN_PROCESSING_CATALYSTS_HAUNTING.matches(still);
    }
}
