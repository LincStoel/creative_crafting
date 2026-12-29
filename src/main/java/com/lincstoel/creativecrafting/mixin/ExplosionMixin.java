package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.explosion.ExplosionTransformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Transforms blocks when others would break. The event for explosions comes before entities are hurt, when blocks still
 * have to be there to shield them.
 */
@Mixin(Explosion.class)
abstract class ExplosionMixin {
    @Shadow
    @Final
    private Level level;

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void creative_crafting$transformBlocks(boolean spawnParticles, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel)
            ExplosionTransformation.transformBlocks(serverLevel, (Explosion) (Object) this);
    }
}
