package com.ctnh.ctnhastral.data.worldgen.biome;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class MoonSurfaceBiomeManager extends BiomeManager {

    private static final int CUBE_OFFSET = 2;
    private static final int CUBES_PER_AXIS = QuartPos.fromSection(1) + 1;
    private static final int CORNERS_PER_AXIS = CUBES_PER_AXIS + 1;
    private static final Object MIXED = new Object();

    private final BiomeManager original;
    private final int minQuartX;
    private final int minQuartY;
    private final int minQuartZ;
    private final Object[] cubes;
    private final Holder<Biome>[] corners;

    @SuppressWarnings("unchecked")
    public MoonSurfaceBiomeManager(BiomeManager original, ChunkAccess chunk) {
        super(original::getNoiseBiomeAtQuart, 0);
        this.original = original;
        minQuartX = QuartPos.fromBlock(chunk.getPos().getMinBlockX() - CUBE_OFFSET);
        minQuartZ = QuartPos.fromBlock(chunk.getPos().getMinBlockZ() - CUBE_OFFSET);
        minQuartY = QuartPos.fromBlock(Math.min(0, chunk.getMinBuildHeight()) - CUBE_OFFSET);
        int maxQuartY = QuartPos.fromBlock(Math.max(0, chunk.getMaxBuildHeight()) - CUBE_OFFSET);
        int layers = maxQuartY - minQuartY + 1;
        cubes = new Object[layers * CUBES_PER_AXIS * CUBES_PER_AXIS];
        corners = (Holder<Biome>[]) new Holder<?>[(layers + 1) * CORNERS_PER_AXIS * CORNERS_PER_AXIS];
    }

    @Override
    @SuppressWarnings("unchecked")
    public Holder<Biome> getBiome(BlockPos pos) {
        int x = QuartPos.fromBlock(pos.getX() - CUBE_OFFSET) - minQuartX;
        int y = QuartPos.fromBlock(pos.getY() - CUBE_OFFSET) - minQuartY;
        int z = QuartPos.fromBlock(pos.getZ() - CUBE_OFFSET) - minQuartZ;
        int index = (y * CUBES_PER_AXIS + z) * CUBES_PER_AXIS + x;
        Object result = cubes[index];
        if (result == null) {
            result = classifyCube(x, y, z);
            cubes[index] = result;
        }
        return result == MIXED ? original.getBiome(pos) : (Holder<Biome>) result;
    }

    private Object classifyCube(int x, int y, int z) {
        Holder<Biome> first = corner(x, y, z);
        for (int i = 1; i < 8; i++) {
            if (corner(x + (i >> 2), y + ((i >> 1) & 1), z + (i & 1)) != first) return MIXED;
        }
        return first;
    }

    private Holder<Biome> corner(int x, int y, int z) {
        int index = (y * CORNERS_PER_AXIS + z) * CORNERS_PER_AXIS + x;
        Holder<Biome> biome = corners[index];
        if (biome == null) {
            biome = original.getNoiseBiomeAtQuart(x + minQuartX, y + minQuartY, z + minQuartZ);
            corners[index] = biome;
        }
        return biome;
    }
}
