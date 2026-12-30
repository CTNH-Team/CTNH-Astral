package com.ctnh.ctnhastral.common.ore;

import com.ctnh.ctnhastral.data.worldgen.ore.PlanetVeinLayout;
import com.ctnh.ctnhastral.data.worldgen.terrain.TerrainNoise;

import java.util.List;
import java.util.Locale;

import static com.ctnh.ctnhastral.common.ore.OreKind.*;

/** A vein type describes the assemblage. Each occurrence has its own Site.id and reserve. */
public enum MoonVein {

    MAGNETITE_ILMENITE_COPPER("磁铁矿·钛铁矿·铜", MAGNETITE, ILMENITE, COPPER),
    ILMENITE_MAGNETITE_IRON("钛铁矿·磁铁矿·铁", ILMENITE, MAGNETITE, IRON),
    QUARTZ_COPPER_GOLD("石英·铜·金", QUARTZ, COPPER, GOLD),
    SALT_QUARTZ_IRON("盐·石英·铁", SALT, QUARTZ, IRON),
    IRON_MAGNETITE_GOLD("铁·磁铁矿·金", IRON, MAGNETITE, GOLD),
    HEMATITE_QUARTZ_ILMENITE("赤铁矿·石英·钛铁矿", HEMATITE, QUARTZ, ILMENITE),
    COPPER_HEMATITE_GOLD("铜·赤铁矿·金", COPPER, HEMATITE, GOLD),
    IRON_COPPER_GOLD("铁·铜·金", IRON, COPPER, GOLD),
    COPPER_QUARTZ_IRON("铜·石英·铁", COPPER, QUARTZ, IRON);

    public final String chinese;
    public final String id;
    public final List<OreKind> minerals;

    MoonVein(String name, OreKind primary, OreKind secondary, OreKind trace) {
        chinese = name + "矿脉";
        id = name().toLowerCase(Locale.ROOT) + "_vein";
        minerals = List.of(primary, secondary, trace);
    }

    public OreKind select(PlanetVeinLayout.Sample sample) {
        int main = switch (sample.grade()) {
            case RICH -> 80;
            case NORMAL -> 60;
            default -> 45;
        };
        return minerals.get(sample.roll() < main ? 0 : sample.roll() < 90 ? 1 : 2);
    }

    // Only the surface appearance varies. The guaranteed inner disk exposes all three inclusions.
    public OreKind inclusion(long siteId, int x, int z) {
        int dx = (x & 15) - 7, dz = (z & 15) - 7;
        if (dz == 0 && dx >= -1 && dx <= 1) return minerals.get(dx + 1);
        double roll = TerrainNoise.unit(siteId ^ ((long) x << 32) ^ (z & 0xffffffffL));
        return minerals.get(roll < .60 ? 0 : roll < .90 ? 1 : 2);
    }
}
