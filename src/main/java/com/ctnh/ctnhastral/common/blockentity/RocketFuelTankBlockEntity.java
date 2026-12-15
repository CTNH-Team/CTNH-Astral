package com.ctnh.ctnhastral.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

import com.ctnh.ctnhastral.common.space.RocketFuelTypes;
import com.ctnh.ctnhastral.registry.CARocketBlocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * 火箭燃料储罐的方块实体。
 *
 * <p>
 * 与 GT 的青铜桶一样对外暴露 {@link IFluidHandler}，因此桶可以直接右键灌注 / 抽取；罐内只接受
 * {@link RocketFuelTypes 火箭燃料表}里的流体。容量与干重由 {@link com.ctnh.ctnhastral.registry.CARocketBlocks}
 * 按储罐等级提供（一级 8 桶 / 300 kg，二级 16 桶 / 450 kg）。
 * </p>
 */
public class RocketFuelTankBlockEntity extends BlockEntity implements IFluidHandler {

    private static final String TAG_FLUID = "Fluid";
    /** 方块统计缺失时的兜底容量（mB）。 */
    private static final int FALLBACK_CAPACITY_MB = 8_000;

    private final int capacityMb;
    private final FluidTank tank;
    private LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> this);

    public RocketFuelTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.capacityMb = capacityOf(state);
        this.tank = new FluidTank(capacityMb, RocketFuelTankBlockEntity::isRocketFuel);
    }

    private static int capacityOf(BlockState state) {
        long capacity = CARocketBlocks.getStats(state.getBlock()).fuelCapacity();
        if (capacity <= 0L) {
            return FALLBACK_CAPACITY_MB;
        }
        return (int) Math.min(Integer.MAX_VALUE, capacity);
    }

    /** 该储罐容量（mB），由储罐等级决定。 */
    public int getCapacityMb() {
        return capacityMb;
    }

    public static boolean isRocketFuel(@Nullable FluidStack stack) {
        return RocketFuelTypes.isRocketFuel(stack);
    }

    /** 抽干一组方块位置上的储罐并返回抽出的总量（组装火箭时把燃料并入火箭实体）。 */
    public static long drainAll(Level level, Collection<BlockPos> positions) {
        long total = 0L;
        for (BlockPos pos : positions) {
            if (level.getBlockEntity(pos) instanceof RocketFuelTankBlockEntity tank) {
                total += tank.drainInternal(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).getAmount();
                tank.setChanged();
            }
        }
        return total;
    }

    /**
     * 把 {@code amount} 依次灌回储罐，返回没能装下的余量（拆解火箭时把剩余燃料还回储罐）。
     */
    public static long fillAll(Level level, Collection<BlockPos> positions, long amount,
                               @Nullable RocketFuelTypes.RocketFuelType fuelType) {
        if (fuelType == null) {
            return amount;
        }
        long remaining = amount;
        for (BlockPos pos : positions) {
            if (remaining <= 0L) {
                break;
            }
            if (!(level.getBlockEntity(pos) instanceof RocketFuelTankBlockEntity tank)) {
                continue;
            }
            int accepted = tank.getTankCapacity(0) - tank.getFluidAmount();
            if (accepted <= 0) {
                continue;
            }
            int toFill = (int) Math.min(accepted, Math.min(Integer.MAX_VALUE, remaining));
            int filled = tank.fillInternal(new FluidStack(fuelType.fluid(), toFill),
                    IFluidHandler.FluidAction.EXECUTE);
            remaining -= filled;
            tank.setChanged();
        }
        return remaining;
    }

    public FluidStack getFluid() {
        return tank.getFluid();
    }

    public int getFluidAmount() {
        return tank.getFluidAmount();
    }

    private FluidStack drainInternal(int maxDrain, FluidAction action) {
        return tank.drain(maxDrain, action);
    }

    private int fillInternal(FluidStack resource, FluidAction action) {
        return tank.fill(resource, action);
    }

    //////////////////////////////////////
    // ****** IFluidHandler ******//
    //////////////////////////////////////

    @Override
    public int getTanks() {
        return tank.getTanks();
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tankIndex) {
        return tank.getFluidInTank(tankIndex);
    }

    @Override
    public int getTankCapacity(int tankIndex) {
        return tank.getTankCapacity(tankIndex);
    }

    @Override
    public boolean isFluidValid(int tankIndex, @NotNull FluidStack stack) {
        return tank.isFluidValid(tankIndex, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        int filled = tank.fill(resource, action);
        if (filled > 0 && action.execute()) {
            setChanged();
        }
        return filled;
    }

    @Override
    public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
        FluidStack drained = tank.drain(resource, action);
        if (!drained.isEmpty() && action.execute()) {
            setChanged();
        }
        return drained;
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack drained = tank.drain(maxDrain, action);
        if (!drained.isEmpty() && action.execute()) {
            setChanged();
        }
        return drained;
    }

    //////////////////////////////////////
    // ****** Capability / NBT ******//
    //////////////////////////////////////

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            return fluidCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        fluidCapability = LazyOptional.of(() -> this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag fluid = new CompoundTag();
        tank.writeToNBT(fluid);
        tag.put(TAG_FLUID, fluid);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains(TAG_FLUID, Tag.TAG_COMPOUND)) {
            tank.readFromNBT(tag.getCompound(TAG_FLUID));
            // 存档里可能记着旧容量（换过储罐等级），统一压回当前方块的容量
            if (tank.getCapacity() != capacityMb) {
                FluidStack stored = tank.getFluid().copy();
                tank.setCapacity(capacityMb);
                stored.setAmount(Math.min(stored.getAmount(), capacityMb));
                tank.setFluid(stored.isEmpty() ? FluidStack.EMPTY : stored);
            }
            if (!tank.getFluid().isEmpty() && !isRocketFuel(tank.getFluid())) {
                tank.setFluid(FluidStack.EMPTY);
            }
        }
    }
}
