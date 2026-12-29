package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.transformation.BlockLunarTransformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where vanilla ticks random blocks. There is no event for it. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "tickChunk", at = @At("HEAD"))
    private void creative_crafting$transformUnderMoon(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        BlockLunarTransformation.tickChunk((ServerLevel) (Object) this, chunk);
    }
}
