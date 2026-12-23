package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.rolling.RollingWheelBehaviour;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Belts only look for machines two blocks above them, with nothing between. Rolling wheels sit right on top. */
@Mixin(BeltInventory.class)
abstract class BeltInventoryMixin {
    @Shadow
    @Final
    BeltBlockEntity belt;

    @Inject(method = "getBeltProcessingAtSegment", at = @At("HEAD"), cancellable = true)
    private void creative_crafting$findRollingWheel(int segment, CallbackInfoReturnable<BeltProcessingBehaviour> cir) {
        RollingWheelBehaviour wheel =
                RollingWheelBehaviour.above(belt.getLevel(), BeltHelper.getPositionForOffset(belt, segment));
        if (wheel != null)
            cir.setReturnValue(wheel);
    }

    @WrapOperation(method = "handleBeltProcessingAndCheckIfRemoved", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/behaviour/BeltProcessingBehaviour;isBlocked(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean creative_crafting$rollingWheelIsNotInTheWay(BlockGetter level, BlockPos beltPos,
            Operation<Boolean> isBlocked) {
        return RollingWheelBehaviour.above(level, beltPos) == null && isBlocked.call(level, beltPos);
    }
}
