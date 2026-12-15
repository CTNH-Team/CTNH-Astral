package com.ctnh.ctnhastral.common.space;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.data.CAMaterials;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 火箭燃料表。
 *
 * <p>
 * 每种燃料由两个物理量描述：<b>热值</b>（MJ/kg，决定比冲）与 <b>密度</b>（kg / 1000 mB，决定同样体积
 * 的储罐能装多少质量）；等级（tier）只是"能量档位 / 推荐进度"标签，用于提示与排序，
 * <b>不做任何放行限制</b>——能不能飞到某颗星球，完全由 Δv 与火箭方程自己算出来。
 * </p>
 *
 * <p>
 * 燃料来源有两套：
 * </p>
 * <ul>
 * <li><b>内置表</b>：柴油、火箭燃料、星能液、液态炫星等已知燃料，热值直接写死；</li>
 * <li><b>流体标签</b>：任何被打上 {@code ctnhastral:rocket_fuel/tierN} 的流体都会被视为 N 级火箭燃料，
 * 热值 / 密度取该等级的默认值。后续要加正式燃料内容时，只要补标签（或在内置表里写具体数值）即可，
 * 不需要改代码。</li>
 * </ul>
 */
public final class RocketFuelTypes {

    /**
     * @param energyMJPerKg      热值（兆焦 / 千克）
     * @param densityKgPerBucket 密度（千克 / 1000 mB）
     * @param tier               能量档位（1~5），仅用于展示与推荐
     */
    public record RocketFuelType(Fluid fluid, double energyMJPerKg, double densityKgPerBucket, int tier) {

        /** 每千克推进剂释放的能量（J/kg）。 */
        public double energyJPerKg() {
            return energyMJPerKg * 1_000_000.0D;
        }

        /** 1000 mB 该燃料的质量（kg）。 */
        public double massKgPerBucket() {
            return densityKgPerBucket;
        }

        public String displayName() {
            return new FluidStack(fluid, 1).getDisplayName().getString();
        }
    }

    /** 各等级的默认热值（MJ/kg）与密度（kg / 1000 mB），用于标签流体与占位燃料。 */
    private static final double[] TIER_ENERGY_MJ = { 0.0D, 20.0D, 30.0D, 40.0D, 60.0D, 90.0D };
    private static final double[] TIER_DENSITY_KG = { 0.0D, 950.0D, 1000.0D, 1050.0D, 1100.0D, 1200.0D };

    private static final Map<Fluid, RocketFuelType> BY_FLUID = new LinkedHashMap<>();
    /** 内置表条目数；材料尚未注册时 {@link #ensureInit()} 会重试补齐。 */
    private static final int EXPECTED_FUELS = 4;

    private RocketFuelTypes() {}

    /**
     * 初始化内置燃料表；必须在 {@code CAMaterials.init()} 之后调用（材质注册完成才有流体对象）。
     *
     * <p>
     * 热值按「燃料 + 氧化剂」混合后的有效值给出（单流体模型把氧化剂算进推进剂里）。
     * </p>
     */
    public static void init() {
        // 柴油 + 液氧：最容易获得，等级 0（不满足任何星球的最低燃料等级，只能用于试飞）
        register(GTMaterials.Diesel, 12.0D, 850.0D, 0);
        // 火箭燃料：tier 1，对应月球
        register(GTMaterials.RocketFuel, 20.0D, 950.0D, CASpaceTiers.MOON);
        // 星能液：抵达星辉行星后可补充的强燃料
        register(CAMaterials.Starlight, 45.0D, 1100.0D, CASpaceTiers.ASTRAL);
        // 液态炫星：终局推进剂
        register(CAMaterials.Starmetal, 110.0D, 1800.0D, CASpaceTiers.ASTRAL);
    }

    /** N 级燃料的标签：任何带该标签的流体都按 N 级燃烧。 */
    public static TagKey<Fluid> tierTag(int tier) {
        return FluidTags.create(CTNHAstral.id("rocket_fuel/tier" + tier));
    }

    /** N 级燃料的默认热值（MJ/kg）。 */
    public static double tierDefaultEnergyMJPerKg(int tier) {
        return TIER_ENERGY_MJ[clampTier(tier)];
    }

    /** N 级燃料的默认密度（kg / 1000 mB）。 */
    public static double tierDefaultDensityKgPerBucket(int tier) {
        return TIER_DENSITY_KG[clampTier(tier)];
    }

    private static int clampTier(int tier) {
        return Math.max(0, Math.min(CASpaceTiers.MAX_TIER, tier));
    }

    private static void register(@Nullable Material material, double energyMJPerKg, double densityKgPerBucket,
                                 int tier) {
        if (material == null) {
            return;
        }
        register(material.getFluid(), energyMJPerKg, densityKgPerBucket, tier);
    }

    private static void register(@Nullable Fluid fluid, double energyMJPerKg, double densityKgPerBucket, int tier) {
        if (fluid == null) {
            return;
        }
        BY_FLUID.put(fluid, new RocketFuelType(fluid, energyMJPerKg, densityKgPerBucket, clampTier(tier)));
    }

    public static Collection<RocketFuelType> all() {
        ensureInit();
        return BY_FLUID.values();
    }

    public static @Nullable RocketFuelType of(@Nullable FluidStack stack) {
        return stack == null || stack.isEmpty() ? null : of(stack.getFluid());
    }

    public static @Nullable RocketFuelType of(@Nullable Fluid fluid) {
        if (fluid == null) {
            return null;
        }
        ensureInit();
        RocketFuelType explicit = BY_FLUID.get(fluid);
        if (explicit != null) {
            return explicit;
        }
        // 标签流体：按等级默认热值 / 密度处理（占位燃料、整合包自定义燃料都走这里）
        for (int tier = 1; tier <= CASpaceTiers.MAX_TIER; tier++) {
            if (fluid.is(tierTag(tier))) {
                return new RocketFuelType(fluid, tierDefaultEnergyMJPerKg(tier), tierDefaultDensityKgPerBucket(tier),
                        tier);
            }
        }
        return null;
    }

    public static boolean isRocketFuel(@Nullable FluidStack stack) {
        return of(stack) != null;
    }

    /** 旧存档 / 未记录类型时的默认燃料（GT 火箭燃料，tier 1）。 */
    public static @Nullable RocketFuelType defaultType() {
        ensureInit();
        RocketFuelType type = of(GTMaterials.RocketFuel.getFluid());
        if (type != null) {
            return type;
        }
        return BY_FLUID.isEmpty() ? null : BY_FLUID.values().iterator().next();
    }

    /** 用于存档的稳定标识（只做序列化，不用它反查注册对象）。 */
    public static @Nullable ResourceLocation idOf(@Nullable RocketFuelType type) {
        return type == null ? null : BuiltInRegistries.FLUID.getKey(type.fluid());
    }

    public static @Nullable RocketFuelType byId(@Nullable ResourceLocation id) {
        if (id == null) {
            return null;
        }
        ensureInit();
        for (RocketFuelType type : BY_FLUID.values()) {
            if (id.equals(BuiltInRegistries.FLUID.getKey(type.fluid()))) {
                return type;
            }
        }
        Fluid fluid = BuiltInRegistries.FLUID.get(id);
        return fluid == null ? null : of(fluid);
    }

    private static void ensureInit() {
        if (BY_FLUID.size() < EXPECTED_FUELS) {
            init();
        }
    }
}
