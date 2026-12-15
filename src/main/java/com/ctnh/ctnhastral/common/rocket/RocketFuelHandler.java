package com.ctnh.ctnhastral.common.rocket;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import com.ctnh.ctnhastral.common.entity.RocketContraptionEntity;
import com.ctnh.ctnhastral.common.space.RocketFuelTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 把组装好的火箭实体暴露成单罐 {@link IFluidHandler}，让燃料界面里的容器（桶 / 单元）能像对待普通储罐
 * 一样灌注与抽取火箭燃料。燃料类型由火箭自身锁定：未装填过时接受任意火箭燃料，之后只接受同一种。
 */
public class RocketFuelHandler implements IFluidHandler {

    private final RocketContraptionEntity rocket;

    public RocketFuelHandler(RocketContraptionEntity rocket) {
        this.rocket = rocket;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        RocketFuelTypes.RocketFuelType fuelType = rocket.getRocketFuelType();
        long fuel = rocket.getRocketRemainingFuel();
        if (fuelType == null || fuel <= 0L) {
            return FluidStack.EMPTY;
        }
        return new FluidStack(fuelType.fluid(), amount(fuel));
    }

    @Override
    public int getTankCapacity(int tank) {
        return amount(rocket.getRocketFuelCapacity());
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        return rocket.acceptRocketFuel(stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        long space = rocket.getRocketFuelCapacity() - rocket.getRocketRemainingFuel();
        if (resource.isEmpty() || space <= 0L) {
            return 0;
        }
        long accepted = rocket.fillRocketFuel(resource, Math.min(space, resource.getAmount()), action);
        return amount(accepted);
    }

    @Override
    public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
        RocketFuelTypes.RocketFuelType fuelType = rocket.getRocketFuelType();
        if (fuelType == null || resource.isEmpty() || resource.getFluid() != fuelType.fluid()) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        long drained = action.execute() ? rocket.drainRocketFuel(maxDrain) :
                Math.min(maxDrain, rocket.getRocketRemainingFuel());
        RocketFuelTypes.RocketFuelType fuelType = rocket.getRocketFuelType();
        if (drained <= 0L || fuelType == null) {
            return FluidStack.EMPTY;
        }
        return new FluidStack(fuelType.fluid(), amount(drained));
    }

    /** 火箭当前锁定 / 可用的燃料类型，供界面显示。 */
    public @Nullable RocketFuelTypes.RocketFuelType fuelType() {
        return rocket.getRocketFuelType();
    }

    private static int amount(long value) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
    }
}
