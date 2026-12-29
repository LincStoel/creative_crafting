package com.lincstoel.creativecrafting.pressing;

import com.lincstoel.creativecrafting.AllCreativeCraftingRecipes;
import com.lincstoel.creativecrafting.CreativeCraftingConfig;
import com.lincstoel.creativecrafting.recipe.ConditionalParams;
import com.lincstoel.creativecrafting.recipe.Conditions;
import com.lincstoel.creativecrafting.recipe.RecipeSets;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Written like Create's pressing recipes, plus an optional {@code falling_block}, any anvil by default, and an optional
 * {@code height} that it has to fall, in blocks.
 */
public final class AnvilPressingRecipe extends ProcessingRecipe<SingleRecipeInput, AnvilPressingRecipe.Params> {
    /** In place of a height, for recipes that leave it to the config. */
    private static final int DEFAULT_HEIGHT = 0;
    /** Allows for rounding errors, as distances are summed up over the fall. */
    private static final double TOLERANCE = 1e-3;

    public AnvilPressingRecipe(Params params) {
        super(AllCreativeCraftingRecipes.ANVIL_PRESSING, params);
    }

    /**
     * The recipe for a block that fell this far. If there are several, the one that needs the highest fall, and among
     * those, one that asks for this block, and then one with {@link Conditions}.
     */
    public static Optional<RecipeHolder<AnvilPressingRecipe>> find(ItemStack stack, BlockState block, double fallen,
            Level level, BlockPos pos) {
        if (!CreativeCraftingConfig.ANVIL_PRESSING.allows(stack.getItemHolder()))
            return Optional.empty();
        return level.getRecipeManager()
                .getRecipesFor(AllCreativeCraftingRecipes.ANVIL_PRESSING.<SingleRecipeInput, AnvilPressingRecipe>getType(),
                        new SingleRecipeInput(stack), level)
                .stream()
                .filter(recipe -> block.is(recipe.value().fallingBlocks())
                        && recipe.value().height() <= fallen + TOLERANCE
                        && Conditions.areMet(recipe.value(), level, pos))
                .min(Comparator.<RecipeHolder<AnvilPressingRecipe>>comparingInt(recipe -> -recipe.value().height())
                        .thenComparing(recipe -> recipe.value().params.fallingBlocks.isEmpty())
                        .thenComparing(Conditions.order()));
    }

    public HolderSet<Block> fallingBlocks() {
        return params.fallingBlocks.orElseGet(() -> BuiltInRegistries.BLOCK.getOrCreateTag(BlockTags.ANVIL));
    }

    public int height() {
        return params.height == DEFAULT_HEIGHT
                ? CreativeCraftingConfig.getOrDefault(CreativeCraftingConfig.ANVIL_DEFAULT_HEIGHT) : params.height;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return !input.isEmpty() && ingredients.getFirst().test(input.item());
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (ingredients.isEmpty())
            errors.add("Recipe has no item input.");
        if (params.fallingBlocks.filter(RecipeSets::isEmptyList).isPresent())
            errors.add("Recipe has an empty list of falling blocks.");
        return errors;
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return 2;
    }

    public static final class Params extends ConditionalParams {
        static final MapCodec<Params> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                conditional(Params::new).forGetter(Function.identity()),
                RegistryCodecs.homogeneousList(Registries.BLOCK).optionalFieldOf("falling_block")
                        .forGetter(params -> params.fallingBlocks),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("height").forGetter(params ->
                        params.height == DEFAULT_HEIGHT ? Optional.empty() : Optional.of(params.height))
        ).apply(instance, (params, fallingBlocks, height) -> {
            params.fallingBlocks = fallingBlocks;
            params.height = height.orElse(DEFAULT_HEIGHT);
            return params;
        }));
        static final StreamCodec<RegistryFriendlyByteBuf, Params> STREAM_CODEC = streamCodec(Params::new);

        private static final StreamCodec<RegistryFriendlyByteBuf, Optional<HolderSet<Block>>> BLOCKS_STREAM_CODEC =
                ByteBufCodecs.optional(RecipeSets.streamCodec(Registries.BLOCK));

        /** Empty for any anvil. */
        private Optional<HolderSet<Block>> fallingBlocks = Optional.empty();
        private int height = DEFAULT_HEIGHT;

        @Override
        protected void encode(RegistryFriendlyByteBuf buffer) {
            super.encode(buffer);
            BLOCKS_STREAM_CODEC.encode(buffer, fallingBlocks);
            ByteBufCodecs.VAR_INT.encode(buffer, height);
        }

        @Override
        protected void decode(RegistryFriendlyByteBuf buffer) {
            super.decode(buffer);
            fallingBlocks = BLOCKS_STREAM_CODEC.decode(buffer);
            height = ByteBufCodecs.VAR_INT.decode(buffer);
        }
    }

    public static final class Serializer implements RecipeSerializer<AnvilPressingRecipe> {
        private static final MapCodec<AnvilPressingRecipe> CODEC =
                ProcessingRecipe.codec(AnvilPressingRecipe::new, Params.CODEC);
        private static final StreamCodec<RegistryFriendlyByteBuf, AnvilPressingRecipe> STREAM_CODEC =
                ProcessingRecipe.streamCodec(AnvilPressingRecipe::new, Params.STREAM_CODEC);

        @Override
        public MapCodec<AnvilPressingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AnvilPressingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
