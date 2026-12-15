package com.ctnh.ctnhastral.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fluids.FluidStack;

import com.ctnh.ctnhastral.common.blockentity.RocketFuelTankBlockEntity;
import com.ctnh.ctnhastral.registry.CARocketBlocks;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

/**
 * 火箭燃料储罐的物品形态：把罐里的火箭燃料写进物品 NBT，拆下来再放回去不会丢燃料。
 */
public class RocketFuelTankItem extends BlockItem {

    public static final String TAG_FLUID = "Fluid";

    @Key("item.ctnhastral.hv_rocket_fuel_tank.tooltip")
    @EN("Rocket fuel: %s / %s mB")
    @CN("火箭燃料：%s / %s mB")
    public static Lang fuelTooltip;

    public RocketFuelTankItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static void writeFluid(ItemStack stack, FluidStack fluid) {
        if (fluid.isEmpty()) {
            stack.removeTagKey(TAG_FLUID);
            return;
        }
        CompoundTag tag = new CompoundTag();
        fluid.writeToNBT(tag);
        stack.getOrCreateTag().put(TAG_FLUID, tag);
    }

    public static FluidStack readFluid(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_FLUID, Tag.TAG_COMPOUND)) {
            return FluidStack.EMPTY;
        }
        FluidStack fluid = FluidStack.loadFluidStackFromNBT(tag.getCompound(TAG_FLUID));
        return RocketFuelTankBlockEntity.isRocketFuel(fluid) ? fluid : FluidStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        FluidStack stored = readFluid(stack);
        String capacity = format((int) CARocketBlocks.getStats(getBlock()).fuelCapacity());
        if (stored.isEmpty()) {
            tooltip.add(Component.empty().append(fuelTooltip.translate(format(0), capacity))
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.empty().append(fuelTooltip.translate(format(stored.getAmount()), capacity))
                .withStyle(ChatFormatting.AQUA));
    }

    private static String format(int amount) {
        return String.format("%,d", amount);
    }
}
