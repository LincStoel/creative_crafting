package com.lincstoel.creativecrafting.spraying;

import com.google.common.base.Joiner;
import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.compat.jei.AssemblyFan;
import com.lincstoel.creativecrafting.fluid.RecipeFluids;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.FanPlace;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Written like Create's splashing recipes, plus the {@code fluid} the fan has to blow through: an id, tag or list. Can be
 * a step of sequenced assemblies.
 */
public final class SprayingRecipe extends StandardProcessingRecipe<SprayingInput> implements IAssemblyRecipe {
    private final RecipeFluids fluids;

    public SprayingRecipe(ProcessingRecipeParams params, RecipeFluids fluids) {
        super(AllCreativeCraftingRecipes.SPRAYING, params);
        this.fluids = fluids;
    }

    /** One that works where a fan is blowing now, see {@link FanPlace}. */
    public static Optional<RecipeHolder<SprayingRecipe>> find(ItemStack stack, Fluid fluid, Level level) {
        if (!CreativeCraftingConfig.SPRAYING.allows(stack.getItemHolder()))
            return Optional.empty();
        var type = AllCreativeCraftingRecipes.SPRAYING.<SprayingInput, SprayingRecipe>getType();
        var input = new SprayingInput(stack, fluid);
        Predicate<RecipeHolder<SprayingRecipe>> works =
                recipe -> Conditions.areMet(recipe.value(), level, FanPlace.currentPos());
        Optional<RecipeHolder<SprayingRecipe>> step =
                SequencedAssemblyRecipe.getRecipe(level, input, type, SprayingRecipe.class,
                        recipe -> recipe.value().matches(input, level) && works.test(recipe));
        return step.isPresent() ? step : level.getRecipeManager().getRecipesFor(type, input, level).stream()
                .filter(works).min(Conditions.order());
    }

    /** Whether there is anything to do with the fluid, on its own or as a step of a sequenced assembly. */
    static boolean isUsed(Fluid still, Level level) {
        if (!CreativeCraftingConfig.SPRAYING.isEnabled())
            return false;
        return all(level).stream().anyMatch(recipe -> recipe.value().uses(still))
                || level.getRecipeManager().getAllRecipesFor(
                        AllRecipeTypes.SEQUENCED_ASSEMBLY.<RecipeWrapper, SequencedAssemblyRecipe>getType()).stream()
                .flatMap(assembly -> assembly.value().getSequence().stream())
                .anyMatch(step -> step.getRecipe() instanceof SprayingRecipe recipe && recipe.uses(still));
    }

    /** Without steps of sequenced assemblies. None if spraying is off. */
    public static List<RecipeHolder<SprayingRecipe>> all(Level level) {
        if (!CreativeCraftingConfig.SPRAYING.isEnabled())
            return List.of();
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.SPRAYING.<SprayingInput, SprayingRecipe>getType());
    }

    /** The still forms of the fluids it works with. */
    public Stream<Fluid> fluids() {
        return fluids.still();
    }

    public boolean uses(Fluid still) {
        return fluids.contains(still);
    }

    @Override
    public boolean matches(SprayingInput input, Level level) {
        return !input.isEmpty() && ingredients.getFirst().test(input.item()) && uses(input.fluid());
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (ingredients.isEmpty())
            errors.add("Recipe has no item input.");
        if (fluids.isEmptyList())
            errors.add("Recipe has no fluid.");
        for (Holder<Fluid> holder : fluids.known()) {
            Fluid fluid = RecipeFluids.still(holder.value());
            if (fluid == Fluids.WATER)
                errors.add("Fans already wash with water. Use a create:splashing recipe instead.");
            else if (fluid == Fluids.LAVA)
                errors.add("Fans already smelt with lava. Use a minecraft:smelting or minecraft:blasting recipe instead.");
            else if (!RecipeFluids.canBePlaced(fluid))
                errors.add("Fans can't blow through " + holder.getRegisteredName() + ", as it can't be placed in the world.");
        }
        return errors;
    }

    @Override
    public Component getDescriptionForAssembly() {
        Component fluid = fluids().findFirst()
                .map(still -> new FluidStack(still, FluidType.BUCKET_VOLUME).getHoverName()).orElse(Component.empty());
        return Component.translatable(CreativeCrafting.MOD_ID + ".recipe.assembly.spraying", fluid);
    }

    @Override
    public void addRequiredMachines(Set<ItemLike> machines) {
        machines.add(AllBlocks.ENCASED_FAN.get());
    }

    @Override
    public void addAssemblyIngredients(List<Ingredient> ingredients) {}

    /** Only called with JEI. */
    @Override
    public Supplier<Supplier<SequencedAssemblySubCategory>> getJEISubCategory() {
        return () -> AssemblyFan.Spraying::new;
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return 12;
    }

    public static final class Serializer implements RecipeSerializer<SprayingRecipe> {
        private static final MapCodec<SprayingRecipe> CODEC = RecordCodecBuilder.<SprayingRecipe>mapCodec(
                instance -> instance.group(
                        ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                        RecipeFluids.CODEC.fieldOf("fluid").forGetter(recipe -> recipe.fluids)
                ).apply(instance, SprayingRecipe::new)
        ).validate(recipe -> {
            List<String> errors = recipe.validate();
            return errors.isEmpty() ? DataResult.success(recipe)
                    : DataResult.error(() -> "SprayingRecipe failed validation:\n" + Joiner.on('\n').join(errors));
        });
        private static final StreamCodec<RegistryFriendlyByteBuf, SprayingRecipe> STREAM_CODEC = StreamCodec.composite(
                ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                RecipeFluids.STREAM_CODEC, recipe -> recipe.fluids,
                SprayingRecipe::new);

        @Override
        public MapCodec<SprayingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SprayingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
