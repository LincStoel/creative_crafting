package com.lincstoel.creativecrafting.client;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.assembly.IncompleteItem;
import com.simibubi.create.AllDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Makes incomplete items look like what they become: blocks have a hole with gears in it, and everything else is a box
 * in the same color. Only for clients, on the render thread.
 */
public final class IncompleteItemLooks {
    static final ModelResourceLocation HOLE = part("hole");
    static final ModelResourceLocation GEARS = part("gears");
    /** The tint of the hole in its model, far from any that the block itself may use. */
    private static final int HOLE_TINT = 1000;
    private static final int BOX_TINT = 0;
    private static final int WHITE = 0xFFFFFFFF;

    private static final Map<ResourceLocation, Look> LOOKS = new HashMap<>();

    /**
     * The recipe may have another output after recipes reload, and models are new ones after resources do, which
     * outdates the rest.
     *
     * @param block the block with a hole, or null for the box
     */
    private record Look(ItemStack output, BakedModel outputModel, @Nullable BakedModel block, int tint) {}

    private IncompleteItemLooks() {}

    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(CreativeCrafting.rl("item/incomplete_block/" + name));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(HOLE);
        event.register(GEARS);
    }

    static void replaceModel(ModelEvent.ModifyBakingResult event) {
        event.getModels().computeIfPresent(
                ModelResourceLocation.inventory(AllCreativeCraftingItems.INCOMPLETE_ITEM.getId()),
                (id, model) -> new Box(model));
    }

    static void registerColors(RegisterColorHandlersEvent.Item event) {
        event.register(IncompleteItemLooks::color, AllCreativeCraftingItems.INCOMPLETE_ITEM);
    }

    /** Null while not in a world. */
    @Nullable
    public static RecipeManager recipes() {
        var connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.getRecipeManager();
    }

    private static int color(ItemStack stack, int tintIndex) {
        Look look = get(stack);
        if (look == null)
            return WHITE;
        if (look.block() == null)
            return tintIndex == BOX_TINT ? look.tint() : WHITE;
        return tintIndex == HOLE_TINT ? look.tint()
                : Minecraft.getInstance().getItemColors().getColor(look.output(), tintIndex);
    }

    @Nullable
    private static Look get(ItemStack stack) {
        var assembly = stack.get(AllDataComponents.SEQUENCED_ASSEMBLY);
        RecipeManager recipes = recipes();
        if (assembly == null || recipes == null)
            return null;
        ItemStack output = IncompleteItem.output(stack, recipes);
        if (output.isEmpty())
            return null;
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getItemRenderer().getModel(output, mc.level, null, 0);
        Look look = LOOKS.get(assembly.id());
        if (look == null || !ItemStack.isSameItemSameComponents(look.output(), output) || look.outputModel() != model) {
            look = make(output, model);
            LOOKS.put(assembly.id(), look);
        }
        return look;
    }

    private static Look make(ItemStack output, BakedModel model) {
        if (output.getItem() instanceof BlockItem && model.isGui3d() && !model.isCustomRenderer()) {
            BakedModel block = IncompleteBlockModel.create(output, model);
            if (block != null)
                return new Look(output, model, block, ItemTints.brightest(output, model));
        }
        return new Look(output, model, null, ItemTints.bright(output, model));
    }

    private static final class Box extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel box, ItemStack stack, @Nullable ClientLevel level,
                    @Nullable LivingEntity entity, int seed) {
                Look look = get(stack);
                return look == null || look.block() == null ? box : look.block();
            }
        };

        private Box(BakedModel box) {
            super(box);
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }
}
