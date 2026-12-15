package com.ctnh.ctnhastral.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;

import com.ctnh.ctnhastral.common.blockentity.RocketFuelTankBlockEntity;
import com.ctnh.ctnhastral.common.item.RocketFuelTankItem;
import com.ctnh.ctnhastral.registry.CARocketBlockEntities;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

/**
 * 火箭燃料储罐：一个只接受火箭燃料的流体容器方块。
 *
 * <p>
 * 手持任何流体容器（桶、单元等）右键即可灌注或抽取，交互方式和 GT 的青铜桶一致；罐内的火箭燃料会跟着
 * 方块一起被拆下，重新放置时原样灌回。
 * </p>
 */
public class RocketFuelTankBlock extends BaseEntityBlock {

    @Key("message.ctnhastral.rocket_fuel_tank.invalid_fluid")
    @EN("The rocket fuel tank only accepts rocket fuel")
    @CN("火箭燃料储罐只能储存火箭燃料")
    public static Lang invalidFluid;

    public RocketFuelTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RocketFuelTankBlockEntity(CARocketBlockEntities.ROCKET_FUEL_TANK.get(), pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean fluidContainer = FluidUtil.getFluidHandler(held.copyWithCount(1)).isPresent();
        if (level.isClientSide) {
            return fluidContainer ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
            return InteractionResult.SUCCESS;
        }
        if (!fluidContainer) {
            return InteractionResult.PASS;
        }
        // 容器被识别成流体容器却没能转移任何流体：把「只收火箭燃料」的原因告诉玩家
        FluidStack contained = FluidUtil.getFluidContained(held.copyWithCount(1)).orElse(FluidStack.EMPTY);
        if (!contained.isEmpty() && !RocketFuelTankBlockEntity.isRocketFuel(contained)) {
            player.displayClientMessage(invalidFluid.translate(), true);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) {
            return;
        }
        FluidStack stored = RocketFuelTankItem.readFluid(stack);
        if (stored.isEmpty()) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof RocketFuelTankBlockEntity tank) {
            tank.fill(stored, IFluidHandler.FluidAction.EXECUTE);
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof RocketFuelTankBlockEntity tank &&
                !tank.getFluid().isEmpty()) {
            for (ItemStack drop : drops) {
                if (drop.is(asItem())) {
                    RocketFuelTankItem.writeFluid(drop, tank.getFluid());
                }
            }
        }
        return drops;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof RocketFuelTankBlockEntity tank && !tank.getFluid().isEmpty()) {
            RocketFuelTankItem.writeFluid(stack, tank.getFluid());
        }
        return stack;
    }
}
