package com.ctnh.ctnhastral.common.ore;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum OreGrade implements StringRepresentable {

    POOR("贫瘠", 1),
    NORMAL("", 2),
    RICH("富集", 3),
    BEDROCK("基岩", 0),
    DEPLETED("枯竭基岩", 0);

    private final String chinese;
    private final int crushedCount;

    OreGrade(String chinese, int crushedCount) {
        this.chinese = chinese;
        this.crushedCount = crushedCount;
    }

    public String chinese() {
        return chinese;
    }

    public int crushedCount() {
        return crushedCount;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
