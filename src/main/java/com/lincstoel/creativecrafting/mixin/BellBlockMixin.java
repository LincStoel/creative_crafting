package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.resonance.Resonance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create's bells ring in their own way, which {@link AbstractBellBlockMixin} is for. */
@Mixin(BellBlock.class)
abstract class BellBlockMixin {
    @Inject(method = "attemptToRing(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
            at = @At("RETURN"))
    private void creative_crafting$resonate(@Nullable Entity entity, Level level, BlockPos pos,
            @Nullable Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && level instanceof ServerLevel serverLevel)
            Resonance.onBell(serverLevel, pos);
    }
}
