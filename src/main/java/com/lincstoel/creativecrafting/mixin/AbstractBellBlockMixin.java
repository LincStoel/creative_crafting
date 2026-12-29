package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.resonance.Resonance;
import com.simibubi.create.content.equipment.bell.AbstractBellBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Peculiar and haunted bells. */
@Mixin(AbstractBellBlock.class)
abstract class AbstractBellBlockMixin {
    @Inject(method = "ring", at = @At("RETURN"))
    private void creative_crafting$resonate(Level level, BlockPos pos, Direction direction, Player player,
            CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && level instanceof ServerLevel serverLevel)
            Resonance.onBell(serverLevel, pos);
    }
}
