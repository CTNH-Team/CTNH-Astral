package com.ctnh.ctnhastral.common.ore;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.util.StringRepresentable;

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
    SALT("盐", () -> GTMaterials.Salt);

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

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
