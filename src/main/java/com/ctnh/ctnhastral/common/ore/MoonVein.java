package com.ctnh.ctnhastral.common.ore;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import com.ctnh.ctnhastral.data.worldgen.WorldgenKeys.Biomes;
import com.ctnh.ctnhastral.data.worldgen.ore.PlanetVeinLayout;
import com.ctnh.ctnhastral.data.worldgen.terrain.TerrainNoise;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** A vein type describes the assemblage. Each occurrence has its own Site.id and reserve. */
public enum MoonVein {

    WASTELAND_ANORTHOSITE(Region.WASTELAND, Type.ANORTHOSITE, 60),
    WASTELAND_PYROXENE(Region.WASTELAND, Type.PYROXENE, 40),
    HIGHLANDS_ANORTHOSITE(Region.HIGHLANDS, Type.ANORTHOSITE, 75),
    HIGHLANDS_PYROXENE(Region.HIGHLANDS, Type.PYROXENE, 20),
    HIGHLANDS_MONAZITE(Region.HIGHLANDS, Type.MONAZITE, 5),
    DESERT_PYROXENE(Region.DESERT, Type.PYROXENE, 65),
    DESERT_ANORTHOSITE(Region.DESERT, Type.ANORTHOSITE, 35),
    PLATEAU_ILMENITE(Region.PLATEAU, Type.MARE_ILMENITE, 60),
    PLATEAU_PYROXENE(Region.PLATEAU, Type.PYROXENE, 35),
    PLATEAU_TRANQUILLITYITE(Region.PLATEAU, Type.TRANQUILLITYITE, 5),
    PLAINS_SILICON(Region.PLAINS, Type.SILICON, 55),
    PLAINS_ANORTHOSITE(Region.PLAINS, Type.ANORTHOSITE, 40),
    PLAINS_MONAZITE(Region.PLAINS, Type.MONAZITE, 5),
    CRATER_TROILITE(Region.CRATER, Type.TROILITE, 65),
    CRATER_METEORITE(Region.CRATER, Type.METEORITE, 34),
    CRATER_CHANGESITE(Region.CRATER, Type.CHANGESITE, 1),
    CANYON_PYROXENE(Region.CANYON, Type.PYROXENE, 60),
    CANYON_CHROMITE(Region.CANYON, Type.CHROMITE, 35),
    CANYON_MONAZITE(Region.CANYON, Type.MONAZITE, 5),
    TUBES_ILMENITE(Region.TUBES, Type.MARE_ILMENITE, 55),
    TUBES_TROILITE(Region.TUBES, Type.TROILITE, 40),
    TUBES_TRANQUILLITYITE(Region.TUBES, Type.TRANQUILLITYITE, 5),
    ICEFIELD_ANORTHOSITE(Region.ICEFIELD, Type.ANORTHOSITE, 70),
    ICEFIELD_TROILITE(Region.ICEFIELD, Type.TROILITE, 30);

    private enum Region {

        WASTELAND(Biomes.MOON_WASTELAND, "荒原", "Wasteland"),
        HIGHLANDS(Biomes.MOON_HIGHLANDS, "高地", "Highlands"),
        DESERT(Biomes.MOONLIGHT_DESERT, "月光沙漠", "Moonlight Desert"),
        PLATEAU(Biomes.MOON_BASALT_PLATEAU, "玄武岩台地", "Basalt Plateau"),
        PLAINS(Biomes.MOON_SILICON_PLAINS, "硅晶平原", "Silicon Plains"),
        CRATER(Biomes.MOON_CRATER, "环形山", "Crater"),
        CANYON(Biomes.MOON_CANYON, "月痕峡谷", "Moonscar Canyon"),
        TUBES(Biomes.MOON_LAVA_TUBES, "地下熔管", "Lava Tubes"),
        ICEFIELD(Biomes.MOON_SHADOW_ICEFIELD, "永影冰原", "Shadowed Icefield");

        final ResourceKey<Biome> key;
        final String chinese;
        final String english;

        Region(ResourceKey<Biome> key, String chinese, String english) {
            this.key = key;
            this.chinese = chinese;
            this.english = english;
        }
    }

    private enum Type {

        ANORTHOSITE("斜长岩", "Anorthosite", 70, 25,
                OreKind.ANORTHITE, OreKind.DIOPSIDE, OreKind.SPINEL),
        PYROXENE("镁铁辉石", "Mafic Pyroxene", 50, 30,
                OreKind.ENSTATITE, OreKind.OLIVINE, OreKind.FERROSILITE),
        MARE_ILMENITE("月海钛铁", "Mare Ilmenite", 65, 30,
                OreKind.ILMENITE, OreKind.FERROSILITE, OreKind.ARMALCOLITE),
        TROILITE("陨硫铁", "Troilite", 60, 30,
                OreKind.TROILITE, OreKind.IRON, OreKind.NICKEL),
        SILICON("硅晶", "Silicon Crystal", 50, 35,
                OreKind.LUNAR_SILICON_CRYSTAL, OreKind.QUARTZITE, OreKind.POTASSIUM_FELDSPAR),
        CHROMITE("铬尖晶石", "Chrome Spinel", 55, 30,
                OreKind.CHROMITE, OreKind.OLIVINE, OreKind.SPINEL),
        METEORITE("陨星", "Meteorite", new int[] { 55, 22, 10, 8, 5 },
                OreKind.KAMACITE, OreKind.METEORIC_TROILITE, OreKind.TAENITE, OreKind.COOPERITE, OreKind.PLATINUM),
        TRANQUILLITYITE("静海", "Tranquillityite", 40, 40,
                OreKind.TRANQUILLITYITE, OreKind.ILMENITE, OreKind.ZIRCON),
        MONAZITE("独居石", "Monazite", 45, 30,
                OreKind.MONAZITE, OreKind.BASTNASITE, OreKind.APATITE),
        CHANGESITE("嫦娥", "Changesite", 55, 30,
                OreKind.APATITE, OreKind.MONAZITE, OreKind.CHANGESITE);

        final String chinese;
        final String english;
        final int[] weights;
        final List<OreKind> minerals;

        Type(String chinese, String english, int primary, int secondary, OreKind main, OreKind second, OreKind trace) {
            this(chinese, english, new int[] { primary, secondary, 100 - primary - secondary }, main, second, trace);
        }

        Type(String chinese, String english, int[] weights, OreKind... minerals) {
            if (weights.length != minerals.length || Arrays.stream(weights).sum() != 100 ||
                    Arrays.stream(weights).anyMatch(w -> w <= 0))
                throw new IllegalArgumentException("Invalid mineral weights for " + english);
            this.chinese = chinese;
            this.english = english;
            this.weights = weights;
            this.minerals = List.of(minerals);
        }
    }

    private final Region region;
    private final Type type;
    private final int weight;
    public final String english;
    public final String chinese;
    public final String id;
    public final List<OreKind> minerals;

    MoonVein(Region region, Type type, int weight) {
        this.region = region;
        this.type = type;
        this.weight = weight;
        chinese = "月球" + region.chinese + type.chinese + "矿脉";
        english = "Moon " + region.english + " " + type.english + " Vein";
        id = "moon_" + name().toLowerCase(Locale.ROOT) + "_vein";
        minerals = type.minerals;
    }

    private static final MoonVein[] VEINS = values();

    public int weight() {
        return weight;
    }

    public int mineralWeight(int index) {
        return type.weights[index];
    }

    public boolean inLavaTube() {
        return region == Region.TUBES;
    }

    public boolean allowsShallow() {
        return weight >= 10 && !inLavaTube();
    }

    public boolean poorOnly() {
        return this == CRATER_CHANGESITE;
    }

    private static Region regionOf(Holder<Biome> biome) {
        for (Region candidate : Region.values()) {
            if (biome.is(candidate.key)) return candidate;
        }
        return Region.WASTELAND;
    }

    /** Only the two common assemblages; keep rare finds underground. */
    public static MoonVein shallow(Holder<Biome> biome, long id, MoonVein below) {
        Region region = regionOf(biome);
        if (region == Region.TUBES) region = Region.PLATEAU;
        int total = 0;
        MoonVein selected = null;
        for (MoonVein vein : VEINS) {
            if (vein.region != region || !vein.allowsShallow() || below != null && vein.type == below.type) continue;
            total += vein.weight;
            if (TerrainNoise.unit(id + 41 + total) * total < vein.weight) selected = vein;
        }
        if (selected == null) throw new IllegalStateException("Missing shallow lunar vein: " + region);
        return selected;
    }

    public static MoonVein choose(Holder<Biome> biome, long id, int size) {
        Region region = regionOf(biome);
        // Layout fixes footprints before biome selection. Reserve the strategic roll for 1x1 sites.
        double roll = TerrainNoise.unit(id + 41) * 100;
        for (MoonVein vein : VEINS) {
            if (vein.region != region) continue;
            // The original layout yields roughly 55% poor sites. Shift only the crater's
            // last boundary to average 1% Changesite across all three footprint sizes.
            if (vein == CRATER_METEORITE) roll -= vein.weight + CRATER_CHANGESITE.weight -
                    (size == 1 ? CRATER_CHANGESITE.weight / .55 : 0);
            else if (vein.poorOnly()) return vein;
            else roll -= vein.weight;
            if (roll < 0) return vein;
        }
        throw new IllegalStateException("Incomplete lunar vein pool: " + region);
    }

    private OreKind mineral(int roll) {
        for (int i = 0; i < minerals.size(); i++) {
            roll -= mineralWeight(i);
            if (roll < 0) return minerals.get(i);
        }
        throw new IllegalArgumentException("Mineral roll outside 0–99");
    }

    public OreKind select(PlanetVeinLayout.Sample sample) {
        return mineral(sample.roll());
    }

    // The guaranteed inner disk exposes every inclusion without splitting the shared reserve.
    public OreKind inclusion(long siteId, int x, int z) {
        int dx = (x & 15) - 7, dz = (z & 15) - 7;
        if (dz == 0 && dx >= -1 && dx <= 1) return minerals.get(dx + 1);
        if (dz == 1 && dx >= 0 && dx < minerals.size() - 3) return minerals.get(dx + 3);
        double roll = TerrainNoise.unit(siteId ^ ((long) x << 32) ^ (z & 0xffffffffL));
        return mineral((int) (roll * 100));
    }
}
