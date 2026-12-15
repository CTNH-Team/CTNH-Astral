package com.ctnh.ctnhastral.registry;

import com.ctnh.ctnhastral.common.blockentity.RocketFuelTankBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static com.ctnh.ctnhastral.CTNHAstral.REGISTRATE;

public class CARocketBlockEntities {

    /** 两种等级的储罐共用同一个方块实体类型，容量由方块的部件统计决定。 */
    public static final BlockEntityEntry<RocketFuelTankBlockEntity> ROCKET_FUEL_TANK = REGISTRATE
            .blockEntity("hv_rocket_fuel_tank", RocketFuelTankBlockEntity::new)
            .validBlock(() -> CARocketBlocks.HV_ROCKET_FUEL_TANK.get())
            .validBlock(() -> CARocketBlocks.EV_ROCKET_FUEL_TANK.get())
            .register();

    public static void init() {}
}
