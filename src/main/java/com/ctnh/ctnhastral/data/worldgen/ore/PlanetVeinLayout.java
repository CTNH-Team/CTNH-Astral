package com.ctnh.ctnhastral.data.worldgen.ore;

import com.ctnh.ctnhastral.common.ore.OreGrade;

import static com.ctnh.ctnhastral.data.worldgen.terrain.TerrainNoise.*;

/** Pure world-coordinate sampling. No discovery order, chunk loads or shared random stream. */
public final class PlanetVeinLayout {

    private static final int WINDOW = 4;
    private static final int STRIDE = 7;
    private static final int GAP = 2;
    private static final int SHIFT = STRIDE / 2;
    private final long seed;

    public PlanetVeinLayout(long seed) {
        this.seed = mix(seed ^ 0x41535452414C4F52L);
    }

    /** Independent 1-chunk pockets. Even opposite offsets leave two clear chunks between pockets. */
    public Site shallowAt(int chunkX, int chunkZ) {
        int stride = GAP + 2;
        int row = Math.floorDiv(chunkZ, stride);
        int offset = (int) (unit(seed ^ row ^ 0x5348414C4CL) * stride);
        int col = Math.floorDiv(chunkX - offset, stride);
        long id = mix(seed ^ ((long) col << 32) ^ (row & 0xffffffffL) ^ (1L << 61));
        int x = col * stride + offset + (int) (unit(id + 2) * 2);
        int z = row * stride + (int) (unit(id + 3) * 2);
        if (x != chunkX || z != chunkZ || unit(id + 1) >= .8) return null;
        return new Site(id, x, z, 1, false, x, z, true);
    }

    /** Keep existing sites and their reserve IDs. A second, offset grid fills only eligible gaps. */
    public Site at(int chunkX, int chunkZ) {
        Site original = candidate(chunkX, chunkZ, 0);
        if (original.contains(chunkX, chunkZ)) return original;
        Site extra = candidate(chunkX, chunkZ, SHIFT);
        if (!extra.contains(chunkX, chunkZ)) return null;

        // The expanded footprint spans at most seven chunks, so its corners cover every
        // original grid cell it touches, even when adjacent rows have different offsets.
        int left = extra.minChunkX - GAP, right = extra.minChunkX + extra.size - 1 + GAP;
        int top = extra.minChunkZ - GAP, bottom = extra.minChunkZ + extra.size - 1 + GAP;
        if (candidate(left, top, 0).intersects(left, top, right, bottom) ||
                candidate(right, top, 0).intersects(left, top, right, bottom) ||
                candidate(left, bottom, 0).intersects(left, top, right, bottom) ||
                candidate(right, bottom, 0).intersects(left, top, right, bottom))
            return null;
        return extra;
    }

    private Site candidate(int chunkX, int chunkZ, int shift) {
        int row = Math.floorDiv(chunkZ - shift, STRIDE);
        int offset = (int) (unit(seed + row) * STRIDE) + shift;
        int col = Math.floorDiv(chunkX - offset, STRIDE);
        // Flip a column bit outside the playable world so extra deposits cannot reuse old IDs.
        long id = mix(seed ^ ((long) col << 32) ^ (row & 0xffffffffL) ^ (shift == 0 ? 0 : 1L << 62));
        double rarity = unit(id + 1);
        // Larger footprints fit fewer gaps. Weight candidates to retain 55/35/10 after rejection.
        int size = shift == 0 ? (rarity < .55 ? 1 : rarity < .90 ? 2 : 3) :
                (rarity < .36 ? 1 : rarity < .74 ? 2 : 3);
        int positions = WINDOW - size + 1;
        int x = col * STRIDE + offset + (int) (unit(id + 2) * positions);
        int z = row * STRIDE + shift + (int) (unit(id + 3) * positions);
        boolean rooted = unit(id + 4) < (size == 1 ? .10 : size == 2 ? .30 : .65);
        return new Site(id, x, z, size, rooted, x + (int) (unit(id + 5) * size), z + (int) (unit(id + 6) * size),
                false);
    }

    public record Sample(OreGrade grade, int roll) {}

    public record Site(long id, int minChunkX, int minChunkZ, int size, boolean hasBedrock,
                       int bedrockChunkX, int bedrockChunkZ, boolean shallow) {

        public int centerY(int surface, int bottom) {
            double roll = unit(id + 40);
            if (shallow) return surface - 5 - (int) (roll * 11);
            int depth = Math.max(40, (int) ((surface - bottom) * (.32 + .40 * roll)));
            return Math.max(bottom + 16, surface - depth);
        }

        private boolean contains(int x, int z) {
            return intersects(x, z, x, z);
        }

        private boolean intersects(int left, int top, int right, int bottom) {
            return minChunkX <= right && minChunkX + size > left && minChunkZ <= bottom && minChunkZ + size > top;
        }

        /** Shared by the entire site. Only intersect these patches with actual bedrock. */
        public boolean bedrock(int x, int z) {
            if (!hasBedrock || (x >> 4) != bedrockChunkX || (z >> 4) != bedrockChunkZ) return false;
            double dx = (x & 15) - 7.5, dz = (z & 15) - 7.5;
            double radius = 4.4 + 2.7 * noise(id + 7, x / 4.0, z / 4.0) +
                    1.5 * noise(id + 8, x / 2.0, z / 2.0);
            return dx * dx + dz * dz < Math.max(4, radius * radius);
        }

        /** centerY and bedrockY must be site-wide elevations, never taken from the current chunk alone. */
        public Sample sample(int x, int y, int z, int centerY, int bedrockY) {
            double dx = x + .5 - (minChunkX * 16 + size * 8);
            double dz = z + .5 - (minChunkZ * 16 + size * 8);
            if (Math.abs(dx) >= size * 8 || Math.abs(dz) >= size * 8 || y <= bedrockY) return null;
            int dy = y - centerY;
            double thickness = shallow ? 2.5 : size == 1 ? 3.5 : size == 2 ? 6.5 : 11;
            if (dy > thickness * 1.6 || dy < -thickness * 1.6 && !hasBedrock) return null;
            long key = id ^ ((long) x << 32) ^ (z & 0xffffffffL) ^ (y * 0x9E3779B97F4A7C15L);
            if (Math.abs(dy) <= thickness * 1.6) {
                double tilt = noise(id + 9, dx / (size * 6), dz / (size * 6));
                double vertical = dy / thickness + .35 * tilt;
                double radius = size * 7.15;
                double d2 = (dx * dx + dz * dz) / (radius * radius) + vertical * vertical;
                double edge = noise(id + 10, (dx + .6 * dy) / 5, (dz - .5 * dy) / 5);
                d2 /= 1 + .32 * edge;
                double density = .12 + .11 * size + .15 * noise(id + 11, (x - dy) / 4.0, (z + dy) / 4.0);
                if (shallow) density *= .55;
                if (d2 < 1 && unit(key) < density) return mineral(key, grade(d2));
            }
            if (hasBedrock && dy <= 0 && root(dx, dz, -dy, centerY - bedrockY))
                return mineral(key, OreGrade.POOR);
            return null;
        }

        // A shell enclosing fraction f of an ellipsoid has squared radius f^(2/3).
        private OreGrade grade(double d2) {
            if (size == 3 && d2 < .342) return OreGrade.RICH;
            if (size > 1 && d2 < (size == 2 ? .587 : .711)) return OreGrade.NORMAL;
            return OreGrade.POOR;
        }

        private Sample mineral(long key, OreGrade grade) {
            return new Sample(grade, (int) (unit(key + 12) * 100));
        }

        // A narrow winding feeder joins the body to one deposit, flaring out near the bottom.
        private boolean root(double dx, double dz, int depth, int height) {
            double t = (double) depth / height;
            double bend = 4 * t * (1 - t) * size;
            double x = dx - (16 * (bedrockChunkX - minChunkX) + 8 - size * 8) * t;
            double z = dz - (16 * (bedrockChunkZ - minChunkZ) + 8 - size * 8) * t;
            if (Math.abs(x) > bend + 4 || Math.abs(z) > bend + 4) return false;
            x += bend * noise(id + 13, depth / 11.0, 0);
            z += bend * noise(id + 14, depth / 11.0, 0);
            // Widen short, oblique roots so consecutive layers overlap even for a corner deposit.
            double slope = (size - 1) * 8.0 / height;
            double width = 1.15 + .32 * noise(id + 15, depth / 7.0, 0) + .5 * slope + 2.5 * Math.pow(t, 9);
            return x * x + z * z <= width * width;
        }
    }
}
