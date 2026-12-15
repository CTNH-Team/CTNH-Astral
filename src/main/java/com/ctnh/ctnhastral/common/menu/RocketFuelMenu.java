package com.ctnh.ctnhastral.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.network.NetworkHooks;

import com.ctnh.ctnhastral.common.entity.RocketContraptionEntity;
import com.ctnh.ctnhastral.common.machine.multiblock.RocketAssemblyPlatformMachine;
import com.ctnh.ctnhastral.common.rocket.RocketFuelHandler;
import com.ctnh.ctnhastral.registry.CAMenus;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

/**
 * 坐在已组装火箭上按 E 打开的燃料界面。
 *
 * <p>
 * 界面里有一个燃料槽与一个产物槽：把装着火箭燃料的容器放进燃料槽，燃料会被抽进火箭；把空容器放进去，
 * 会从火箭里灌满一个容器并把结果放到产物槽。燃料数值通过 {@link ContainerData} 同步给客户端。
 * </p>
 */
public class RocketFuelMenu extends AbstractContainerMenu {

    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    private static final int PLAYER_SLOT_START = 2;
    private static final int FUEL_DATA = 0;
    private static final int CAPACITY_DATA = 1;
    private static final int PLAYER_INVENTORY_Y = 84;
    private static final int PLAYER_HOTBAR_Y = 142;

    @Key("gui.ctnhastral.rocket_fuel")
    @EN("Rocket Fuel")
    @CN("火箭燃料")
    public static Lang title;

    @Key("message.ctnhastral.rocket_fuel.invalid_container")
    @EN("That container does not hold rocket fuel")
    @CN("该容器中装的不是火箭燃料")
    public static Lang invalidContainer;

    @Key("message.ctnhastral.rocket_fuel.full")
    @EN("The rocket fuel tank is full")
    @CN("火箭燃料已满")
    public static Lang tankFull;

    private final Inventory playerInventory;
    private final SimpleContainer fuelSlots = new SimpleContainer(OUTPUT_SLOT + 1);
    @Nullable
    private final RocketContraptionEntity rocket;
    private int clientFuel;
    private int clientCapacity;
    private ItemStack lastMessageInput = ItemStack.EMPTY;

    private final ContainerData fuelData = new ContainerData() {

        @Override
        public int get(int index) {
            if (rocket != null) {
                long value = index == FUEL_DATA ? rocket.getRocketRemainingFuel() : rocket.getRocketFuelCapacity();
                return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
            }
            return index == FUEL_DATA ? clientFuel : clientCapacity;
        }

        @Override
        public void set(int index, int value) {
            if (index == FUEL_DATA) {
                clientFuel = value;
            } else {
                clientCapacity = value;
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public RocketFuelMenu(MenuType<RocketFuelMenu> type, int containerId, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, containerId, inventory, resolveRocket(inventory, buffer.readVarInt()));
    }

    private RocketFuelMenu(MenuType<RocketFuelMenu> type, int containerId, Inventory inventory,
                           @Nullable RocketContraptionEntity rocket) {
        super(type, containerId);
        this.playerInventory = inventory;
        this.rocket = rocket;

        addSlot(new Slot(fuelSlots, INPUT_SLOT, 44, 20));
        addSlot(new Slot(fuelSlots, OUTPUT_SLOT, 108, 20) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18,
                        PLAYER_INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, PLAYER_HOTBAR_Y));
        }
        addDataSlots(fuelData);
    }

    public static RocketFuelMenu create(int containerId, Inventory inventory, RocketContraptionEntity rocket) {
        return new RocketFuelMenu(CAMenus.ROCKET_FUEL.get(), containerId, inventory, rocket);
    }

    public static void open(ServerPlayer player, RocketContraptionEntity rocket) {
        NetworkHooks.openScreen(player,
                new SimpleMenuProvider(
                        (containerId, inventory, menuPlayer) -> create(containerId, inventory, rocket),
                        title.translate()),
                buffer -> buffer.writeVarInt(rocket.getId()));
    }

    private static @Nullable RocketContraptionEntity resolveRocket(Inventory inventory, int entityId) {
        if (inventory.player.level().isClientSide) {
            return null;
        }
        Entity entity = inventory.player.level().getEntity(entityId);
        return entity instanceof RocketContraptionEntity rocket ? rocket : null;
    }

    public int getFuelAmount() {
        return fuelData.get(FUEL_DATA);
    }

    public int getFuelCapacity() {
        return fuelData.get(CAPACITY_DATA);
    }

    @Override
    public void broadcastChanges() {
        if (rocket != null) {
            processFuelSlot();
        }
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        if (rocket == null) {
            return player.level().isClientSide;
        }
        return !rocket.isRemoved() && RocketAssemblyPlatformMachine.findRocketVehicle(player) == rocket;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index <= OUTPUT_SLOT) {
            if (!moveItemStackTo(stack, PLAYER_SLOT_START, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, copy);
        } else if (!moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            clearContainer(player, fuelSlots);
        }
    }

    //////////////////////////////////////
    // ****** 容器与火箭之间的燃料转移 ******//
    //////////////////////////////////////

    private void processFuelSlot() {
        ItemStack input = fuelSlots.getItem(INPUT_SLOT);
        if (input.isEmpty()) {
            lastMessageInput = ItemStack.EMPTY;
            return;
        }
        Lang failure = transferOnce(input);
        if (failure == null) {
            lastMessageInput = ItemStack.EMPTY;
            return;
        }
        if (!ItemStack.matches(input, lastMessageInput)) {
            lastMessageInput = input.copy();
            playerInventory.player.displayClientMessage(failure.translate(), true);
        }
    }

    /**
     * 尝试用燃料槽里的一个容器和火箭交换一次燃料。
     *
     * @return 失败时返回要提示玩家的文案，成功或无需提示时返回 {@code null}
     */
    private @Nullable Lang transferOnce(ItemStack input) {
        if (rocket == null) {
            return null;
        }
        ItemStack single = input.copyWithCount(1);
        IFluidHandlerItem container = FluidUtil.getFluidHandler(single).resolve().orElse(null);
        if (container == null) {
            return null;
        }
        RocketFuelHandler rocketHandler = new RocketFuelHandler(rocket);
        long fuelBefore = rocket.getRocketRemainingFuel();

        FluidStack contained = container.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (!contained.isEmpty()) {
            if (!rocket.acceptRocketFuel(contained)) {
                return invalidContainer;
            }
            long space = rocket.getRocketFuelCapacity() - fuelBefore;
            if (space <= 0L) {
                return tankFull;
            }
            int toDrain = (int) Math.min(Math.min(space, contained.getAmount()), Integer.MAX_VALUE);
            FluidStack drained = container.drain(toDrain, IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty()) {
                return null;
            }
            long accepted = rocket.fillRocketFuel(drained, drained.getAmount(),
                    IFluidHandler.FluidAction.EXECUTE);
            if (accepted <= 0L) {
                return null;
            }
            if (!acceptResult(container.getContainer())) {
                rocket.setRocketRemainingFuel(fuelBefore);
                return null;
            }
            fuelSlots.removeItem(INPUT_SLOT, 1);
            return null;
        }

        FluidStack available = rocketHandler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (available.isEmpty()) {
            return null;
        }
        int filled = container.fill(available, IFluidHandler.FluidAction.EXECUTE);
        if (filled <= 0) {
            return null;
        }
        rocket.drainRocketFuel(filled);
        if (!acceptResult(container.getContainer())) {
            rocket.setRocketRemainingFuel(fuelBefore);
            return null;
        }
        fuelSlots.removeItem(INPUT_SLOT, 1);
        return null;
    }

    private boolean acceptResult(ItemStack result) {
        if (result.isEmpty()) {
            return false;
        }
        ItemStack output = fuelSlots.getItem(OUTPUT_SLOT);
        if (output.isEmpty()) {
            fuelSlots.setItem(OUTPUT_SLOT, result);
            return true;
        }
        if (ItemStack.isSameItemSameTags(output, result) && output.getCount() < output.getMaxStackSize()) {
            output.grow(1);
            fuelSlots.setItem(OUTPUT_SLOT, output);
            return true;
        }
        return false;
    }
}
