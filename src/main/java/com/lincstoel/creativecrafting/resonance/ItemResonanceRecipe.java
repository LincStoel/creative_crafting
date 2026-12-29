package com.lincstoel.creativecrafting.resonance;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.compat.jei.AssemblyResonance;
import com.lincstoel.creativecrafting.recipe.CombiningRecipe;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.ItemsInput;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;

/** For items close to something that makes a {@link Tone}. Can be a step of sequenced assemblies. */
public final class ItemResonanceRecipe extends CombiningRecipe implements IAssemblyRecipe {
    static final Comparator<RecipeHolder<ItemResonanceRecipe>> ORDER =
            order(Comparator.comparing(ItemResonanceRecipe::tone, Tone.ORDER));

    private final Tone tone;

    public ItemResonanceRecipe(ProcessingRecipeParams params, Tone tone) {
        super(AllCreativeCraftingRecipes.ITEM_RESONANCE, params);
        this.tone = tone;
    }

    /** The recipes that this sound can do, in the order to try them. */
    static List<ItemResonanceRecipe> forSound(BlockState source, OptionalInt note, Level level, BlockPos pos) {
        return level.getRecipeManager()
                .getAllRecipesFor(AllCreativeCraftingRecipes.ITEM_RESONANCE.<ItemsInput, ItemResonanceRecipe>getType())
                .stream()
                .filter(recipe -> recipe.value().tone().matches(source, note)
                        && Conditions.areMet(recipe.value(), level, pos))
                .sorted(ORDER)
                .map(RecipeHolder::value)
                .toList();
    }

    public Tone tone() {
        return tone;
    }

    @Override
    public Component getDescriptionForAssembly() {
        return tone.description();
    }

    @Override
    public void addRequiredMachines(Set<ItemLike> machines) {
        machines.addAll(tone.blocksOrExamples());
    }

    @Override
    public void addAssemblyIngredients(List<Ingredient> list) {
        list.addAll(otherIngredients());
    }

    /** Only called with JEI. */
    @Override
    public Supplier<Supplier<SequencedAssemblySubCategory>> getJEISubCategory() {
        return () -> AssemblyResonance::new;
    }

    /** Public, for that. */
    @Override
    public List<Ingredient> otherIngredients() {
        return super.otherIngredients();
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (tone.isEmptyList())
            errors.add("Recipe has an empty list of sources.");
        return errors;
    }

    public static final class Serializer implements RecipeSerializer<ItemResonanceRecipe> {
        private static final MapCodec<ItemResonanceRecipe> CODEC =
                RecordCodecBuilder.<ItemResonanceRecipe>mapCodec(instance -> instance.group(
                        ConditionalParams.CODEC.forGetter(ProcessingRecipe::getParams),
                        Tone.CODEC.forGetter(ItemResonanceRecipe::tone)
                ).apply(instance, ItemResonanceRecipe::new)
        ).validate(CombiningRecipe::validated);
        private static final StreamCodec<RegistryFriendlyByteBuf, ItemResonanceRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ConditionalParams.STREAM_CODEC, ProcessingRecipe::getParams,
                        Tone.STREAM_CODEC, ItemResonanceRecipe::tone,
                        ItemResonanceRecipe::new);

        @Override
        public MapCodec<ItemResonanceRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ItemResonanceRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
