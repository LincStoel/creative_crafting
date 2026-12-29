package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.pressing.FallingBlockPressing;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Presses with blocks wherever they land, which {@code Fallable.onLand} only hears about if they stay a block. */
@Mixin(FallingBlockEntity.class)
abstract class FallingBlockEntityMixin {
    @Inject(method = "causeFallDamage", at = @At("HEAD"))
    private void creative_crafting$press(float fallDistance, float multiplier, DamageSource source,
            CallbackInfoReturnable<Boolean> cir) {
        FallingBlockPressing.onLand((FallingBlockEntity) (Object) this);
    }
}
