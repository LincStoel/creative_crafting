package com.lincstoel.creativecrafting.mixin;

import com.lincstoel.creativecrafting.transformation.ItemTransformation;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.content.logistics.depot.EntityLauncher;
import net.createmod.catnip.data.IntAttached;
import net.createmod.catnip.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Items that weighted ejectors launch only become entities where they land, so what transforms them on the way is found here. */
@Mixin(EjectorBlockEntity.class)
abstract class EjectorBlockEntityMixin {
    @Shadow
    List<IntAttached<ItemStack>> launchedItems;
    @Shadow
    EntityLauncher launcher;
    @Shadow
    Pair<Vec3, BlockPos> earlyTarget;
    @Shadow
    float earlyTargetTime;
    @Shadow
    ItemStack trackedItem;

    @Shadow
    protected abstract Direction getFacing();

    @Shadow
    protected abstract boolean scanTrajectoryForObstacles(int time);

    /** Like getLaunchedItemLocation(), but that is up to a block off millions of blocks out, as it adds up floats. */
    @Unique
    private Vec3 creative_crafting$locationAfter(float time) {
        BlockPos pos = ((EjectorBlockEntity) (Object) this).getBlockPos();
        return launcher.getGlobalPos(time, getFacing().getOpposite(), BlockPos.ZERO).add(Vec3.atLowerCornerOf(pos));
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void creative_crafting$transformInFlight(CallbackInfo ci) {
        EjectorBlockEntity ejector = (EjectorBlockEntity) (Object) this;
        if (launchedItems.isEmpty() || !(ejector.getLevel() instanceof ServerLevel level))
            return;
        // As in tick(), which only does this later. It updates the early target, so that nothing is transformed behind walls.
        for (IntAttached<ItemStack> launched : launchedItems) {
            if (launched.getSecond() == trackedItem)
                scanTrajectoryForObstacles(launched.getFirst());
        }
        float totalTime = Math.max(3, (float) launcher.getTotalFlyingTicks());
        float maxTime = earlyTarget != null ? Math.min(earlyTargetTime, totalTime) : totalTime;
        boolean changed = launchedItems.removeIf(launched -> {
            int time = launched.getFirst();
            // Still inside of the ejector.
            if (time < 1)
                return false;
            ItemStack stack = launched.getSecond();
            if (!ItemTransformation.transform(level, stack, creative_crafting$locationAfter(Math.min(time, maxTime)),
                    creative_crafting$locationAfter(Math.min(time + 1, maxTime)),
                    launcher.getGlobalVelocity(time, getFacing().getOpposite(), BlockPos.ZERO), null))
                return false;
            if (stack == trackedItem)
                trackedItem = null;
            return true;
        });
        // Clients fly their own copies.
        if (changed)
            ejector.sendData();
    }
}
