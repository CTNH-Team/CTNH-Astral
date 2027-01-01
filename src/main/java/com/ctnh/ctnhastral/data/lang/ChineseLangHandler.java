package com.ctnh.ctnhastral.data.lang;

import com.ctnh.ctnhastral.data.CAEnchantments;
import tech.vixhentx.mcmod.ctnhlib.registrate.lang.RegistrateCNLangProvider;

public class ChineseLangHandler {

    public static void init(RegistrateCNLangProvider provider) {
        provider.add("emi.ctnhastral.vein.both", "浅层、深层");
        provider.add("emi.ctnhastral.vein.deep", "深层");
        provider.add("emi.ctnhastral.vein.tube", "熔管底部附近");
        provider.add("emi.ctnhastral.vein.deep_bedrock", "基岩矿：仅深层可能");
        provider.add("emi.ctnhastral.vein.bedrock", "基岩矿：可能生成");
        provider.add("biome.ctnhastral.moon_crater", "月球环形山");
        provider.add("biome.ctnhastral.moon_canyon", "月痕峡谷");
        provider.add("biome.ctnhastral.moon_shadow_icefield", "永影冰原");
        provider.add("biome.ctnhastral.moon_highlands", "月球高地");
        provider.add("biome.ctnhastral.moon_wasteland", "月球荒原");
        provider.add("biome.ctnhastral.moon_silicon_plains", "硅晶平原");
        provider.add("biome.ctnhastral.moon_basalt_plateau", "玄武岩台地");
        provider.add("biome.ctnhastral.moon_lava_tubes", "月下熔管");
        provider.add("structure.ctnhastral.moon_subsurface_sea", "月下盐海");
        provider.add("biome.ctnhastral.moonlight_desert", "月光沙漠");
        provider.add("gas.ctnhastral.oxygen", "氧气");
        provider.add("gas.ctnhastral.nitrogen", "氮气");
        provider.add("gas.ctnhastral.carbon_dioxide", "二氧化碳");
        provider.addEnchantment(CAEnchantments.VACUUM_SEAL, "真空密封");
        provider.add("enchantment.ctnhastral.vacuum_seal.desc", "使你不再受到真空的伤害。注：必须所有装备均拥有该附魔");
        provider.add("celestial_body.ctnhastral.sol", "太阳");
        provider.add("celestial_body.ctnhastral.sol.desc", "太阳系的恒星");
        provider.add("celestial_body.ctnhastral.earth", "地球");
        provider.add("celestial_body.ctnhastral.earth.desc", "拥有可呼吸大气层的家园");
        provider.add("celestial_body.ctnhastral.moon", "月球");
        provider.add("celestial_body.ctnhastral.moon.desc", "没有天然氧气的岩质卫星");
        provider.add("celestial_body.ctnhastral.mars", "火星");
        provider.add("celestial_body.ctnhastral.mars.desc", "寒冷而稀薄的红色行星");
        provider.add("celestial_body.ctnhastral.venus", "金星");
        provider.add("celestial_body.ctnhastral.venus.desc", "高温高压的行星");
        provider.add("celestial_body.ctnhastral.astral_planet", "星辉行星");
        provider.add("celestial_body.ctnhastral.astral_planet.desc", "远离太阳系的星辉世界");
        provider.add("celestial_body.ctnhastral.astral_orbit", "星辉轨道");
        provider.add("celestial_body.ctnhastral.astral_orbit.desc", "星辉行星外的轨道空间");
        provider.add("gui.ctnhastral.celestial_map", "星图");
        provider.add("gui.ctnhastral.celestial_map.origin", "当前位置：%s");
        provider.add("gui.ctnhastral.celestial_map.origin_unknown", "当前位置：未知");
        provider.add("gui.ctnhastral.celestial_map.select", "选择目的地，再点击前往");
        provider.add("gui.ctnhastral.celestial_map.travel", "前往");
        provider.add("gui.ctnhastral.celestial_map.travelling", "正在前往…");
        provider.add("gui.ctnhastral.celestial_map.land_here", "返回本星球地表降落（无需额外燃料）");
        provider.add("gui.ctnhastral.celestial_map.unavailable", "此天体无法前往");
        provider.add("gui.ctnhastral.celestial_map.fuel", "所需燃料：%s mB / 剩余：%s mB");
        provider.add("gui.ctnhastral.celestial_map.insufficient_fuel", "无法到达：需要 %s mB，剩余 %s mB");
        provider.add("gui.ctnhastral.celestial_map.delta_v", "所需 Δv：%s m/s（推荐燃料 %s 级）");
        provider.add("message.ctnhastral.invalid_destination", "目的地无效，或星图已失效");
        provider.add("gtceu.medical_condition.hypoxia_mild", "轻度缺氧");
        provider.add("gtceu.medical_condition.hypoxia_severe", "重度缺氧");
        provider.add("gtceu.medical_condition.hypothermia", "失温");
        provider.add("gtceu.medical_condition.hyperthermia", "热射病");
        provider.add("death.attack.gtceu.medical_condition/hypoxia_mild", "%1$s 因缺氧而窒息");
        provider.add("death.attack.gtceu.medical_condition/hypoxia_severe", "%1$s 在严重缺氧中失去了意识");
        provider.add("death.attack.gtceu.medical_condition/hypothermia", "%1$s 在严寒中失去了体温");
        provider.add("death.attack.gtceu.medical_condition/hyperthermia", "%1$s 在酷热中中暑身亡");
    }
}
