package com.lincstoel.creativecrafting.client;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = CreativeCrafting.MOD_ID, dist = Dist.CLIENT)
public final class CreativeCraftingClient {
    public CreativeCraftingClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(CreativeCraftingClient::registerItemColors);
        modBus.addListener(IncompleteItemLooks::registerColors);
        modBus.addListener(IncompleteItemLooks::registerModels);
        modBus.addListener(IncompleteItemLooks::replaceModel);
        NeoForge.EVENT_BUS.addListener(ExposureDisplay::onRenderNameTag);
        NeoForge.EVENT_BUS.addListener(ExposureDisplay::onTooltip);
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> SeedCrystalColors.get(stack), AllCreativeCraftingItems.SEED_CRYSTAL);
    }
}
