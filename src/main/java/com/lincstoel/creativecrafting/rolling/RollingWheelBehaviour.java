package com.lincstoel.creativecrafting.rolling;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity.CasingType;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Lets a lone crushing wheel sitting on a belt apply mechanical press recipes to items passing under it, while it turns
 * against the belt's pulleys, so that its underside moves along with the belt. Belts find it through
 * {@link com.lincstoel.creativecrafting.mixin.BeltInventoryMixin}.
 * <p>
 * Items are held and pressed just as by a press at the same speed (see {@link PressingBehaviour} and Create's
 * BeltPressingCallbacks): one per cycle, or whole stacks if Create's bulkPressing config is on. All of it happens on
 * the server, as the wheel has no pressing animation for clients to follow.
 * <p>
 * The belt below is encased in andesite if it has no casing yet, and gets the cover that Create gives encased belts with
 * a block on top. It goes back to how it was when the wheel goes.
 */
public final class RollingWheelBehaviour extends BeltProcessingBehaviour {
    private static final int CYCLE = PressingBehaviour.CYCLE;
    private static final String TICKS_KEY = "CreativeCraftingRollingTicks";
    private static final String COVERING_KEY = "CreativeCraftingCoveringBelt";
    private static final String ENCASED_KEY = "CreativeCraftingEncasedBelt";
    private static final int IDLE = -1;

    private final CrushingWheelBlockEntity wheel;
    /** Progress through the current cycle, whose item is pressed at the halfway point, or {@link #IDLE}. */
    private int cycleTicks = IDLE;
    /** Whether the belt below has been given its cover. */
    private boolean coveringBelt;
    /** Whether the belt's casing came from this wheel, rather than from a player. */
    private boolean encasedBelt;

    public RollingWheelBehaviour(CrushingWheelBlockEntity wheel) {
        super(wheel);
        this.wheel = wheel;
        whenItemEnters(this::onItemEnters);
        whileItemHeld(this::onItemHeld);
    }

    /** The behaviour of the crushing wheel right on top of a belt, if there is one. */
    @Nullable
    public static RollingWheelBehaviour above(BlockGetter level, BlockPos beltPos) {
        return BlockEntityBehaviour.get(level, beltPos.above(), TYPE) instanceof RollingWheelBehaviour wheel
                ? wheel : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClientSide || cycleTicks == IDLE)
            return;
        if (cycleTicks > CYCLE) {
            cycleTicks = IDLE;
            return;
        }
        int previous = cycleTicks;
        cycleTicks += ticksPerTick();
        // Never skip the halfway point, where the belt has the item pressed.
        if (previous < CYCLE / 2 && cycleTicks > CYCLE / 2)
            cycleTicks = CYCLE / 2;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!getWorld().isClientSide)
            updateBeltCover();
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!getWorld().isClientSide)
            uncoverBelt();
    }

    private void updateBeltCover() {
        BeltBlockEntity belt = beltBelow();
        if (belt == null || !isLinedUpWith(belt)
                || belt.getBlockState().getValue(BeltBlock.SLOPE) != BeltSlope.HORIZONTAL) {
            uncoverBelt();
            return;
        }
        if (!coveringBelt) {
            coveringBelt = true;
            encasedBelt = belt.casing == CasingType.NONE;
            if (encasedBelt)
                belt.setCasingType(CasingType.ANDESITE);
            wheel.setChanged();
        }
        if (belt.casing == CasingType.NONE) {
            // Wrenched off since. Leave it off, and any casing added later is the player's.
            encasedBelt = false;
        } else {
            belt.setCovered(true);
        }
    }

    private void uncoverBelt() {
        if (!coveringBelt)
            return;
        BeltBlockEntity belt = beltBelow();
        if (belt != null) {
            if (encasedBelt && belt.casing == CasingType.ANDESITE)
                belt.setCasingType(CasingType.NONE);
            // The wheel can still be there, as part of a crusher.
            belt.setCovered(belt.casing != CasingType.NONE && BeltBlock.isBlockCoveringBelt(getWorld(), getPos()));
        }
        coveringBelt = false;
        encasedBelt = false;
        wheel.setChanged();
    }

    @Nullable
    private BeltBlockEntity beltBelow() {
        return getWorld().getBlockEntity(getPos().below()) instanceof BeltBlockEntity belt ? belt : null;
    }

    /** The same speed scaling as {@link PressingBehaviour#getRunningTickSpeed()}. */
    private int ticksPerTick() {
        float speed = Math.abs(wheel.getSpeed());
        return speed == 0 ? 0 : (int) Mth.lerp(Mth.clamp(speed / 512f, 0, 1), 1, 60);
    }

    private ProcessingResult onItemEnters(TransportedItemStack item, TransportedItemStackHandlerBehaviour handler) {
        if (!canRollOn(handler))
            return ProcessingResult.PASS;
        if (cycleTicks != IDLE)
            return ProcessingResult.HOLD;
        if (findRecipe(item.stack).isEmpty())
            return ProcessingResult.PASS;
        cycleTicks = 0;
        return ProcessingResult.HOLD;
    }

    private ProcessingResult onItemHeld(TransportedItemStack item, TransportedItemStackHandlerBehaviour handler) {
        if (!canRollOn(handler) || cycleTicks == IDLE)
            return ProcessingResult.PASS;
        if (cycleTicks != CYCLE / 2)
            return ProcessingResult.HOLD;
        Optional<RecipeHolder<PressingRecipe>> recipe = findRecipe(item.stack);
        if (recipe.isEmpty())
            return ProcessingResult.PASS;
        press(item, handler, recipe.get().value());
        return ProcessingResult.HOLD;
    }

    private void press(TransportedItemStack item, TransportedItemStackHandlerBehaviour handler, PressingRecipe recipe) {
        Level level = getWorld();
        boolean wholeStack = item.stack.getCount() == 1 || AllConfigs.server().recipes.bulkPressing.get();
        ItemStack pressed = wholeStack ? item.stack.copy() : item.stack.copyWithCount(1);
        item.clearFanProcessingData();

        // Outputs stay under the wheel until the cycle ends.
        List<TransportedItemStack> outputs = RecipeApplier.applyRecipeOn(level, pressed, recipe, true)
                .stream()
                .map(stack -> {
                    TransportedItemStack output = item.copy();
                    output.stack = stack;
                    output.locked = true;
                    output.angle = BeltHelper.isItemUpright(stack) ? 180 : level.random.nextInt(360);
                    return output;
                })
                .toList();

        if (wholeStack) {
            handler.handleProcessingOnItem(item, TransportedResult.convertTo(outputs));
        } else {
            TransportedItemStack rest = item.copy();
            rest.stack.shrink(1);
            handler.handleProcessingOnItem(item, outputs.isEmpty() ? TransportedResult.convertTo(rest)
                    : TransportedResult.convertToAndLeaveHeld(outputs, rest));
        }
        playEffects(level, pressed);
    }

    private boolean canRollOn(TransportedItemStackHandlerBehaviour handler) {
        return handler.blockEntity instanceof BeltBlockEntity belt
                && belt.getBlockPos().equals(getPos().below())
                && wheel.getSpeed() * belt.getSpeed() < 0
                && isLinedUpWith(belt);
    }

    /** Whether this is a lone wheel that would roll along the belt, whichever way either is turning. */
    private boolean isLinedUpWith(BeltBlockEntity belt) {
        Direction.Axis axis = wheel.getBlockState().getValue(CrushingWheelBlock.AXIS);
        return axis == belt.getMovementFacing().getClockWise().getAxis() && !isPartOfCrusher(axis);
    }

    /** Whether this wheel is paired with another, so belts carrying a crusher's output aren't affected. */
    private boolean isPartOfCrusher(Direction.Axis axis) {
        for (Direction side : Direction.values()) {
            if (side.getAxis() != axis
                    && AllBlocks.CRUSHING_WHEEL_CONTROLLER.has(getWorld().getBlockState(getPos().relative(side))))
                return true;
        }
        return false;
    }

    /** The recipe a mechanical press would use, including pressing steps of sequenced assemblies. */
    private Optional<RecipeHolder<PressingRecipe>> findRecipe(ItemStack stack) {
        Optional<RecipeHolder<PressingRecipe>> assembly = SequencedAssemblyRecipe.getRecipe(getWorld(), stack,
                AllRecipeTypes.PRESSING.getType(), PressingRecipe.class);
        return assembly.isPresent() ? assembly : AllRecipeTypes.PRESSING.find(new SingleRecipeInput(stack), getWorld());
    }

    private void playEffects(Level level, ItemStack pressed) {
        AllSoundEvents.MECHANICAL_PRESS_ACTIVATION_ON_BELT.playOnServer(level, getPos());
        if (!(level instanceof ServerLevel server))
            return;
        // Out of both sides of the wheel, which would hide them in the middle.
        Direction.Axis axis = wheel.getBlockState().getValue(CrushingWheelBlock.AXIS);
        for (Direction.AxisDirection side : Direction.AxisDirection.values()) {
            Vec3 pos = Vec3.atBottomCenterOf(getPos()).relative(Direction.get(side, axis), .6);
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, pressed), pos.x, pos.y, pos.z,
                    8, .1, 0, .1, .05);
        }
    }

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket)
            return;
        if (cycleTicks != IDLE)
            tag.putInt(TICKS_KEY, cycleTicks);
        tag.putBoolean(COVERING_KEY, coveringBelt);
        tag.putBoolean(ENCASED_KEY, encasedBelt);
    }

    @Override
    public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket)
            return;
        cycleTicks = tag.contains(TICKS_KEY) ? tag.getInt(TICKS_KEY) : IDLE;
        coveringBelt = tag.getBoolean(COVERING_KEY);
        encasedBelt = tag.getBoolean(ENCASED_KEY);
    }
}
