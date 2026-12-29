package com.lincstoel.creativecrafting.assembly;

import com.lincstoel.creativecrafting.client.IncompleteItemLooks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/**
 * A transitional item for any sequenced assembly. Create stores the recipe's id on it, which keeps recipes apart, and
 * gives it its name and its look.
 */
public final class IncompleteItem extends SequencedAssemblyItem {
    public IncompleteItem(Properties properties) {
        super(properties);
    }

    /** The main result of the recipe that the item is in. Empty if it isn't in any. Not a copy. */
    public static ItemStack output(ItemStack stack, RecipeManager recipes) {
        var assembly = stack.get(AllDataComponents.SEQUENCED_ASSEMBLY);
        if (assembly == null)
            return ItemStack.EMPTY;
        ItemStack output = recipes.byKey(assembly.id())
                .map(holder -> holder.value() instanceof SequencedAssemblyRecipe recipe ? recipe : null)
                .flatMap(recipe -> recipe.resultPool.stream().findFirst())
                .map(ProcessingOutput::getStack)
                .orElse(ItemStack.EMPTY);
        // Would otherwise be named and look like itself, forever.
        return output.getItem() instanceof IncompleteItem ? ItemStack.EMPTY : output;
    }

    @Override
    public Component getName(ItemStack stack) {
        RecipeManager recipes = recipes();
        ItemStack output = recipes == null ? ItemStack.EMPTY : output(stack, recipes);
        return output.isEmpty() ? super.getName(stack)
                : Component.translatable(getDescriptionId() + ".of", output.getHoverName());
    }

    /** Names are asked for without a level. */
    @Nullable
    private static RecipeManager recipes() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && (server.isSameThread() || !FMLEnvironment.dist.isClient()))
            return server.getRecipeManager();
        return FMLEnvironment.dist.isClient() ? IncompleteItemLooks.recipes() : null;
    }
}
