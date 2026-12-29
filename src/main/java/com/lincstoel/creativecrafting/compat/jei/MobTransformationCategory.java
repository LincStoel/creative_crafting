package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.CreativeCraftingConfig.Section;
import com.lincstoel.creativecrafting.recipe.EntityRecipe;
import com.lincstoel.creativecrafting.transformation.EntityBeaconRecipe;
import com.lincstoel.creativecrafting.transformation.EntityLunarRecipe;
import com.lincstoel.creativecrafting.transformation.EntityPassThroughRecipe;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

/** The pages for mobs in the beams of beacons, in blocks and under the moon. */
public abstract class MobTransformationCategory<T extends EntityRecipe> extends SceneCategory<T> {
    public static final ResourceLocation BEACON = CreativeCrafting.rl("entity_beacon_transformation");
    public static final ResourceLocation PASS_THROUGH = CreativeCrafting.rl("entity_pass_through_transformation");
    public static final ResourceLocation LUNAR = CreativeCrafting.rl("entity_lunar_transformation");

    private final MobSlots mobs;

    private MobTransformationCategory(Info<T> info, Section<EntityType<?>> config) {
        super(info);
        mobs = new MobSlots(config);
    }

    protected abstract AnimatedKinetics picture(T recipe);

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses) {
        mobs.setRecipe(builder, recipe.change());
    }

    @Override
    protected void drawPicture(T recipe, GuiGraphics graphics) {
        picture(recipe).draw(graphics, WIDTH / 2 - 11, PICTURE_BOTTOM + 1);
        mobs.draw(graphics, recipe.change());
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<T> recipe, IRecipeSlotsView slots, double mouseX,
            double mouseY) {
        super.getTooltip(tooltip, recipe, slots, mouseX, mouseY);
        mobs.addTooltip(tooltip, recipe.value().change(), mouseX, mouseY);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe." + key, args);
    }

    public static final class Beacon extends MobTransformationCategory<EntityBeaconRecipe> {
        private final AnimatedKinetics picture = new AnimatedBeacon();

        public Beacon(Info<EntityBeaconRecipe> info) {
            super(info, CreativeCraftingConfig.ENTITY_BEACON_TRANSFORMATION);
        }

        @Override
        protected AnimatedKinetics picture(EntityBeaconRecipe recipe) {
            return picture;
        }

        @Override
        protected Component caption(EntityBeaconRecipe recipe) {
            return text("beacon_transformation.pass");
        }

        @Override
        protected List<Component> help(EntityBeaconRecipe recipe) {
            return List.of(text("entity_beacon_transformation.how"));
        }
    }

    public static final class PassThrough extends MobTransformationCategory<EntityPassThroughRecipe> {
        private final AnimatedKinetics endPortal = new AnimatedEndPortal();

        public PassThrough(Info<EntityPassThroughRecipe> info) {
            super(info, CreativeCraftingConfig.ENTITY_PASS_THROUGH_TRANSFORMATION);
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, EntityPassThroughRecipe recipe, IFocusGroup focuses) {
            super.setRecipe(builder, recipe, focuses);
            TransformationCategory.PassThrough.addBlocks(builder, recipe.blocks());
        }

        @Override
        protected AnimatedKinetics picture(EntityPassThroughRecipe recipe) {
            return TransformationCategory.PassThrough.picture(recipe.blocks(), endPortal);
        }

        @Override
        protected Component caption(EntityPassThroughRecipe recipe) {
            return text("pass_through_transformation.pass",
                    TransformationCategory.PassThrough.shown(recipe.blocks()).getName());
        }

        @Override
        protected List<Component> help(EntityPassThroughRecipe recipe) {
            List<Component> lines = new ArrayList<>();
            lines.add(text("entity_pass_through_transformation.how"));
            lines.addAll(TransformationCategory.PassThrough.list(recipe.blocks()));
            return lines;
        }
    }

    public static final class Lunar extends MobTransformationCategory<EntityLunarRecipe> {
        public Lunar(Info<EntityLunarRecipe> info) {
            super(info, CreativeCraftingConfig.ENTITY_LUNAR_TRANSFORMATION);
        }

        @Override
        protected AnimatedKinetics picture(EntityLunarRecipe recipe) {
            return new AnimatedMoon(cycle(recipe.moonlight().phases()));
        }

        @Override
        protected Component caption(EntityLunarRecipe recipe) {
            return text("lunar_transformation.leave", cycle(recipe.moonlight().phases()).getName(),
                    StringUtil.formatTickDuration(recipe.time(), 20));
        }

        @Override
        protected List<Component> help(EntityLunarRecipe recipe) {
            List<Component> lines = new ArrayList<>();
            lines.add(text("entity_lunar_transformation.how"));
            lines.addAll(TransformationCategory.Lunar.list(recipe.moonlight().phases()));
            return lines;
        }
    }
}
