package com.lincstoel.creativecrafting.sandblasting;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.FanPlace;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.createmod.catnip.theme.Color;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** What fans do to items when they blow through sand: the same as sandpaper, and what data packs add. */
public final class SandblastingType implements FanProcessingType {
    /** Also the id of the JEI page. */
    public static final ResourceLocation ID = CreativeCrafting.rl("sandblasting");

    /** Below all of Create's types, so that those win in blocks that are catalysts for both. */
    private static final int PRIORITY = 50;
    private static final int LIGHT = 0xE7DBB0;
    private static final int DARK = 0xC9B27C;

    private SandblastingType() {}

    public static void register(RegisterEvent event) {
        event.register(CreateRegistries.FAN_PROCESSING_TYPE, ID, SandblastingType::new);
    }

    /** The ones only for sandblasting, which come first, and all sandpaper recipes but those that only work by hand. */
    public static List<RecipeHolder<StandardProcessingRecipe<SingleRecipeInput>>> recipes(Level level) {
        return Stream.of(AllCreativeCraftingRecipes.SANDBLASTING, AllRecipeTypes.SANDPAPER_POLISHING)
                .flatMap(type -> level.getRecipeManager().getAllRecipesFor(
                        type.<SingleRecipeInput, StandardProcessingRecipe<SingleRecipeInput>>getType()).stream())
                .filter(recipe -> !AllRecipeTypes.shouldIgnoreInAutomation(recipe))
                .toList();
    }

    /** How long it takes instead of the time for everything else that fans do. */
    public static int time(int usual) {
        double multiplier = CreativeCraftingConfig.getOrDefault(CreativeCraftingConfig.SANDBLASTING_TIME);
        return Math.max(1, (int) Math.round(usual * multiplier));
    }

    private static Optional<StandardProcessingRecipe<SingleRecipeInput>> find(ItemStack stack, Level level) {
        if (!CreativeCraftingConfig.SANDBLASTING.allows(stack.getItemHolder()))
            return Optional.empty();
        var input = new SingleRecipeInput(stack);
        BlockPos pos = FanPlace.currentPos();
        Predicate<RecipeHolder<SandblastingRecipe>> works =
                recipe -> recipe.value().matches(input, level) && Conditions.areMet(recipe.value(), level, pos);
        var step = SequencedAssemblyRecipe.getRecipe(level, input,
                AllCreativeCraftingRecipes.SANDBLASTING.<SingleRecipeInput, SandblastingRecipe>getType(),
                SandblastingRecipe.class, works);
        if (step.isPresent())
            return Optional.of(step.get().value());
        return recipes(level).stream().map(RecipeHolder::value).filter(recipe -> recipe.matches(input, level)
                        && Conditions.areMet(recipe, level, pos))
                // Of ones that are equal, the first.
                .min(Comparator.comparing(recipe -> Conditions.of(recipe).isEmpty()
                        ? recipe instanceof SandblastingRecipe ? 1 : 2 : 0));
    }

    @Override
    public boolean isValidAt(Level level, BlockPos pos) {
        return Sands.contains(level.getBlockState(pos));
    }

    @Override
    public int getPriority() {
        return PRIORITY;
    }

    @Override
    public boolean canProcess(ItemStack stack, Level level) {
        return find(stack, level).isPresent();
    }

    @Override
    @Nullable
    public List<ItemStack> process(ItemStack stack, Level level) {
        return find(stack, level)
                .filter(recipe -> FanPlace.allows(level, this, AllCreativeCraftingRecipes.SANDBLASTING, recipe, stack))
                .map(recipe -> RecipeApplier.applyRecipeOn(level, stack, recipe, true)).orElse(null);
    }

    /** Only called on clients, as is {@link #morphAirFlow}. */
    @Override
    public void spawnProcessingParticles(Level level, Vec3 pos) {
        RandomSource random = level.random;
        if (random.nextInt(8) != 0)
            return;
        for (ParticleOptions particle : List.of(new DustParticleOptions(new Color(DARK).asVectorF(), 1), grain())) {
            level.addParticle(particle, pos.x + (random.nextFloat() - .5f) * .5f, pos.y + .5,
                    pos.z + (random.nextFloat() - .5f) * .5f, 0, .125, 0);
        }
    }

    @Override
    public void morphAirFlow(AirFlowParticleAccess particle, RandomSource random) {
        particle.setColor(Color.mixColors(LIGHT, DARK, random.nextFloat()));
        particle.setAlpha(1);
        if (random.nextFloat() < 1 / 16f)
            particle.spawnExtraParticle(grain(), .125f);
    }

    private static ParticleOptions grain() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
    }

    @Override
    public void affectEntity(Entity entity, Level level) {}
}
