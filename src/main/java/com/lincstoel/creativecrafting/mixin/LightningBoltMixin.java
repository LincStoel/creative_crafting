package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.lightning.LightningTransformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lightning destroys items in the tick in which it strikes, and there is no event for all that it hits. */
@Mixin(LightningBolt.class)
abstract class LightningBoltMixin {
    @Shadow
    @Final
    private static int START_LIFE;

    @Shadow
    private int life;

    @Shadow
    private boolean visualOnly;

    @Inject(method = "tick", at = @At("HEAD"))
    private void creative_crafting$transform(CallbackInfo ci) {
        LightningBolt bolt = (LightningBolt) (Object) this;
        // Later flashes have less life.
        if (life == START_LIFE && !visualOnly && bolt.level() instanceof ServerLevel level)
            LightningTransformation.onStrike(level, bolt);
    }
}
