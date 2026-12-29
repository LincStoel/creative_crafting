package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.transformation.Exposure;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows how long any item has been out in the sun as a bar, in place of its own, such as durability. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @ModifyReturnValue(method = "isBarVisible", at = @At("RETURN"))
    private boolean creative_crafting$showExposure(boolean visible) {
        return visible || Exposure.of((ItemStack) (Object) this) != null;
    }

    @ModifyReturnValue(method = "getBarWidth", at = @At("RETURN"))
    private int creative_crafting$exposureWidth(int width) {
        Exposure exposure = Exposure.of((ItemStack) (Object) this);
        return exposure == null ? width : exposure.barWidth();
    }

    @ModifyReturnValue(method = "getBarColor", at = @At("RETURN"))
    private int creative_crafting$exposureColor(int color) {
        Exposure exposure = Exposure.of((ItemStack) (Object) this);
        return exposure == null ? color : exposure.barColor();
    }
}
