package com.lincstoel.creativecrafting.explosion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;

import java.util.List;
import java.util.Optional;

/**
 * What has to explode for a recipe, as the optional {@code source}: an entity id, a tag or a list of ids. Anything if it
 * is left out, including beds and respawn anchors, which aren't entities.
 */
public record ExplosionSource(Optional<HolderSet<EntityType<?>>> listed) {
    public static final MapCodec<ExplosionSource> CODEC = RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE)
            .optionalFieldOf("source").xmap(ExplosionSource::new, ExplosionSource::listed);
    /** Sends what is in a tag rather than its name, so that clients don't depend on having the tag. */
    public static final StreamCodec<RegistryFriendlyByteBuf, ExplosionSource> STREAM_CODEC =
            ByteBufCodecs.optional(ByteBufCodecs.holderRegistry(Registries.ENTITY_TYPE).apply(ByteBufCodecs.list()))
                    .map(types -> new ExplosionSource(types.map(HolderSet::direct)),
                            source -> source.listed.map(types -> types.stream().toList()));

    public boolean isAny() {
        return listed.isEmpty();
    }

    /** Also matches whatever shot the projectile that exploded, such as a ghast. */
    public boolean matches(Explosion explosion) {
        if (isAny())
            return true;
        Entity entity = explosion.getDirectSourceEntity();
        return contains(entity) || entity instanceof Projectile projectile && contains(projectile.getOwner());
    }

    private boolean contains(Entity entity) {
        return entity != null && listed.orElseThrow().contains(entity.getType().builtInRegistryHolder());
    }

    /** Empty if it is any. */
    public List<EntityType<?>> types() {
        return listed.map(types -> types.stream().<EntityType<?>>map(Holder::value).toList()).orElse(List.of());
    }

    boolean isEmptyList() {
        return listed.flatMap(types -> types.unwrap().right()).map(List::isEmpty).orElse(false);
    }
}
