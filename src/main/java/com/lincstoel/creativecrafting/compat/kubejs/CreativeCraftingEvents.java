package com.lincstoel.creativecrafting.compat.kubejs;

import com.lincstoel.creativecrafting.CreativeCrafting;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventTargetType;
import dev.latvian.mods.kubejs.event.TargetedEventHandler;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** The events for scripts. */
interface CreativeCraftingEvents {
    EventGroup GROUP = EventGroup.of("CreativeCraftingEvents");

    /** Recipe types, for which the mod's namespace can be left out. */
    EventTargetType<ResourceLocation> RECIPE_TYPE = EventTargetType.create(ResourceLocation.class)
            .transformer(CreativeCraftingEvents::toId)
            .validator(id -> id instanceof ResourceLocation type && BuiltInRegistries.RECIPE_TYPE.containsKey(type))
            .describeType(TypeInfo.of(ResourceLocation.class));

    TargetedEventHandler<ResourceLocation> TRANSFORM = GROUP.server("transform", () -> TransformationKubeEvent.class)
            .hasResult()
            .supportsTarget(RECIPE_TYPE);

    @Nullable
    private static Object toId(@Nullable Object target) {
        if (target == null || target instanceof ResourceLocation)
            return target;
        String id = target.toString();
        return id.contains(":") ? ResourceLocation.tryParse(id) : CreativeCrafting.rl(id);
    }
}
