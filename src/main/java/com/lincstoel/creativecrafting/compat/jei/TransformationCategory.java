package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.transformation.BeaconTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.DripstoneTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.LunarTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.MoonPhase;
import com.lincstoel.creativecrafting.transformation.PassThroughRecipe;
import com.lincstoel.creativecrafting.transformation.SolarTransformationRecipe;
import com.lincstoel.creativecrafting.transformation.TransformationRecipe;
import com.lincstoel.creativecrafting.transformation.VoidTransformationRecipe;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The pages for transformations of items in and under different things, laid out like the one for anvil pressing. */
public abstract class TransformationCategory<T extends TransformationRecipe> extends CreateRecipeCategory<T> {
    public static final ResourceLocation BEACON = CreativeCrafting.rl("beacon_transformation");
    public static final ResourceLocation PASS_THROUGH = CreativeCrafting.rl("pass_through_transformation");
    public static final ResourceLocation VOID = CreativeCrafting.rl("void_transformation");
    public static final ResourceLocation LUNAR = CreativeCrafting.rl("lunar_transformation");
    public static final ResourceLocation SOLAR = CreativeCrafting.rl("solar_transformation");
    public static final ResourceLocation DRIPSTONE = CreativeCrafting.rl("dripstone_transformation");
    static final int WIDTH = 177;
    static final int HEIGHT = 102;
    private static final int SLOT_Y = 68;
    private static final int SLOT_SIZE = 19;
    private static final int MAX_COLUMNS = 3;
    /** How far everything else moves to the left for three columns of results. */
    private static final int WIDE_SHIFT = 15;

    private TransformationCategory(Info<T> info) {
        super(info);
    }

    protected abstract AnimatedKinetics picture(T recipe);

    /** What to pass through, below the picture. */
    protected abstract Component caption(T recipe);

    /** Tooltip lines about how it works. */
    protected abstract List<Component> help(T recipe);

    /** What happens to the result, as the last line of the tooltip. */
    protected Component outcome(T recipe) {
        return text(recipe.levitates() ? "transformation.floats" : "transformation.flies_on");
    }

    private int shift(T recipe) {
        return recipe.getRollableResults().size() >= MAX_COLUMNS ? WIDE_SHIFT : 0;
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses) {
        int shift = shift(recipe);
        builder.addSlot(RecipeIngredientRole.INPUT, 27 - shift, SLOT_Y)
                .setBackground(getRenderedSlot(), -1, -1)
                .addItemStacks(AllowedInputs.of(CreativeCraftingConfig.of(recipe.getTypeInfo()),
                        recipe.getIngredients().getFirst()));
        List<ProcessingOutput> outputs = recipe.getRollableResults();
        // More rows go above the arrow's.
        for (int i = 0; i < outputs.size(); i++) {
            ProcessingOutput output = outputs.get(i);
            builder.addSlot(RecipeIngredientRole.OUTPUT, 131 - shift + i % MAX_COLUMNS * SLOT_SIZE,
                            SLOT_Y - i / MAX_COLUMNS * SLOT_SIZE)
                    .setBackground(getRenderedSlot(output), -1, -1)
                    .addItemStack(output.getStack())
                    .addRichTooltipCallback(addStochasticTooltip(output));
        }
    }

    @Override
    protected void draw(T recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        int shift = shift(recipe);
        AllGuiTextures.JEI_SHADOW.render(graphics, 61 - shift, 58);
        AllGuiTextures.JEI_LONG_ARROW.render(graphics, 52 - shift, SLOT_Y + 4);
        picture(recipe).draw(graphics, WIDTH / 2 - 11 - shift, 59);

        SceneCategory.drawCaption(graphics, caption(recipe), WIDTH, HEIGHT);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<T> recipe, IRecipeSlotsView slots, double mouseX,
            double mouseY) {
        // Anywhere but on the slots.
        int shift = shift(recipe.value());
        if (mouseX >= 52 - shift && mouseX < 124 - shift && mouseY >= 0 && mouseY < SLOT_Y + 16) {
            help(recipe.value()).forEach(tooltip::add);
            tooltip.add(outcome(recipe.value()));
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe." + key, args);
    }

    public static final class Beacon extends TransformationCategory<BeaconTransformationRecipe> {
        private final AnimatedKinetics picture = new AnimatedBeacon();

        public Beacon(Info<BeaconTransformationRecipe> info) {
            super(info);
        }

        @Override
        protected AnimatedKinetics picture(BeaconTransformationRecipe recipe) {
            return picture;
        }

        @Override
        protected Component caption(BeaconTransformationRecipe recipe) {
            return text("beacon_transformation.pass");
        }

        @Override
        protected List<Component> help(BeaconTransformationRecipe recipe) {
            return List.of(text("beacon_transformation.how"));
        }
    }

    public static final class Void extends TransformationCategory<VoidTransformationRecipe> {
        private final AnimatedKinetics end = new AnimatedVoid(Blocks.END_STONE);
        private final AnimatedKinetics bedrock = new AnimatedVoid(Blocks.BEDROCK);

        public Void(Info<VoidTransformationRecipe> info) {
            super(info);
        }

        private static ResourceKey<Level> dimension(VoidTransformationRecipe recipe) {
            return SceneCategory.cycle(recipe.dimensions());
        }

        @Override
        protected AnimatedKinetics picture(VoidTransformationRecipe recipe) {
            return dimension(recipe) == Level.OVERWORLD || dimension(recipe) == Level.NETHER ? bedrock : end;
        }

        @Override
        protected Component caption(VoidTransformationRecipe recipe) {
            return text("void_transformation.fall",
                    ConditionsDecorator.name("dimension", dimension(recipe).location()));
        }

        @Override
        protected List<Component> help(VoidTransformationRecipe recipe) {
            return List.of(text("void_transformation.how"));
        }

        @Override
        protected Component outcome(VoidTransformationRecipe recipe) {
            return text("void_transformation.returns");
        }
    }

    public static final class Lunar extends TransformationCategory<LunarTransformationRecipe> {
        public Lunar(Info<LunarTransformationRecipe> info) {
            super(info);
        }

        @Override
        protected AnimatedKinetics picture(LunarTransformationRecipe recipe) {
            return new AnimatedMoon(SceneCategory.cycle(recipe.phases()));
        }

        @Override
        protected Component caption(LunarTransformationRecipe recipe) {
            return text("lunar_transformation.leave", SceneCategory.cycle(recipe.phases()).getName(),
                    StringUtil.formatTickDuration(recipe.time(), 20));
        }

        @Override
        protected List<Component> help(LunarTransformationRecipe recipe) {
            List<Component> lines = new ArrayList<>();
            lines.add(text("lunar_transformation.how"));
            lines.addAll(list(recipe.phases()));
            return lines;
        }

        /** Nothing if there is only one, which is in the caption. */
        static List<Component> list(List<MoonPhase> phases) {
            List<Component> lines = new ArrayList<>();
            if (phases.size() > 1) {
                lines.add(text("lunar_transformation.phases"));
                for (MoonPhase phase : phases)
                    lines.add(Component.literal("- ").append(phase.getName()));
            }
            return lines;
        }
    }

    public static final class Solar extends TransformationCategory<SolarTransformationRecipe> {
        private final AnimatedKinetics picture = new AnimatedSun();

        public Solar(Info<SolarTransformationRecipe> info) {
            super(info);
        }

        @Override
        protected AnimatedKinetics picture(SolarTransformationRecipe recipe) {
            return picture;
        }

        /** As on a clock: the day starts at 6 in the morning. */
        private static String clock(int time) {
            int minutes = (time * 60 / 1000 + 6 * 60) % (24 * 60);
            return String.format(Locale.ROOT, "%d:%02d", minutes / 60, minutes % 60);
        }

        @Override
        protected Component caption(SolarTransformationRecipe recipe) {
            String duration = StringUtil.formatTickDuration(recipe.time(), 20);
            String from = clock(recipe.minTime().orElse(0));
            String to = clock(recipe.maxTime().orElse(0));
            if (recipe.minTime().isPresent() && recipe.maxTime().isPresent())
                return text("solar_transformation.between", duration, from, to);
            if (recipe.minTime().isPresent())
                return text("solar_transformation.after", duration, from);
            return recipe.maxTime().isPresent() ? text("solar_transformation.before", duration, to)
                    : text("solar_transformation.leave", duration);
        }

        @Override
        protected List<Component> help(SolarTransformationRecipe recipe) {
            return List.of(text("solar_transformation.how"), text("solar_transformation.progress"));
        }
    }

    public static final class Dripstone extends TransformationCategory<DripstoneTransformationRecipe> {
        public Dripstone(Info<DripstoneTransformationRecipe> info) {
            super(info);
        }

        private static Fluid shown(DripstoneTransformationRecipe recipe) {
            List<Fluid> fluids = recipe.fluids().still().toList();
            return fluids.isEmpty() ? Fluids.WATER : SceneCategory.cycle(fluids);
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, DripstoneTransformationRecipe recipe,
                IFocusGroup focuses) {
            super.setRecipe(builder, recipe, focuses);
            var fluids = builder.addInvisibleIngredients(RecipeIngredientRole.CATALYST);
            recipe.fluids().still().forEach(fluid -> fluids.addFluidStack(fluid));
        }

        @Override
        protected AnimatedKinetics picture(DripstoneTransformationRecipe recipe) {
            return new AnimatedDripstone(shown(recipe));
        }

        @Override
        protected Component caption(DripstoneTransformationRecipe recipe) {
            return text("dripstone_transformation.leave",
                    new FluidStack(shown(recipe), FluidType.BUCKET_VOLUME).getHoverName(),
                    StringUtil.formatTickDuration(recipe.time(), 20));
        }

        @Override
        protected List<Component> help(DripstoneTransformationRecipe recipe) {
            return List.of(text("dripstone_transformation.how"));
        }

        @Override
        protected Component outcome(DripstoneTransformationRecipe recipe) {
            return text("dripstone_transformation.stays");
        }
    }

    public static final class PassThrough extends TransformationCategory<PassThroughRecipe> {
        /** How long each block is shown if there are several. */
        private static final int CYCLE_TICKS = 40;
        /** How many blocks the tooltip lists. Tags can have a lot. */
        private static final int MAX_LISTED = 8;
        private static final ResourceLocation AETHER_PORTAL =
                ResourceLocation.fromNamespaceAndPath("aether", "aether_portal");

        /** What an upright portal is made with. */
        private record PortalFrame(Block block, Item activator) {}

        private final AnimatedKinetics endPortal = new AnimatedEndPortal();

        public PassThrough(Info<PassThroughRecipe> info) {
            super(info);
        }

        /** The one to show now. Tags can turn out to be empty. */
        static Block shown(HolderSet<Block> blocks) {
            int size = blocks.size();
            return size == 0 ? Blocks.AIR
                    : blocks.get(AnimationTickHolder.getTicks() / CYCLE_TICKS % size).value();
        }

        /** Null for anything but upright portals. */
        @Nullable
        private static PortalFrame frame(Block portal) {
            if (portal == Blocks.NETHER_PORTAL)
                return new PortalFrame(Blocks.OBSIDIAN, Items.FLINT_AND_STEEL);
            return BuiltInRegistries.BLOCK.getKey(portal).equals(AETHER_PORTAL)
                    ? new PortalFrame(Blocks.GLOWSTONE, Items.WATER_BUCKET) : null;
        }

        @Override
        protected void setRecipe(IRecipeLayoutBuilder builder, PassThroughRecipe recipe, IFocusGroup focuses) {
            super.setRecipe(builder, recipe, focuses);
            addBlocks(builder, recipe.blocks());
        }

        /** The blocks are in the picture, but looking them up leads here. */
        static void addBlocks(IRecipeLayoutBuilder builder, HolderSet<Block> set) {
            var blocks = builder.addInvisibleIngredients(RecipeIngredientRole.CATALYST);
            set.forEach(block -> {
                PortalFrame frame = frame(block.value());
                if (frame != null)
                    blocks.addItemLike(frame.block()).addItemLike(frame.activator());
                else if (block.value() == Blocks.END_PORTAL)
                    blocks.addItemLike(Blocks.END_PORTAL_FRAME);
                else if (block.value().asItem() != Items.AIR)
                    blocks.addItemLike(block.value());
            });
        }

        @Override
        protected AnimatedKinetics picture(PassThroughRecipe recipe) {
            return picture(recipe.blocks(), endPortal);
        }

        static AnimatedKinetics picture(HolderSet<Block> blocks, AnimatedKinetics endPortal) {
            Block block = shown(blocks);
            PortalFrame frame = frame(block);
            if (frame != null)
                return new AnimatedPortal(frame.block(), block);
            return block == Blocks.END_PORTAL ? endPortal : new AnimatedBlock(block.defaultBlockState());
        }

        @Override
        protected Component caption(PassThroughRecipe recipe) {
            return text("pass_through_transformation.pass", shown(recipe.blocks()).getName());
        }

        @Override
        protected List<Component> help(PassThroughRecipe recipe) {
            List<Component> lines = new ArrayList<>();
            lines.add(text("pass_through_transformation.how"));
            lines.addAll(list(recipe.blocks()));
            return lines;
        }

        /** Nothing if there is only one, which is in the caption. */
        static List<Component> list(HolderSet<Block> blocks) {
            List<Component> lines = new ArrayList<>();
            if (blocks.size() > 1) {
                lines.add(text("pass_through_transformation.blocks"));
                blocks.stream().limit(MAX_LISTED)
                        .forEach(block -> lines.add(Component.literal("- ").append(block.value().getName())));
                if (blocks.size() > MAX_LISTED)
                    lines.add(text("pass_through_transformation.more", blocks.size() - MAX_LISTED));
            }
            return lines;
        }
    }
}
