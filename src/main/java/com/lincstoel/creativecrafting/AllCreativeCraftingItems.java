package com.lincstoel.creativecrafting;

import com.lincstoel.creativecrafting.assembly.IncompleteItem;
import com.lincstoel.creativecrafting.crystallization.SeedCrystalItem;
import com.lincstoel.creativecrafting.crystallization.SeedGrowth;
import com.lincstoel.creativecrafting.transformation.Exposure;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own items, and the components on them. */
public final class AllCreativeCraftingItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreativeCrafting.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreativeCrafting.MOD_ID);

    /**
     * Not in a creative tab, like Create's incomplete items, as it does nothing without {@link #SEED_GROWTH}.
     * Doesn't burn, as recipes in lava could never finish otherwise.
     */
    public static final DeferredItem<SeedCrystalItem> SEED_CRYSTAL = ITEMS.registerItem("seed_crystal",
            SeedCrystalItem::new, new Item.Properties().fireResistant());

    /** For data packs to use in sequenced assemblies. Not in a creative tab either, as only a recipe gives it a look. */
    public static final DeferredItem<IncompleteItem> INCOMPLETE_ITEM = ITEMS.registerItem("incomplete_item",
            IncompleteItem::new);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SeedGrowth>> SEED_GROWTH =
            COMPONENTS.registerComponentType("seed_growth", builder -> builder
                    .persistent(SeedGrowth.CODEC).networkSynchronized(SeedGrowth.STREAM_CODEC));

    /** On any item that a solar transformation recipe has started on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Exposure>> EXPOSURE =
            COMPONENTS.registerComponentType("exposure", builder -> builder
                    .persistent(Exposure.CODEC).networkSynchronized(Exposure.STREAM_CODEC));

    private AllCreativeCraftingItems() {}

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
    }
}
