package com.ctnh.ctnhastral.data.worldgen.ore;

import com.gregtechceu.gtceu.common.data.GTMaterialBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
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

/** One deposit plan per footprint. Only the decorated chunk is read or modified. */
@Mod.EventBusSubscriber(modid = CTNHAstral.MODID)
public final class PlanetOres {

    private PlanetOres() {}

    public static boolean isMoon(Level level) {
        return level.dimension().location().equals(Dimensions.MOON.location());
    }

    private static PlanetVeinLayout layout(ServerLevel level) {
        long seed = level.getSeed() ^ TerrainNoise.mix(Dimensions.MOON.location().hashCode());
        return new PlanetVeinLayout(seed);
    }

    public static PlanetVeinLayout.Site site(ServerLevel level, int chunkX, int chunkZ) {
        return isMoon(level) ? layout(level).at(chunkX, chunkZ) : null;
    }

    public static PlanetVeinLayout.Site shallowSite(ServerLevel level, int chunkX, int chunkZ) {
        return isMoon(level) ? layout(level).shallowAt(chunkX, chunkZ) : null;
    }

    public record Plan(int center, MoonVein vein) {}

    public static Plan plan(ServerLevel level, PlanetVeinLayout.Site site) {
        int cx = site.minChunkX() * 16 + site.size() * 8, cz = site.minChunkZ() * 16 + site.size() * 8;
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        var random = source.randomState();
        int bottom = level.getMinBuildHeight();
        var biomes = generator.getBiomeSource();
        int surface = biomes instanceof MoonBiomeSource moon ? (int) Math.floor(moon.terrainFloor(cx, cz)) :
                generator.getBaseHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
        int qx = QuartPos.fromBlock(cx), qz = QuartPos.fromBlock(cz);
        if (site.shallow()) {
            var biome = biomes.getNoiseBiome(qx, QuartPos.fromBlock(surface), qz, random.sampler());
            if (biomes instanceof MoonBiomeSource moon && biome.is(Biomes.MOON_SHADOW_ICEFIELD))
                surface -= moon.geology().ice().settings().iceThickness();
            var deep = site(level, site.minChunkX(), site.minChunkZ());
            var below = deep == null ? null : plan(level, deep).vein();
            return new Plan(site.centerY(surface, bottom), MoonVein.shallow(biome, site.id(), below));
        }
        int center = site.centerY(surface, bottom);
        if (biomes instanceof MoonBiomeSource moon) {
            int floor = moon.geology().tubeFloor(cx, cz);
            if (floor != Integer.MAX_VALUE) center = floor + 1;
        }
        center = Math.max(bottom + 16, center);
        var biome = biomes.getNoiseBiome(qx, QuartPos.fromBlock(center), qz, random.sampler());
        return new Plan(center, MoonVein.choose(biome, site.id(), site.size()));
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
        var deep = site(level, cp.x, cp.z);
        var shallow = shallowSite(level, cp.x, cp.z);
        int ceiling = chunk.getMinBuildHeight() + 8;
        if (deep != null) {
            var plan = plan(level, deep);
            generateLayer(world, chunk, deep, plan);
            ceiling = plan.center() + 18;
        }
        if (shallow != null) {
            var plan = plan(level, shallow);
            // Leave intact rock between layers even at steep cliffs and collapsed lava tubes.
            if (plan.center() - 4 > ceiling + 2) generateLayer(world, chunk, shallow, plan);
        }
    }

    private static void generateLayer(WorldGenLevel world, ChunkAccess chunk, PlanetVeinLayout.Site site, Plan plan) {
        var level = world.getLevel();
        var cp = chunk.getPos();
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
        int radius = site.shallow() ? 4 : 18;
        int min = site.hasBedrock() ? bottom + 1 : Math.max(bottom + 1, center - radius);
        int max = Math.min(center + radius, chunk.getMaxBuildHeight() - 1);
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
