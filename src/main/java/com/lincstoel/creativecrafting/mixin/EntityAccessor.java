package com.lincstoel.creativecrafting.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityAccessor {
    /** How much blocks such as cobwebs slow it down in its next tick, or zero if they don't. */
    @Accessor("stuckSpeedMultiplier")
    Vec3 creative_crafting$getStuckSpeedMultiplier();

    @Accessor("stuckSpeedMultiplier")
    void creative_crafting$setStuckSpeedMultiplier(Vec3 multiplier);
}
