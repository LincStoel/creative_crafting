package com.lincstoel.creativecrafting.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    /** Drops what isn't in an equipment slot, such as saddles and the contents of chests. */
    @Invoker("dropEquipment")
    void creative_crafting$dropEquipment();
}
