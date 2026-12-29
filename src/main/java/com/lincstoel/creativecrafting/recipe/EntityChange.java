package com.lincstoel.creativecrafting.recipe;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Turns an {@code entity}, given as an id, tag or list, into either a {@code result_entity} or the items in
 * {@code results}. Both entities have to be mobs. Can have {@link Conditions}.
 */
public record EntityChange(HolderSet<EntityType<?>> entities, Optional<EntityType<?>> resultEntity,
        List<ProcessingOutput> results, Conditions conditions) {
    private static final int MAX_RESULTS = 9;

    public static final MapCodec<EntityChange> CODEC = RecordCodecBuilder.<EntityChange>mapCodec(instance ->
            instance.group(
                    RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE).fieldOf("entity")
                            .forGetter(EntityChange::entities),
                    BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("result_entity")
                            .forGetter(EntityChange::resultEntity),
                    ProcessingOutput.CODEC_NEW.listOf().optionalFieldOf("results", List.of())
                            .forGetter(EntityChange::results),
                    Conditions.CODEC.forGetter(EntityChange::conditions)
            ).apply(instance, EntityChange::new)
    ).validate(EntityChange::validate);
    public static final StreamCodec<RegistryFriendlyByteBuf, EntityChange> STREAM_CODEC = StreamCodec.composite(
            RecipeSets.streamCodec(Registries.ENTITY_TYPE), EntityChange::entities,
            ByteBufCodecs.optional(ByteBufCodecs.registry(Registries.ENTITY_TYPE)), EntityChange::resultEntity,
            ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), EntityChange::results,
            Conditions.STREAM_CODEC, EntityChange::conditions,
            EntityChange::new);

    private DataResult<EntityChange> validate() {
        if (RecipeSets.isEmptyList(entities))
            return DataResult.error(() -> "Recipe has no entity input.");
        // What is in a tag isn't known yet while recipes are loading.
        for (Holder<EntityType<?>> entity : entities.unwrap().right().orElse(List.of())) {
            if (!isMob(entity.value()))
                return DataResult.error(() -> entity.getRegisteredName() + " isn't a mob.");
        }
        if (resultEntity.isPresent() != results.isEmpty())
            return DataResult.error(() -> "Recipe needs either a result_entity or results.");
        if (resultEntity.isPresent() && !isMob(resultEntity.get()))
            return DataResult.error(() -> "The result_entity " + EntityType.getKey(resultEntity.get())
                    + " isn't a mob.");
        if (results.size() > MAX_RESULTS)
            return DataResult.error(() -> "Recipe has more than " + MAX_RESULTS + " item outputs.");
        return DataResult.success(this);
    }

    /** As far as one can tell without making one. */
    private static boolean isMob(EntityType<?> type) {
        return type != EntityType.PLAYER && type != EntityType.ARMOR_STAND && DefaultAttributes.hasSupplier(type);
    }

    boolean apply(ServerLevel level, Mob mob, Consumer<Entity> prepare) {
        if (resultEntity.isEmpty()) {
            MobConversion.breakDown(level, mob, ItemCombining.roll(results, 1, level.random), prepare);
            return true;
        }
        return MobConversion.convert(level, mob, resultEntity.get(), prepare) != null;
    }
}
