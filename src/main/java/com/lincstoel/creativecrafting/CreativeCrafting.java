package com.lincstoel.creativecrafting;

import com.lincstoel.creativecrafting.rolling.RollingWheelBehaviour;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.api.event.BlockEntityBehaviourEvent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(CreativeCrafting.MOD_ID)
public final class CreativeCrafting {
    public static final String MOD_ID = "creative_crafting";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreativeCrafting(IEventBus modBus, ModContainer container) {
        NeoForge.EVENT_BUS.addListener(CreativeCrafting::attachBehaviours);
    }

    private static void attachBehaviours(BlockEntityBehaviourEvent event) {
        event.forType(AllBlockEntityTypes.CRUSHING_WHEEL.get(), wheel -> event.attach(new RollingWheelBehaviour(wheel)));
    }

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
