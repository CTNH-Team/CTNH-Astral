package com.ctnh.ctnhastral.common.space;

/**
 * 星图等级基线（设计基准，改动请同步 {@code CACelestialBodies} 与燃料标签）。
 *
 * <p>
 * tier 是<b>内容阶段的推荐档位</b>，不是放行条件：能不能去某颗星球完全由"转移 + 降落"的 Δv 需求
 * 与手头燃料（热值 / 发动机）决定。tier 只用于在星图上提示"这个距离大概需要哪一档燃料"，
 * 以及规划后续燃料 / 天体内容。
 * </p>
 *
 * <pre>
 * tier 1  月球
 * tier 2  火星
 * tier 3  金星、水星
 * tier 4  木星、土星
 * tier 5  星辉行星、霜原星（跨星系）
 * </pre>
 */
public final class CASpaceTiers {

    public static final int MOON = 1;
    public static final int MARS = 2;
    public static final int VENUS = 3;
    public static final int MERCURY = 3;
    public static final int JUPITER = 4;
    public static final int SATURN = 4;
    /** 星辉行星，需要跨星系能力。 */
    public static final int ASTRAL = 5;
    /** 霜原星，需要跨星系能力。 */
    public static final int GLACIO = 5;

    /** 燃料等级上限（= 最高推荐档位）。 */
    public static final int MAX_TIER = ASTRAL;

    private CASpaceTiers() {}
}
