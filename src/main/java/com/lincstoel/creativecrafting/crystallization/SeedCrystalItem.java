package com.lincstoel.creativecrafting.crystallization;

import com.lincstoel.creativecrafting.AllCreativeCraftingItems;
import com.lincstoel.creativecrafting.client.SeedCrystalColors;
import com.lincstoel.creativecrafting.fluid.RecipeFluids;
import net.createmod.catnip.theme.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.List;

/** What the ingredients of a recipe combine into. Has a progress bar like Create's incomplete items. */
public final class SeedCrystalItem extends Item {
    private static final int BAR_WIDTH = 13;
    private static final int BAR_START = 0xFFFFC074;
    private static final int BAR_END = 0xFF46FFE0;
    private static final int PARTICLE_CHANCE = 3;

    public SeedCrystalItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!entity.level().isClientSide)
            Crystallization.grow(entity);
        else if (entity.getRandom().nextInt(PARTICLE_CHANCE) == 0 && Crystallization.isGrowing(entity))
            sparkle(entity);
        // The rest of its tick goes on as usual, unless it's gone.
        return entity.isRemoved();
    }

    /** Only called on clients. */
    private static void sparkle(ItemEntity entity) {
        int color = SeedCrystalColors.get(entity.getItem());
        entity.level().addParticle(new DustParticleOptions(new Color(color).asVectorF(), .7f),
                entity.getRandomX(1), entity.getRandomY() + .15, entity.getRandomZ(1), 0, .05, 0);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(AllCreativeCraftingItems.SEED_GROWTH);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(progress(stack) * BAR_WIDTH);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Color.mixColors(BAR_START, BAR_END, progress(stack));
    }

    private static float progress(ItemStack stack) {
        SeedGrowth growth = stack.get(AllCreativeCraftingItems.SEED_GROWTH);
        return growth == null ? 0 : growth.progress();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SeedGrowth growth = stack.get(AllCreativeCraftingItems.SEED_GROWTH);
        Level level = context.level();
        if (growth == null || level == null)
            return;
        CrystallizationRecipe.byId(growth.recipe(), level).ifPresent(recipe -> {
            List<Component> fluids = recipe.fluids().still()
                    .filter(RecipeFluids::canBePlaced)
                    .map(fluid -> new FluidStack(fluid, FluidType.BUCKET_VOLUME).getHoverName())
                    .distinct()
                    .toList();
            tooltip.add(text("becomes", recipe.getRollableResults().getFirst().getStack().getHoverName()));
            tooltip.add(text("grows_in", ComponentUtils.formatList(fluids, Component.literal(", "))));
            tooltip.add(text("time_left", StringUtil.formatTickDuration(growth.ticksLeft(),
                    level.tickRateManager().tickrate())));
        });
    }

    private MutableComponent text(String key, Object arg) {
        return Component.translatable(getDescriptionId() + "." + key, arg).withStyle(ChatFormatting.GRAY);
    }
}
