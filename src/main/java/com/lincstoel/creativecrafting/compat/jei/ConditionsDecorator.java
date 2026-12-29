package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.Weather;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.apache.commons.lang3.text.WordUtils;

import java.util.ArrayList;
import java.util.List;

/** Marks recipes with {@link Conditions} on any page, and lists those in a tooltip. */
final class ConditionsDecorator<T> implements IRecipeCategoryDecorator<T> {
    private static final ItemStack ICON = new ItemStack(Items.FILLED_MAP);
    private static final float SCALE = .75f;
    private static final int SIZE = 12;

    private static Conditions conditions(Object recipe) {
        return recipe instanceof RecipeHolder<?> holder ? Conditions.of(holder.value()) : Conditions.NONE;
    }

    @Override
    public void draw(T recipe, IRecipeCategory<T> category, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
            double mouseY) {
        if (conditions(recipe).isEmpty())
            return;
        graphics.pose().pushPose();
        graphics.pose().scale(SCALE, SCALE, 1);
        graphics.renderItem(ICON, 0, 0);
        graphics.pose().popPose();
    }

    @Override
    public void decorateTooltips(ITooltipBuilder tooltip, T recipe, IRecipeCategory<T> category, IRecipeSlotsView slots,
            double mouseX, double mouseY) {
        Conditions conditions = conditions(recipe);
        if (!conditions.isEmpty() && mouseX >= 0 && mouseX < SIZE && mouseY >= 0 && mouseY < SIZE)
            lines(conditions).forEach(tooltip::add);
    }

    private static List<Component> lines(Conditions conditions) {
        List<Component> lines = new ArrayList<>();
        lines.add(text("only"));
        if (!conditions.dimensions().isEmpty())
            lines.add(text("dimension", list(conditions.dimensions().stream()
                    .map(dimension -> name("dimension", dimension.location())).toList())));
        conditions.biomes().ifPresent(biomes -> lines.add(text("biome", list(biomes.stream()
                .flatMap(biome -> biome.unwrapKey().stream()).map(key -> name("biome", key.location())).toList()))));
        if (conditions.minY().isPresent() && conditions.maxY().isPresent())
            lines.add(text("height", conditions.minY().get(), conditions.maxY().get()));
        else {
            conditions.minY().ifPresent(min -> lines.add(text("min_height", min)));
            conditions.maxY().ifPresent(max -> lines.add(text("max_height", max)));
        }
        if (!conditions.weather().isEmpty())
            lines.add(text("weather", list(conditions.weather().stream().map(Weather::getName).toList())));
        return lines;
    }

    /** NeoForge has names for the vanilla dimensions, and vanilla for biomes. */
    static Component name(String kind, ResourceLocation id) {
        return Component.translatableWithFallback(id.toLanguageKey(kind),
                WordUtils.capitalizeFully(id.getPath().replace('_', ' ').replace('/', ' ')));
    }

    /** Tags can have a lot. */
    static Component list(List<Component> names) {
        List<Component> shown = new ArrayList<>(names.subList(0, Math.min(names.size(), SlotGrid.MAX_LISTED)));
        if (names.size() > SlotGrid.MAX_LISTED)
            shown.add(SlotGrid.more(names.size() - SlotGrid.MAX_LISTED));
        return ComponentUtils.formatList(shown, Component.literal(", "));
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.conditions." + key, args)
                .withStyle(key.equals("only") ? ChatFormatting.GOLD : ChatFormatting.GRAY);
    }
}
