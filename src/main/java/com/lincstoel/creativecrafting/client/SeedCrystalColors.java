package com.lincstoel.creativecrafting.client;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.crystallization.CrystallizationRecipe;
import com.lincstoel.creativecrafting.crystallization.SeedGrowth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Tints seed crystals like the item they grow into. Only for clients, on the render thread. */
public final class SeedCrystalColors {
    private static final int WHITE = 0xFFFFFFFF;

    private static final Map<ResourceLocation, Tint> TINTS = new HashMap<>();

    /** Recipes may have another item after they reload, and models are new ones after resources do. */
    private record Tint(ItemStack item, BakedModel model, int color) {}

    private SeedCrystalColors() {}

    public static int get(ItemStack seed) {
        SeedGrowth growth = seed.get(AllCreativeCraftingItems.SEED_GROWTH);
        Minecraft mc = Minecraft.getInstance();
        if (growth == null || mc.level == null)
            return WHITE;
        ItemStack item = CrystallizationRecipe.byId(growth.recipe(), mc.level)
                .map(recipe -> recipe.getRollableResults().getFirst().getStack())
                .orElse(ItemStack.EMPTY);
        if (item.isEmpty())
            return WHITE;
        BakedModel model = mc.getItemRenderer().getModel(item, mc.level, null, 0);
        Tint tint = TINTS.get(growth.recipe());
        if (tint == null || !ItemStack.isSameItemSameComponents(tint.item(), item) || tint.model() != model) {
            // For now, in case it grows into a seed crystal that in the end grows into this one again.
            TINTS.put(growth.recipe(), new Tint(item, model, WHITE));
            tint = new Tint(item, model, ItemTints.bright(item, model));
            TINTS.put(growth.recipe(), tint);
        }
        return tint.color();
    }
}
