package com.ctnh.ctnhastral.common.ore;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.util.StringRepresentable;

import com.ctnh.ctnhastral.data.CAMaterials;

import java.util.Locale;
import java.util.function.Supplier;

/** Material registration runs after block registration. Resolve the GT material only when needed. */
public enum OreKind implements StringRepresentable {

    ILMENITE("钛铁矿", () -> GTMaterials.Ilmenite),
    MAGNETITE("磁铁矿", () -> GTMaterials.Magnetite),
    HEMATITE("赤铁矿", () -> GTMaterials.Hematite),
    GOLD("金", () -> GTMaterials.Gold),
    COPPER("铜", () -> GTMaterials.Copper),
    IRON("铁", () -> GTMaterials.Iron),
    QUARTZ("石英", () -> GTMaterials.NetherQuartz),
    SALT("盐", () -> GTMaterials.Salt),

    ANORTHITE("钙长石", () -> CAMaterials.Anorthite),
    ENSTATITE("顽火辉石", () -> CAMaterials.Enstatite),
    DIOPSIDE("透辉石", () -> CAMaterials.Diopside),
    SPINEL("镁铝尖晶石", () -> CAMaterials.Spinel),
    TROILITE("陨硫铁", () -> CAMaterials.Troilite),
    KAMACITE("铁纹石", () -> CAMaterials.Kamacite),
    TAENITE("镍纹石", () -> CAMaterials.Taenite),
    LUNAR_SILICON_CRYSTAL("硅晶矿", () -> CAMaterials.LunarSiliconCrystal),
    ARMALCOLITE("镁铁钛矿", () -> CAMaterials.Armalcolite),
    TRANQUILLITYITE("静海石", () -> CAMaterials.Tranquillityite),
    CHANGESITE("嫦娥石", () -> CAMaterials.Changesite),
    ZIRCON("锆石", () -> CAMaterials.Zircon),
    METEORIC_TROILITE("陨硫铁镍", () -> CAMaterials.MeteoricTroilite),
    FERROSILITE("铁辉石", () -> GTMaterials.Ferrosilite),
    POTASSIUM_FELDSPAR("钾长石", () -> GTMaterials.PotassiumFeldspar),
    NICKEL("镍", () -> GTMaterials.Nickel),
    OLIVINE("橄榄石", () -> GTMaterials.Olivine),
    CHROMITE("铬铁矿", () -> GTMaterials.Chromite),
    QUARTZITE("石英岩", () -> GTMaterials.Quartzite),
    MONAZITE("独居石", () -> GTMaterials.Monazite),
    BASTNASITE("氟碳铈矿", () -> GTMaterials.Bastnasite),
    APATITE("磷灰石", () -> GTMaterials.Apatite),
    COOPERITE("谢尔顿矿", () -> GTMaterials.Cooperite),
    PLATINUM("铂", () -> GTMaterials.Platinum);

    private final String chinese;
    private final Supplier<Material> material;

    OreKind(String chinese, Supplier<Material> material) {
        this.chinese = chinese;
        this.material = material;
    }

    public Material material() {
        return material.get();
    }

    public String chinese() {
        return chinese;
    }

    public boolean hasLegacyBedrock() {
        return switch (this) {
            case ILMENITE, MAGNETITE, HEMATITE, GOLD, COPPER, IRON, QUARTZ, SALT -> true;
            default -> false;
        };
    }

    @Override
    public String getSerializedName() {
        // Preserve block IDs and reserve keys; GTM already owns the plain stone ore IDs.
        String id = name().toLowerCase(Locale.ROOT);
        return hasLegacyBedrock() ? id : "moon_" + id;
    }
}
