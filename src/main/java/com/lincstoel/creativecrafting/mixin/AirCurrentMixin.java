package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.recipe.FanPlace;
import com.lincstoel.creativecrafting.sandblasting.Sands;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Function;

/** Tells {@link FanPlace} about belts and depots, and lets fans blow through sand. Not done with Create's fan_transparent tag, as that can't follow the config. */
@Mixin(AirCurrent.class)
abstract class AirCurrentMixin {
    /** Looks at the block itself rather than what a copycat looks like, as that is what makes fans sandblast. */
    @ModifyExpressionValue(method = "getFlowLimit", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/fan/AirCurrent;shouldAlwaysPass(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean creative_crafting$passThroughSand(boolean passes, @Local(ordinal = 0) BlockState state) {
        return passes || Sands.contains(state);
    }

    @WrapOperation(method = "tickAffectedHandlers", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour;handleProcessingOnAllItems(Ljava/util/function/Function;)V"))
    private void creative_crafting$rememberPlace(TransportedItemStackHandlerBehaviour handler,
            Function<TransportedItemStack, TransportedResult> processing, Operation<Void> original) {
        FanPlace.during(new FanPlace(handler.getPos(), null, null), () -> original.call(handler, processing));
    }
}
