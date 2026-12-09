package com.ctnh.ctnhastral.common.medical;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

import com.ctnh.ctnhastral.common.environment.PlanetEnvironmentService;
import com.ctnh.ctnhastral.registry.CAEnvironments;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.radiation.CTNHRadiation;

/**
 * 把 Astral 的行星/轨道辐射接入 CTNH-Lib 辐射引擎（本底 provider）。
 *
 * <p>
 * 方向：Astral → 引擎，单向。引擎不认识 Astral，也不认识 {@code ctnhastral:radiation} 这个环境类型；
 * Astral 只负责"某个位置的太空本底是多少 Sv/h"。这样太空本底、背包辐射与世界源（后续）会在引擎里
 * 相加成一份剂量，而不是各算一套再重复扣血。
 *
 * <p>
 * <b>刻意返回 null 的情况</b>：环境辐射为 0（主世界/下界/末地/未登记维度）时不表态，让引擎的全局本底
 * 继续生效——Astral 只声明"太空有额外辐射"，不负责定义地球天然本底。
 * 有辐射的位置若上方存在非空气方块，则返回 0，遮挡星球本底且不回退到引擎默认值。
 *
 * <p>
 * 换算系数见 {@link #SV_PER_HOUR_PER_RAD}：与接入前的旧行为等致死时间对齐，迁移不改变难度。
 */
public final class AstralRadiationBackground {

    /**
     * {@code Radiation.rate()}（rad/s，Astral 的规格单位）→ 引擎的 Sv/h。
     *
     * <p>
     * 旧行为：每 {@code DAMAGE_INTERVAL = 40} tick 给 CARCINOGEN 加 {@code rate × 20 × 0.2} 进度，
     * 即 {@code rate × 2} 每秒 ⇒ rate = 1.0 时 {@code 20000 / 2 = 10000 s} 满进度。
     *
     * <p>
     * 引擎侧：满进度 = {@code svPerFullProgression}（默认 8 Sv）⇒ 1 rad/s 需要 8 Sv / 10000 s ≈ 2.88 Sv/h。
     * 用这个系数，月球（0.2）≈ 0.576 Sv/h，满进度仍需约 13.9 h，与迁移前一致；想调难度优先改引擎的
     * {@code svPerFullProgression}，不要在这里再叠一个魔数。
     */
    private static final double SV_PER_HOUR_PER_RAD = 2.88D;

    /**
     * 优先级高于引擎默认值（0），低于未来的"极强局部源"（后续世界源层会用更高的优先级）。
     */
    private static final int PRIORITY = 100;

    private AstralRadiationBackground() {}

    /** 由 {@code CommonProxy.init()} 在 {@code CAEnvironments.init()} 之后调用一次。 */
    public static void register() {
        CTNHRadiation.registerBackground(PRIORITY, AstralRadiationBackground::svPerHour);
    }

    @Nullable
    private static Double svPerHour(ServerLevel level, BlockPos pos, @Nullable ResourceKey<Biome> biome) {
        float rate = PlanetEnvironmentService.getEnvironment(level, pos).get(CAEnvironments.RADIATION).rate();
        if (!(rate > 0.0F)) return null;
        // WORLD_SURFACE 包含透明方块与流体；不依赖天光，适用于无天光的星球/轨道。
        // 高度图返回最高非空气方块上方的 Y；查询位置自身不算头顶遮挡。
        // 必须返回 0 而非 null，防止引擎回退到默认本底。
        if (level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) > pos.getY() + 1) {
            return 0.0D;
        }
        return (double) rate * SV_PER_HOUR_PER_RAD;
    }
}
