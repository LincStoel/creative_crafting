package com.lincstoel.creativecrafting.spraying;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.client.FluidColors;
import com.lincstoel.creativecrafting.fluid.RecipeFluids;
import com.lincstoel.creativecrafting.recipe.FanPlace;
import com.simibubi.create.AllParticleTypes;
import com.simibubi.create.content.fluids.particle.FluidParticleData;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.createmod.catnip.theme.Color;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** What fans do to items when they blow through one fluid. Like Create's splashing, in the colors of the fluid. */
public final class SprayingType implements FanProcessingType {
    /** Below all of Create's types, so that those win in fluids that are catalysts for both. */
    private static final int PRIORITY = 50;

    private final Fluid fluid;

    SprayingType(Fluid still) {
        this.fluid = still;
    }

    /** Only where it can do something, so that air keeps its last effect in fluids without recipes. */
    @Override
    public boolean isValidAt(Level level, BlockPos pos) {
        Fluid there = level.getFluidState(pos).getType();
        return there.isSame(fluid) && RecipeFluids.still(there) == fluid
                && SprayingRecipe.isUsed(fluid, level);
    }

    @Override
    public int getPriority() {
        return PRIORITY;
    }

    @Override
    public boolean canProcess(ItemStack stack, Level level) {
        return SprayingRecipe.find(stack, fluid, level).isPresent();
    }

    @Override
    @Nullable
    public List<ItemStack> process(ItemStack stack, Level level) {
        return SprayingRecipe.find(stack, fluid, level)
                .filter(recipe -> FanPlace.allows(level, this, AllCreativeCraftingRecipes.SPRAYING, recipe.value(),
                        stack))
                .map(recipe -> RecipeApplier.applyRecipeOn(level, stack, recipe.value(), true))
                .orElse(null);
    }

    /** Only called on clients, as is {@link #morphAirFlow}. */
    @Override
    public void spawnProcessingParticles(Level level, Vec3 pos) {
        RandomSource random = level.random;
        if (random.nextInt(8) != 0)
            return;
        var dust = new DustParticleOptions(new Color(FluidColors.dark(fluid)).asVectorF(), 1);
        for (ParticleOptions particle : List.of(dust, droplet())) {
            level.addParticle(particle, pos.x + (random.nextFloat() - .5f) * .5f, pos.y + .5,
                    pos.z + (random.nextFloat() - .5f) * .5f, 0, .125, 0);
        }
    }

    @Override
    public void morphAirFlow(AirFlowParticleAccess particle, RandomSource random) {
        particle.setColor(Color.mixColors(FluidColors.light(fluid), FluidColors.dark(fluid), random.nextFloat()));
        particle.setAlpha(1);
        if (random.nextFloat() < 1 / 32f)
            particle.spawnExtraParticle(droplet(), .125f);
    }

    /** Textured and tinted like the fluid. */
    private ParticleOptions droplet() {
        return new FluidParticleData(AllParticleTypes.FLUID_PARTICLE.get(), new FluidStack(fluid, FluidType.BUCKET_VOLUME));
    }

    @Override
    public void affectEntity(Entity entity, Level level) {
        if (level.isClientSide || !entity.isOnFire() || !fluid.getFluidType().canExtinguish(entity))
            return;
        entity.clearFire();
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.NEUTRAL, .7f,
                1.6f + (level.random.nextFloat() - level.random.nextFloat()) * .4f);
    }
}
