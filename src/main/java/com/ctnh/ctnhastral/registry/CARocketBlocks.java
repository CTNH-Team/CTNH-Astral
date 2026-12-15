package com.ctnh.ctnhastral.registry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.common.block.RocketFuelTankBlock;
import com.ctnh.ctnhastral.common.item.RocketFuelTankItem;
import com.tterrag.registrate.providers.loot.RegistrateBlockLootTables;
import com.tterrag.registrate.util.entry.BlockEntry;

import java.util.HashMap;
import java.util.Map;

import static com.ctnh.ctnhastral.CTNHAstral.REGISTRATE;

public class CARocketBlocks {

    private static final Map<ResourceLocation, RocketPartStats> STATS = new HashMap<>();

    /** 推进器干重（kg）：发动机本体 + 泵 / 喷管结构。 */
    public static final double THRUSTER_DRY_MASS_KG = 2500.0D;
    /** 一级储罐干重（kg）：8 桶容量的小罐，壳体相对更沉。 */
    public static final double SMALL_TANK_DRY_MASS_KG = 300.0D;
    /** 二级储罐干重（kg）：16 桶容量的大罐，单位容积的结构效率更高。 */
    public static final double LARGE_TANK_DRY_MASS_KG = 450.0D;
    /** 基础推进器的有效推进效率（与燃料热值共同决定排气速度）。 */
    public static final double BASIC_ENGINE_EFFICIENCY = 0.30D;

    public static final BlockEntry<Block> BASIC_ROCKET_THRUSTER = registerThruster("basic_rocket_thruster",
            "基础火箭推进器", 1200);
    /** 一级燃料储罐：8 桶容量，壳体 300 kg。 */
    public static final BlockEntry<RocketFuelTankBlock> HV_ROCKET_FUEL_TANK = registerFuelTank(
            "hv_rocket_fuel_tank", "基础火箭燃料储罐", 8_000L, SMALL_TANK_DRY_MASS_KG);
    /** 二级燃料储罐：16 桶容量，壳体 450 kg，单位容积的干重更低。 */
    public static final BlockEntry<RocketFuelTankBlock> EV_ROCKET_FUEL_TANK = registerFuelTank(
            "ev_rocket_fuel_tank", "进阶火箭燃料储罐", 16_000L, LARGE_TANK_DRY_MASS_KG);

    public static void init() {
        CARocketBlockEntities.init();
    }

    public static BlockEntry<Block> registerThruster(String name, String cnName, int thrust) {
        return registerThruster(name, cnName, thrust, BASIC_ENGINE_EFFICIENCY);
    }

    /** 注册带指定推进效率的推进器（后续发动机等级走这个重载，燃料消耗由物理模型自动换算）。 */
    public static BlockEntry<Block> registerThruster(String name, String cnName, int thrust,
                                                     double engineEfficiency) {
        return registerRocketPart(name, cnName, "rocket_thruster",
                new RocketPartStats(thrust, 0, THRUSTER_DRY_MASS_KG, engineEfficiency));
    }

    public static BlockEntry<RocketFuelTankBlock> registerFuelTank(String name, String cnName, long capacity,
                                                                   double dryMassKg) {
        BlockEntry<RocketFuelTankBlock> entry = REGISTRATE.block(name, RocketFuelTankBlock::new)
                .cnlang(cnName)
                .initialProperties(() -> Blocks.IRON_BLOCK)
                // 两种储罐暂时共用同一套外观模型，后续补美术资源时再分开
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.getEntry(),
                        prov.models().getExistingFile(
                                CTNHAstral.id("block/rocket_fuel_tank/hv_rocket_fuel_tank"))))
                .loot(RegistrateBlockLootTables::dropSelf)
                .properties(p -> p.isValidSpawn((state, level, pos, ent) -> false))
                .addLayer(() -> RenderType::cutoutMipped)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .item(RocketFuelTankItem::new)
                .model((ctx, prov) -> prov.withExistingParent(ctx.getName(),
                        CTNHAstral.id("block/rocket_fuel_tank/hv_rocket_fuel_tank")))
                .build()
                .register();
        STATS.put(CTNHAstral.id(name), new RocketPartStats(0, capacity, dryMassKg, 0.0D));
        return entry;
    }

    public static RocketPartStats getStats(Block block) {
        return STATS.getOrDefault(BuiltInRegistries.BLOCK.getKey(block), RocketPartStats.EMPTY);
    }

    private static BlockEntry<Block> registerRocketPart(String name, String cnName, String type,
                                                        RocketPartStats stats) {
        BlockEntry<Block> entry = REGISTRATE.block(name, Block::new)
                .cnlang(cnName)
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.getEntry(),
                        prov.models().getExistingFile(CTNHAstral.id("block/" + type + "/" + name))))
                .loot(RegistrateBlockLootTables::dropSelf)
                .properties(p -> p.isValidSpawn((state, level, pos, ent) -> false))
                .addLayer(() -> RenderType::cutoutMipped)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .item(BlockItem::new)
                .model((ctx, prov) -> prov.withExistingParent(ctx.getName(),
                        CTNHAstral.id("block/" + type + "/" + name)))
                .build()
                .register();
        STATS.put(CTNHAstral.id(name), stats);
        return entry;
    }

    public record RocketPartStats(int thrust, long fuelCapacity, double dryMassKg, double engineEfficiency) {

        public static final RocketPartStats EMPTY = new RocketPartStats(0, 0, 0.0D, 0.0D);
    }

    private CARocketBlocks() {}
}
