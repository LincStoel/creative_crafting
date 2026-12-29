package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.recipe.FanPlace;
import com.lincstoel.creativecrafting.sandblasting.SandblastingType;
import com.lincstoel.creativecrafting.spraying.SprayingType;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessing;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Create has a single processing time for everything that fans do, and doesn't tell processing types where items are. */
@Mixin(FanProcessing.class)
abstract class FanProcessingMixin {
    /** The configured time, for items on belts and depots, and for ones on the ground. */
    @ModifyExpressionValue(method = {
            "applyProcessing(Lcom/simibubi/create/content/kinetics/belt/transport/TransportedItemStack;Lnet/minecraft/world/level/Level;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour$TransportedResult;",
            "decrementProcessingTime"
    }, at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"), require = 2)
    private static int creative_crafting$sandblastSlowly(int time, @Local(argsOnly = true) FanProcessingType type) {
        return type instanceof SandblastingType ? SandblastingType.time(time) : time;
    }

    @WrapOperation(method = "canProcess", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;canProcess(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;)Z"))
    private static boolean creative_crafting$rememberPlace(FanProcessingType type, ItemStack stack, Level level,
            Operation<Boolean> original, @Local(argsOnly = true) ItemEntity item) {
        return FanPlace.during(new FanPlace(item.blockPosition(), item, null), () -> original.call(type, stack, level));
    }

    @WrapOperation(method = "applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Z",
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;process(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;)Ljava/util/List;"))
    private static List<ItemStack> creative_crafting$rememberPlaceOfResult(FanProcessingType type, ItemStack stack,
            Level level, Operation<List<ItemStack>> original, @Local(argsOnly = true) ItemEntity item) {
        return FanPlace.during(new FanPlace(item.blockPosition(), item, null), () -> original.call(type, stack, level));
    }

    @WrapOperation(method = "applyProcessing(Lcom/simibubi/create/content/kinetics/belt/transport/TransportedItemStack;Lnet/minecraft/world/level/Level;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour$TransportedResult;",
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;process(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;)Ljava/util/List;"))
    private static List<ItemStack> creative_crafting$rememberTransported(FanProcessingType type, ItemStack stack,
            Level level, Operation<List<ItemStack>> original, @Local(argsOnly = true) TransportedItemStack item) {
        return FanPlace.during(item, () -> original.call(type, stack, level));
    }

    /**
     * Items on the ground remember what they have been processed with, and are never processed that way again. In a
     * sequenced assembly, the next step can be the same.
     */
    @Inject(method = "applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Z",
            at = @At("RETURN"))
    private static void creative_crafting$allowNextStep(ItemEntity item, FanProcessingType type,
            CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && (type instanceof SandblastingType || type instanceof SprayingType)
                && item.getItem().has(AllDataComponents.SEQUENCED_ASSEMBLY))
            item.getPersistentData().getCompound("CreateData").remove("Processing");
    }

    /** The same for belts and depots, where results take this over from the item before. */
    @Inject(method = "applyProcessing(Lcom/simibubi/create/content/kinetics/belt/transport/TransportedItemStack;Lnet/minecraft/world/level/Level;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour$TransportedResult;",
            at = @At("RETURN"))
    private static void creative_crafting$allowNextStep(TransportedItemStack item, Level level, FanProcessingType type,
            CallbackInfoReturnable<TransportedResult> cir) {
        if (cir.getReturnValue().doesNothing() || !(type instanceof SandblastingType || type instanceof SprayingType))
            return;
        for (TransportedItemStack result : cir.getReturnValue().getOutputs()) {
            if (result.stack.has(AllDataComponents.SEQUENCED_ASSEMBLY))
                result.processedBy = null;
        }
    }
}
