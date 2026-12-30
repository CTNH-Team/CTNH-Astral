package com.ctnh.ctnhastral.data.worldgen.terrain;

import static com.ctnh.ctnhastral.data.worldgen.terrain.TerrainNoise.*;

/** Volcanic surface relief sampled in world coordinates, independent of chunk generation order. */
public final class MoonBasaltPlateau {

    public record Column(int pillar, int flow, int fissure, int anchorX, int anchorZ) {}

    private static final int JOINT_SPACING = 4;
    private static final Column BARE = new Column(0, 0, 0, 0, 0);
    private final long seed;

    public MoonBasaltPlateau(long seed) {
        this.seed = mix(seed ^ 0x424153414C54L);
    }

    public boolean porous(int x, int y, int z) {
        // Tilt the pockets through the shaft so they don't form vertical stripes.
        return noise(seed + 8, (x + .52 * y) / 3.5, (z - .38 * y) / 3.5) +
                .32 * noise(seed + 9, (x - y) / 2.0, (z + y) / 2.0) > .43;
    }

    public Column sample(int x, int z, boolean aboveTube) {
        // Warp a broad sheet into winding tongues, with a narrow hot seam in its interior.
        double dx = x + 35 * noise(seed, x / 95.0, z / 95.0);
        double dz = z + 24 * noise(seed + 1, x / 72.0, z / 72.0);
        double grain = noise(seed + 2, x / 7.0, z / 7.0);
        double sheet = Math.abs(noise(seed + 3, dx / 64, dz / 122) + .08 * grain);
        double heat = noise(seed + 4, x / 48.0, z / 48.0);
        if (sheet < (aboveTube ? .045 : .024) && heat > (aboveTube ? -.25 : .52))
            return new Column(0, 0, heat > .73 ? 3 : 2, 0, 0);
        if (sheet < .13 && heat > -.45)
            return new Column(0, sheet < .065 && grain > -.2 ? 2 : 1, 0, 0, 0);

        int cellX = Math.floorDiv(x, JOINT_SPACING), cellZ = Math.floorDiv(z, JOINT_SPACING);
        int anchorX = x, anchorZ = z, bestDistance = Integer.MAX_VALUE;
        long joint = 0;
        // Each block belongs to its nearest joint, so adjacent prisms meet without a grid of holes.
        for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
            for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
                long id = mix(seed ^ ((long) cx << 32) ^ (cz & 0xffffffffL));
                int ax = cx * JOINT_SPACING + (int) (id & 3);
                int az = cz * JOINT_SPACING + (int) ((id >>> 2) & 3);
                int offsetX = x - ax, offsetZ = z - az;
                int distance = offsetX * offsetX + offsetZ * offsetZ;
                if (distance >= bestDistance) continue;
                bestDistance = distance;
                anchorX = ax;
                anchorZ = az;
                joint = id;
            }
        }
        double mass = noise(seed + 5, anchorX / 37.0, anchorZ / 37.0) +
                .18 * noise(seed + 6, anchorX / 14.0, anchorZ / 14.0);
        if (mass <= .64) return BARE;
        int height = 1 + (int) ((mass - .64) * (17 + unit(joint) * 22));
        double crown = noise(seed + 7, x / 2.4, z / 2.4) - .055 * bestDistance;
        int relief = (int) Math.round(crown * 1.5);
        return new Column(Math.max(1, height + relief), 0, 0, anchorX, anchorZ);
    }
}
