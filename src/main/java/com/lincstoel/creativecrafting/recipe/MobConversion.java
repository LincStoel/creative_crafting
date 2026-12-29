package com.lincstoel.creativecrafting.recipe;

import com.lincstoel.creativecrafting.mixin.LivingEntityAccessor;
import com.lincstoel.creativecrafting.mixin.MobAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Turns a mob into items, or into another one that is still the same to whoever it belongs to. {@link Mob#convertTo} only keeps the
 * basics, and doesn't equip the new one.
 */
public final class MobConversion {
    private MobConversion() {}

    /**
     * Returns null, and leaves the mob alone, if it can't be converted or another mod is against it. {@code prepare} gets
     * the new mob, and what the old one drops before that is added to the world.
     */
    @Nullable
    @SuppressWarnings("unchecked")
    public static Mob convert(ServerLevel level, Mob mob, EntityType<?> type, Consumer<Entity> prepare) {
        // Only for the event, which wants to know. It turns out below if that isn't true.
        var living = (EntityType<? extends LivingEntity>) type;
        if (mob.isRemoved() || !EventHooks.canLivingConvert(mob, living, timer -> {}))
            return null;
        if (!(type.create(level) instanceof Mob result))
            return null;

        result.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
        // Skeletons get their bows here, for example. Without a group, zombies could turn into babies on chickens.
        SpawnGroupData group = result instanceof Zombie ? new Zombie.ZombieGroupData(mob.isBaby(), false) : null;
        EventHooks.finalizeMobSpawn(result, level, level.getCurrentDifficultyAt(mob.blockPosition()),
                MobSpawnType.CONVERSION, group);
        // Riders that some get, which aren't in the world yet.
        List.copyOf(result.getPassengers()).forEach(Entity::stopRiding);

        copyState(mob, result);
        copyOwner(mob, result);
        // Other mods can prevent this, so nothing is taken from the old one before.
        if (!level.addFreshEntity(result))
            return null;
        prepare.accept(result);
        List<ItemEntity> dropped = new ArrayList<>();
        mob.captureDrops(dropped);
        moveItems(mob, result);
        moveConnections(level, mob, result);
        mob.captureDrops(null);
        EventHooks.onLivingConvert(mob, result);
        mob.discard();
        addAll(level, dropped, prepare);
        return result;
    }

    /** Leaves only items: {@code results}, and what the mob had that isn't its own. */
    static void breakDown(ServerLevel level, Mob mob, List<ItemStack> results, Consumer<Entity> prepare) {
        List<ItemEntity> belongings = new ArrayList<>();
        mob.captureDrops(belongings);
        ((LivingEntityAccessor) mob).creative_crafting$dropEquipment();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            // The ones that always drop, which it has picked up or been given.
            if (((MobAccessor) mob).creative_crafting$getEquipmentDropChance(slot) > 1)
                mob.spawnAtLocation(mob.getItemBySlot(slot).copyAndClear());
        }
        mob.dropLeash(true, true);
        mob.captureDrops(null);

        Vec3 middle = mob.getBoundingBox().getCenter();
        mob.stopRiding();
        mob.ejectPassengers();
        releaseBlocks(mob);
        mob.discard();
        addAll(level, belongings, prepare);
        for (ItemStack result : results)
            ItemCombining.drop(level, middle, result, prepare::accept);
    }

    private static void addAll(ServerLevel level, List<ItemEntity> items, Consumer<Entity> prepare) {
        for (ItemEntity item : items) {
            prepare.accept(item);
            level.addFreshEntity(item);
        }
    }

    /** Others could never use the bed and workstation of a villager otherwise. */
    private static void releaseBlocks(Mob mob) {
        if (!(mob instanceof Villager villager))
            return;
        for (var memory : List.of(MemoryModuleType.HOME, MemoryModuleType.JOB_SITE,
                MemoryModuleType.POTENTIAL_JOB_SITE, MemoryModuleType.MEETING_POINT))
            villager.releasePoi(memory);
    }

    private static void copyState(Mob mob, Mob result) {
        result.setYHeadRot(mob.getYHeadRot());
        result.setYBodyRot(mob.yBodyRot);
        result.setDeltaMovement(mob.getDeltaMovement());
        result.fallDistance = mob.fallDistance;
        result.setBaby(mob.isBaby());
        if (mob instanceof AgeableMob ageable && result instanceof AgeableMob resultAgeable)
            resultAgeable.setAge(ageable.getAge());
        if (mob instanceof Slime slime && result instanceof Slime resultSlime)
            resultSlime.setSize(slime.getSize(), true);
        if (mob instanceof VillagerDataHolder villager && result instanceof VillagerDataHolder resultVillager)
            resultVillager.setVillagerData(villager.getVillagerData());

        if (mob.hasCustomName()) {
            result.setCustomName(mob.getCustomName());
            result.setCustomNameVisible(mob.isCustomNameVisible());
        }
        if (mob.isPersistenceRequired())
            result.setPersistenceRequired();
        result.setNoAi(mob.isNoAi());
        result.setSilent(mob.isSilent());
        result.setInvulnerable(mob.isInvulnerable());
        result.setNoGravity(result.isNoGravity() || mob.isNoGravity());
        mob.getTags().forEach(result::addTag);

        for (MobEffectInstance effect : mob.getActiveEffects())
            result.addEffect(new MobEffectInstance(effect));
        // The same part of it.
        result.setHealth(result.getMaxHealth() * mob.getHealth() / mob.getMaxHealth());
    }

    private static void copyOwner(Mob mob, Mob result) {
        boolean tame;
        UUID owner;
        if (mob instanceof TamableAnimal animal) {
            tame = animal.isTame();
            owner = animal.getOwnerUUID();
        } else if (mob instanceof AbstractHorse horse) {
            tame = horse.isTamed();
            owner = horse.getOwnerUUID();
        } else
            return;
        if (!tame)
            return;
        if (result instanceof TamableAnimal animal) {
            // Gives it more health, of which it should still have the same part.
            float health = result.getHealth() / result.getMaxHealth();
            animal.setTame(true, true);
            animal.setOwnerUUID(owner);
            result.setHealth(result.getMaxHealth() * health);
        } else if (result instanceof AbstractHorse horse) {
            horse.setTamed(true);
            horse.setOwnerUUID(owner);
        }
    }

    private static void moveItems(Mob mob, Mob result) {
        // What only some mobs have a place for, such as saddles and what is in the chests of donkeys.
        ((LivingEntityAccessor) mob).creative_crafting$dropEquipment();
        result.setCanPickUpLoot(result.canPickUpLoot() || mob.canPickUpLoot());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = mob.getItemBySlot(slot);
            if (stack.isEmpty())
                continue;
            float chance = ((MobAccessor) mob).creative_crafting$getEquipmentDropChance(slot);
            result.setItemSlot(slot, stack.copyAndClear());
            result.setDropChance(slot, chance);
        }
    }

    private static void moveConnections(ServerLevel level, Mob mob, Mob result) {
        PlayerTeam team = level.getScoreboard().getPlayersTeam(mob.getScoreboardName());
        if (team != null)
            level.getScoreboard().addPlayerToTeam(result.getScoreboardName(), team);

        Entity vehicle = mob.getVehicle();
        List<Entity> passengers = List.copyOf(mob.getPassengers());
        mob.stopRiding();
        if (vehicle != null)
            result.startRiding(vehicle, true);
        for (Entity passenger : passengers) {
            passenger.stopRiding();
            passenger.startRiding(result, true);
        }

        Entity holder = mob.getLeashHolder();
        if (holder != null) {
            boolean moves = result.canHaveALeashAttachedToIt();
            if (moves)
                result.setLeashedTo(holder, true);
            mob.dropLeash(true, !moves);
        }
        releaseBlocks(mob);
    }
}
