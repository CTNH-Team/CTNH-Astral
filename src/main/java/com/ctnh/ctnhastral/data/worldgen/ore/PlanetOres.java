package com.ctnh.ctnhastral.data.worldgen.ore;

import com.gregtechceu.gtceu.common.data.GTMaterialBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.common.ore.MoonVein;
import com.ctnh.ctnhastral.common.ore.OreGrade;
import com.ctnh.ctnhastral.common.ore.OreKind;
import com.ctnh.ctnhastral.common.ore.PlanetReserves;
import com.ctnh.ctnhastral.data.worldgen.WorldgenKeys.Biomes;
import com.ctnh.ctnhastral.data.worldgen.WorldgenKeys.Dimensions;
import com.ctnh.ctnhastral.data.worldgen.biome.MoonBiomeSource;
import com.ctnh.ctnhastral.data.worldgen.terrain.TerrainNoise;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreBlocks;

import static com.ctnh.ctnhastral.common.ore.MoonVein.*;

/** One deposit plan per footprint. Only the decorated chunk is read or modified. */
@Mod.EventBusSubscriber(modid = CTNHAstral.MODID)
public final class PlanetOres {

    private PlanetOres() {}

    public static boolean isMoon(Level level) {
        return level.dimension().location().equals(Dimensions.MOON.location());
    }

    public static PlanetVeinLayout.Site site(ServerLevel level, int chunkX, int chunkZ) {
        if (!isMoon(level)) return null;
        long seed = level.getSeed() ^ TerrainNoise.mix(Dimensions.MOON.location().hashCode());
        return new PlanetVeinLayout(seed).at(chunkX, chunkZ);
    }

    private static MoonVein vein(Holder<Biome> biome, long id) {
        if (biome.is(Biomes.MOON_LAVA_TUBES)) return MAGNETITE_ILMENITE_COPPER;
        if (biome.is(Biomes.MOON_BASALT_PLATEAU)) return ILMENITE_MAGNETITE_IRON;
        if (biome.is(Biomes.MOON_SILICON_PLAINS) || biome.is(Biomes.MOONLIGHT_DESERT))
            return QUARTZ_COPPER_GOLD;
        if (biome.is(Biomes.MOON_SHADOW_ICEFIELD)) return SALT_QUARTZ_IRON;
        if (biome.is(Biomes.MOON_CRATER)) return IRON_MAGNETITE_GOLD;
        if (biome.is(Biomes.MOON_HIGHLANDS)) return HEMATITE_QUARTZ_ILMENITE;
        if (biome.is(Biomes.MOON_CANYON)) return COPPER_HEMATITE_GOLD;
        return TerrainNoise.unit(id + 41) < .5 ? IRON_COPPER_GOLD : COPPER_QUARTZ_IRON;
    }

    public record Plan(int center, MoonVein vein) {}

    public static Plan plan(ServerLevel level, PlanetVeinLayout.Site site) {
        int cx = site.minChunkX() * 16 + site.size() * 8, cz = site.minChunkZ() * 16 + site.size() * 8;
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        var random = source.randomState();
        int bottom = level.getMinBuildHeight();
        int surface = generator.getBaseHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
        // Use the same native height in all chunks, including when the center isn't loaded yet.
        double depth = TerrainNoise.unit(site.id() + 40);
        int center = surface - (depth < .15 ? 1 : 6 + (int) (depth * (surface - bottom - 24)));
        if (generator.getBiomeSource() instanceof MoonBiomeSource moon) {
            int floor = moon.geology().tubeFloor(cx, cz);
            if (floor != Integer.MAX_VALUE) center = floor + 1;
        }
        center = Math.max(bottom + 16, center);
        var biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(cx), QuartPos.fromBlock(center),
                QuartPos.fromBlock(cz), random.sampler());
        return new Plan(center, vein(biome, site.id()));
    }

    @SubscribeEvent
    public static void upgradeBedrock(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isMoon(level) ||
                !(event.getChunk() instanceof LevelChunk chunk) ||
                !chunk.getSection(0).maybeHas(AstralOreBlocks::legacyBedrock))
            return;
        var cp = chunk.getPos();
        var site = site(level, cp.x, cp.z);
        if (site == null || !site.hasBedrock() || site.bedrockChunkX() != cp.x || site.bedrockChunkZ() != cp.z) return;
        upgradeBedrock(chunk, site, plan(level, site).vein());
    }

    // Only swap solid, unbreakable markers. Do not regenerate ore, recount stock or load neighbors.
    static void upgradeBedrock(ChunkAccess chunk, PlanetVeinLayout.Site site, MoonVein vein) {
        var section = chunk.getSection(0);
        var cp = chunk.getPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                var old = section.getBlockState(x, 0, z);
                int bx = cp.getMinBlockX() + x, bz = cp.getMinBlockZ() + z;
                if (!AstralOreBlocks.legacyBedrock(old) || !site.bedrock(bx, bz)) continue;
                var next = AstralOreBlocks.bedrock(vein, site.id(), bx, bz);
                if (AstralOreBlocks.grade(old) == OreGrade.DEPLETED) next = AstralOreBlocks.depleted(next);
                section.setBlockState(x, 0, z, next);
                chunk.setUnsaved(true);
            }
        }
    }

    public static void generate(WorldGenLevel world, ChunkAccess chunk) {
        var level = world.getLevel();
        var cp = chunk.getPos();
        var site = site(level, cp.x, cp.z);
        if (site == null) return;
        var plan = plan(level, site);
        var vein = plan.vein();

        int[] counts = new int[OreKind.values().length * 3];
        boolean rooted = mineralize(chunk, site, plan.center(), vein, counts);
        PlanetReserves.record(level, site.id(), cp.x, cp.z, counts, rooted);
        if (java.util.Arrays.stream(counts).sum() > 0) indicate(world, chunk, vein, site.id());
    }

    static boolean mineralize(ChunkAccess chunk, PlanetVeinLayout.Site site, int center, MoonVein vein, int[] counts) {
        var cp = chunk.getPos();
        int bottom = chunk.getMinBuildHeight();
        var pos = new BlockPos.MutableBlockPos();
        int min = site.hasBedrock() ? bottom + 1 : Math.max(bottom + 1, center - 18);
        int max = Math.min(center + 18, chunk.getMaxBuildHeight() - 1);
        boolean rooted = false;
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) {
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                for (int y = min; y <= max; y++) {
                    var sample = site.sample(x, y, z, center, bottom);
                    if (sample == null) continue;
                    var host = chunk.getBlockState(pos.set(x, y, z));
                    if (host.isAir() || !host.getFluidState().isEmpty() || host.hasBlockEntity()) continue;
                    var kind = vein.select(sample);
                    var ore = AstralOreBlocks.ore(host, kind, sample.grade());
                    if (ore == null) continue;
                    chunk.setBlockState(pos, ore, false);
                    counts[kind.ordinal() * 3 + sample.grade().ordinal()]++;
                }
                if (site.bedrock(x, z) && chunk.getBlockState(pos.set(x, bottom, z)).is(Blocks.BEDROCK)) {
                    chunk.setBlockState(pos, AstralOreBlocks.bedrock(vein, site.id(), x, z), false);
                    rooted = true;
                }
            }
        }
        return rooted;
    }

    private static void indicate(WorldGenLevel world, ChunkAccess chunk, MoonVein vein, long id) {
        var cp = chunk.getPos();
        long key = TerrainNoise.mix(id ^ cp.toLong());
        if (TerrainNoise.unit(key) > .6) return;
        var kind = TerrainNoise.unit(key + 1) < .8 ? vein.minerals.get(0) : vein.minerals.get(1);
        var rock = GTMaterialBlocks.SURFACE_ROCK_BLOCKS.get(kind.material());
        if (rock == null) return;
        var state = rock.getDefaultState();
        for (int i = 0; i < 4; i++) {
            int x = cp.getMinBlockX() + 1 + (int) (TerrainNoise.unit(key + 2 + 2 * i) * 14);
            int z = cp.getMinBlockZ() + 1 + (int) (TerrainNoise.unit(key + 3 + 2 * i) * 14);
            int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) + 1;
            var pos = new BlockPos(x, y, z);
            if (!chunk.isOutsideBuildHeight(y) && chunk.getBlockState(pos).isAir() && state.canSurvive(world, pos)) {
                chunk.setBlockState(pos, state, false);
                break;
            }
        }
    }
}
