package com.ctnh.ctnhastral.common.space;

import com.ctnh.ctnhastral.common.environment.Atmosphere;
import com.ctnh.ctnhastral.common.universe.CACelestialBodies;
import com.ctnh.ctnhastral.common.universe.CelestialBody;
import com.ctnh.ctnhastral.registry.CAEnvironments;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 火箭推进物理。
 *
 * <p>
 * 一次星际任务被拆成三段 Δv，玩家的燃料预算要覆盖三段之和：
 * </p>
 * <ol>
 * <li><b>升空</b>：从出发行星表面到入轨。与出发行星重力正相关
 * （{@code sqrt(g·R)}，即入轨速度），再叠加爬升高度与大气阻力损失；</li>
 * <li><b>转移</b>：用太阳引力场的霍曼转移估算，与本星球到目标星球的距离正相关；</li>
 * <li><b>降落</b>：与目标行星重力正相关（{@code sqrt(g·R)}），目标大气可以帮忙减速。</li>
 * </ol>
 *
 * <p>
 * 推进剂质量用齐奥尔科夫斯基公式反解：{@code m_prop = (m_dry + m_fuel)·(1 − e^(−Δv / v_e))}，
 * 其中有效排气速度 {@code v_e = sqrt(2·η·H)}（η 为发动机效率，H 为燃料热值）。
 * 因此燃料自身的质量会被计入火箭总重——同样 Δv 下，热值越低、发动机越差，需要的燃料呈指数增长。
 * </p>
 */
public final class RocketPhysics {

    //////////////////////////////////////
    // ****** 宇宙与星系尺度 ******//
    //////////////////////////////////////

    /** 太阳引力常数（m³/s²）。 */
    public static final double SUN_MU = 1.32712440018E20D;
    /** 1 天文单位（m）。 */
    public static final double ASTRONOMICAL_UNIT = 1.495978707E11D;
    /** 星图坐标 → AU：地球在星图上的轨道距离是 75 个单位。 */
    public static final double STAR_MAP_UNITS_PER_AU = 75.0D;

    /** 1 个方块 = 1 米。 */
    public static final double METERS_PER_BLOCK = 1.0D;
    /** 入轨高度（米）。 */
    public static final double ORBIT_ALTITUDE_METERS = CASpaceConstants.ORBIT_ALTITUDE * METERS_PER_BLOCK;

    //////////////////////////////////////
    // ****** 三段 Δv 的经验系数 ******//
    //////////////////////////////////////

    /** 每 1 atm 大气带来的额外升空损失（阻力 + 重力损失）。 */
    public static final double ASCENT_DRAG_PER_ATM = 0.20D;
    /** 升空损失上限（浓密大气如金星最多 1.6 倍）。 */
    public static final double ASCENT_DRAG_CAP = 1.60D;
    /**
     * 转移段整体系数：霍曼转移的出发点火 + 到达捕获点火之外，再乘上相位等待、中途修正与有限推力损失。
     * 调大它会让远距离目标的燃料需求指数级膨胀（三次方项只有距离本身，这里是额外的"长途惩罚"）。
     */
    public static final double TRANSFER_FACTOR = 1.40D;
    /**
     * 转移段随距离额外增长的斜率：{@code 放大系数 = TRANSFER_FACTOR + 该值 × (远/近轨道半径比 − 1)}。
     * 0 表示只按霍曼转移本身的距离差异拉开；调到 0.1~0.2 会让远行星的燃料需求再上一层。
     */
    public static final double TRANSFER_DISTANCE_GAIN = 0.0D;
    /** 降落推进剂占入轨速度的比例。 */
    public static final double LANDING_FACTOR = 0.60D;
    /** 目标大气最多能帮降落省掉的比例。 */
    public static final double LANDING_ATMOSPHERE_ASSIST = 0.35D;

    /**
     * Δv 游戏尺度：真实量级的 Δv 按该比例压缩。
     *
     * <p>
     * 现实里登月需要 12 km/s 以上，火箭必须分级、抛离结构才做得到；本模组是单级火箭（结构不会分离），
     * 直接用真实 Δv 会让任何燃料都堆到几百个储罐。这个系数只压缩数值、不改变三段之间的相对关系，
     * 想要更硬核就把它调大（1.0 = 完全真实）。
     * </p>
     */
    public static final double DELTA_V_SCALE = 0.55D;

    //////////////////////////////////////
    // ****** 火箭质量 ******//
    //////////////////////////////////////

    /** 未登记为火箭部件的方块按该质量计入干重（kg / 方块）。 */
    public static final double STRUCTURE_MASS_PER_BLOCK_KG = 150.0D;
    /** 缺少结构数据时的兜底干重（kg）。 */
    public static final double FALLBACK_DRY_MASS_KG = 3000.0D;
    /** 缺少发动机数据时的兜底推进效率（与基础推进器一致）。 */
    public static final double FALLBACK_ENGINE_EFFICIENCY = 0.30D;

    private RocketPhysics() {}

    /** 出发行星缺失（非星界维度）时按地球计算。 */
    public static @NotNull CelestialBody originOrEarth(@Nullable CelestialBody body) {
        return body == null ? CACelestialBodies.EARTH : body;
    }

    public static double surfacePressure(@Nullable CelestialBody body) {
        if (body == null) {
            return 0.0D;
        }
        Atmosphere atmosphere = body.environment().baseline().get(CAEnvironments.ATMOSPHERE);
        return atmosphere == null ? 0.0D : atmosphere.pressure();
    }

    //////////////////////////////////////
    // ****** 三段 Δv ******//
    //////////////////////////////////////

    /** 升空段：入轨速度 + 爬升高度 + 大气损失。 */
    public static double ascentDeltaV(@Nullable CelestialBody origin) {
        CelestialBody body = originOrEarth(origin);
        double gravity = Math.max(0.0D, body.gravity());
        double radius = Math.max(0.0D, body.radius());
        if (gravity <= 0.0D || radius <= 0.0D) {
            return 0.0D;
        }
        double orbitalSpeed = Math.sqrt(gravity * radius);
        double climb = Math.sqrt(2.0D * gravity * ORBIT_ALTITUDE_METERS);
        double drag = Math.min(ASCENT_DRAG_CAP, ASCENT_DRAG_PER_ATM * surfacePressure(body));
        return DELTA_V_SCALE * (orbitalSpeed * (1.0D + drag) + climb);
    }

    /** 转移段：绕日霍曼转移的出发点火 + 到达捕获点火。 */
    public static double transferDeltaV(@Nullable CelestialBody from, @Nullable CelestialBody to) {
        if (to == null) {
            return 0.0D;
        }
        double inner = heliocentricRadiusMeters(originOrEarth(from));
        double outer = heliocentricRadiusMeters(to);
        if (inner <= 0.0D || outer <= 0.0D || Math.abs(inner - outer) < 1.0D) {
            return 0.0D;
        }
        double departureOrbit = Math.sqrt(SUN_MU / inner);
        double arrivalOrbit = Math.sqrt(SUN_MU / outer);
        double departureBurn = departureOrbit * (Math.sqrt(2.0D * outer / (inner + outer)) - 1.0D);
        double captureBurn = arrivalOrbit * (1.0D - Math.sqrt(2.0D * inner / (inner + outer)));
        // 距离越远，转移段额外惩罚越多（默认斜率 0，只保留霍曼本身的差异）
        double orbitRatio = Math.max(inner, outer) / Math.min(inner, outer);
        double amplification = TRANSFER_FACTOR + TRANSFER_DISTANCE_GAIN * (orbitRatio - 1.0D);
        return DELTA_V_SCALE * amplification * (Math.abs(departureBurn) + Math.abs(captureBurn));
    }

    /** 降落段：与目标行星重力正相关，浓密大气可以帮忙。 */
    public static double landingDeltaV(@Nullable CelestialBody target) {
        if (target == null) {
            return 0.0D;
        }
        double gravity = Math.max(0.0D, target.gravity());
        double radius = Math.max(0.0D, target.radius());
        if (gravity <= 0.0D || radius <= 0.0D) {
            return 0.0D;
        }
        double orbitalSpeed = Math.sqrt(gravity * radius);
        double assist = LANDING_ATMOSPHERE_ASSIST * Math.min(1.0D, surfacePressure(target));
        return DELTA_V_SCALE * LANDING_FACTOR * orbitalSpeed * (1.0D - assist);
    }

    /** 目标天体相对太阳的轨道半径（米），沿父天体链累加星图距离。 */
    public static double heliocentricRadiusMeters(@Nullable CelestialBody body) {
        double mapUnits = 0.0D;
        CelestialBody current = body;
        while (current != null) {
            mapUnits += current.position().distance();
            current = current.parent();
        }
        return mapUnits / STAR_MAP_UNITS_PER_AU * ASTRONOMICAL_UNIT;
    }

    //////////////////////////////////////
    // ****** 火箭方程 ******//
    //////////////////////////////////////

    /** 有效排气速度（m/s）：由发动机效率与燃料热值共同决定。 */
    public static double exhaustVelocity(@Nullable RocketFuelTypes.RocketFuelType fuel, double engineEfficiency) {
        if (fuel == null) {
            return 0.0D;
        }
        return Math.sqrt(2.0D * Math.max(0.0D, engineEfficiency) * fuel.energyJPerKg());
    }

    /** 质量比决定的剩余 Δv 预算（m/s）。 */
    public static double deltaVBudget(double dryMassKg, double fuelMassKg, double exhaustVelocity) {
        if (dryMassKg <= 0.0D || fuelMassKg <= 0.0D || exhaustVelocity <= 0.0D) {
            return 0.0D;
        }
        return exhaustVelocity * Math.log1p(fuelMassKg / dryMassKg);
    }

    /**
     * 逐段点火后总共需要烧掉多少推进剂质量（kg）。
     *
     * @return 需要的质量；燃料不足（不可能完成）时返回 {@link Double#NaN}
     */
    public static double requiredPropellantKg(double dryMassKg, double fuelMassKg, double exhaustVelocity,
                                              double... deltaVLegs) {
        if (exhaustVelocity <= 0.0D) {
            return Double.NaN;
        }
        double remaining = fuelMassKg;
        double initial = fuelMassKg;
        for (double deltaV : deltaVLegs) {
            if (deltaV <= 0.0D) {
                continue;
            }
            double burned = (dryMassKg + remaining) * (1.0D - Math.exp(-deltaV / exhaustVelocity));
            if (burned > remaining) {
                return Double.NaN;
            }
            remaining -= burned;
        }
        return initial - remaining;
    }

    /** 质量 → 体积（mB）。 */
    public static long volumeMbForMass(double massKg, @Nullable RocketFuelTypes.RocketFuelType fuel) {
        if (fuel == null || massKg <= 0.0D) {
            return 0L;
        }
        return (long) Math.ceil(massKg / fuel.massKgPerBucket() * 1000.0D);
    }

    /** 体积 → 质量（kg）。 */
    public static double massKgForVolume(long volumeMb, @Nullable RocketFuelTypes.RocketFuelType fuel) {
        if (fuel == null || volumeMb <= 0L) {
            return 0.0D;
        }
        return volumeMb / 1000.0D * fuel.massKgPerBucket();
    }
}
