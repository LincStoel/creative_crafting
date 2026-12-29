package com.lincstoel.creativecrafting.gametest;

import com.google.gson.JsonParser;
import com.lincstoel.creativecrafting.event.TransformationEvent;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** What the tests for things that happen to items and mobs have in common. */
final class InWorld {
    private InWorld() {}

    static void floor(GameTestHelper helper) {
        BlockPos.betweenClosed(0, 0, 0, 8, 0, 4).forEach(pos -> helper.setBlock(pos, Blocks.OBSIDIAN));
    }

    static ItemEntity addItem(GameTestHelper helper, BlockPos at, Item item, int count) {
        Vec3 pos = helper.absolutePos(at).getBottomCenter();
        ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, new ItemStack(item, count), 0, 0, 0);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    static void assertItems(GameTestHelper helper, Item item, int count) {
        List<ItemStack> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().expandTowards(0, 20, 0))
                .stream().filter(ItemEntity::isAlive).map(ItemEntity::getItem).toList();
        int found = items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(found == count, "got " + items + " instead of " + count + " " + item);
    }

    /** The only one of its type. */
    static <E extends Entity> E only(GameTestHelper helper, EntityType<E> type) {
        List<E> found = helper.getLevel().getEntities(type, helper.getBounds().expandTowards(0, 20, 0), Entity::isAlive)
                .stream().<E>map(entity -> entity).toList();
        helper.assertTrue(found.size() == 1, "got " + found + " instead of one " + type);
        return found.getFirst();
    }

    /** Cancels what fits within the bounds of the test. Returns the times at which that happened, which grows. */
    static List<Long> cancel(GameTestHelper helper, Predicate<TransformationEvent> which) {
        List<Long> times = new ArrayList<>();
        Consumer<TransformationEvent> listener = event -> {
            if (event.getLevel() != helper.getLevel() || !helper.getBounds().inflate(1).contains(event.getPosition())
                    || !which.test(event))
                return;
            times.add(helper.getLevel().getGameTime());
            event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(TransformationEvent.class, listener);
        return times;
    }

    /** Whether the times are a second or more apart. */
    static void assertRests(GameTestHelper helper, List<Long> times, int atLeast) {
        helper.assertTrue(times.size() >= atLeast, "only asked at " + times);
        for (int i = 1; i < times.size(); i++)
            helper.assertTrue(times.get(i) - times.get(i - 1) >= TransformationEvent.DECLINED_TICKS,
                    "asked too often, at " + times);
    }

    static void assertInvalid(GameTestHelper helper, String json, String what) {
        helper.assertTrue(Recipe.CODEC.parse(helper.getLevel().registryAccess()
                .createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(quoted(json))).isError(),
                what + " was accepted");
    }

    /** Whether clients get the recipe as it is. */
    static void assertSurvivesNetwork(GameTestHelper helper, String json) {
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        Recipe<?> recipe = Recipe.CODEC.parse(ops, JsonParser.parseString(quoted(json))).getOrThrow();
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        Recipe.STREAM_CODEC.encode(buffer, recipe);
        Recipe<?> received = Recipe.STREAM_CODEC.decode(buffer);
        // Tags arrive as lists, so those are compared by what is sent for them.
        var again = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        Recipe.STREAM_CODEC.encode(again, received);
        helper.assertTrue(buffer.readableBytes() == 0 && buffer.readerIndex(0).equals(again), "garbled " + json);
    }

    private static String quoted(String json) {
        return "{" + json.replace('\'', '"') + "}";
    }
}
