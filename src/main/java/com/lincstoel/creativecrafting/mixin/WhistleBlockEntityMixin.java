package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.resonance.Resonance;
import com.simibubi.create.content.decoration.steamWhistle.WhistleBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only clients work out whether whistles make a sound, so this does the same on the server. */
@Mixin(WhistleBlockEntity.class)
abstract class WhistleBlockEntityMixin {
    @Shadow
    protected int pitch;

    @Unique
    private int creative_crafting$ticksOn;

    @Shadow
    protected abstract boolean isPowered();

    @Shadow
    public abstract FluidTankBlockEntity getTank();

    @Inject(method = "tick", at = @At("RETURN"))
    private void creative_crafting$resonate(CallbackInfo ci) {
        WhistleBlockEntity whistle = (WhistleBlockEntity) (Object) this;
        if (!(whistle.getLevel() instanceof ServerLevel level))
            return;
        if (!isPowered() || !creative_crafting$hasSteam()) {
            creative_crafting$ticksOn = 0;
            return;
        }
        if (creative_crafting$ticksOn++ % Resonance.WHISTLE_INTERVAL == 0)
            Resonance.onWhistle(level, whistle.getBlockPos(), whistle.getBlockState(), pitch);
    }

    @Unique
    private boolean creative_crafting$hasSteam() {
        FluidTankBlockEntity tank = getTank();
        return tank != null && tank.boiler.isActive() && (tank.boiler.passiveHeat || tank.boiler.activeHeat > 0);
    }
}
