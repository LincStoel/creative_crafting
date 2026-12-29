package com.lincstoel.creativecrafting;

import com.lincstoel.creativecrafting.crystallization.Crystallization;
import com.lincstoel.creativecrafting.explosion.ExplosionTransformation;
import com.lincstoel.creativecrafting.lightning.LightningTransformation;
import com.lincstoel.creativecrafting.resonance.Resonance;
import com.lincstoel.creativecrafting.rolling.RollingWheelBehaviour;
import com.lincstoel.creativecrafting.sandblasting.SandblastingType;
import com.lincstoel.creativecrafting.spraying.SprayingTypes;
import com.lincstoel.creativecrafting.transformation.EntityTransformation;
import com.lincstoel.creativecrafting.transformation.ItemTransformation;
import com.lincstoel.creativecrafting.transformation.TimedTransformation;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.api.event.BlockEntityBehaviourEvent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(CreativeCrafting.MOD_ID)
public final class CreativeCrafting {
    public static final String MOD_ID = "creative_crafting";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreativeCrafting(IEventBus modBus, ModContainer container) {
        AllCreativeCraftingItems.register(modBus);
        AllCreativeCraftingRecipes.register(modBus);
        modBus.addListener(SprayingTypes::register);
        modBus.addListener(SandblastingType::register);
        container.registerConfig(ModConfig.Type.SERVER, CreativeCraftingConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(CreativeCrafting::attachBehaviours);
        NeoForge.EVENT_BUS.addListener(Crystallization::onEntityTick);
        NeoForge.EVENT_BUS.addListener(ItemTransformation::onEntityTick);
        NeoForge.EVENT_BUS.addListener(TimedTransformation::onExpire);
        NeoForge.EVENT_BUS.addListener(EntityTransformation::onEntityTick);
        NeoForge.EVENT_BUS.addListener(LightningTransformation::onInvulnerabilityCheck);
        // Last, so that other mods can protect items first.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ExplosionTransformation::onDetonate);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LightningTransformation::onStruck);
        // Last as well, as other mods can change what is played.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Resonance::onNoteBlock);
    }

    private static void attachBehaviours(BlockEntityBehaviourEvent event) {
        event.forType(AllBlockEntityTypes.CRUSHING_WHEEL.get(), wheel -> event.attach(new RollingWheelBehaviour(wheel)));
    }

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
