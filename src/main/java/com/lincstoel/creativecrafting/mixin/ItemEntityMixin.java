package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.explosion.ExplosionTransformation;
import com.lincstoel.creativecrafting.lightning.LightningTransformation;
import com.lincstoel.creativecrafting.transformation.ItemTransformation;
import com.lincstoel.creativecrafting.transformation.TimedTransformation;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps results apart from items that aren't, as merging would treat all of them like one or the other. */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @Inject(method = "tryToMerge", at = @At("HEAD"), cancellable = true)
    private void creative_crafting$keepResultsApart(ItemEntity other, CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (!ItemTransformation.canMerge(item, other) || !ExplosionTransformation.canMerge(item, other)
                || !LightningTransformation.canMerge(item, other) || !TimedTransformation.canMerge(item, other))
            ci.cancel();
    }
}
