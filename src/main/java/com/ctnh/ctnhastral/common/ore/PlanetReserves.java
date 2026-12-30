package com.ctnh.ctnhastral.common.ore;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

import com.ctnh.ctnhastral.data.worldgen.ore.PlanetOres;
import com.ctnh.ctnhastral.data.worldgen.ore.PlanetVeinLayout;
import com.ctnh.ctnhastral.data.worldgen.terrain.TerrainNoise;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreBlocks;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreItems;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** One ledger per dimension. Worldgen submits snapshots; only the server thread mutates saved data. */
public final class PlanetReserves extends SavedData {

    private static final OreKind[] KINDS = OreKind.values();
    private static final OreGrade[] GRADES = { OreGrade.POOR, OreGrade.NORMAL, OreGrade.RICH };
    // Fixed point: one basic draw costs twenty units. Higher tiers conserve stock, never change grade.
    private static final int[] COST = { 20, 16, 12, 5 };
    // Cumulative cutoffs: raw, crushed, washed, centrifuged, then tiny dust.
    private static final int[][] STAGES = {
            { 70, 90, 95, 95 }, { 50, 75, 85, 90 }, { 30, 55, 75, 85 }, { 10, 30, 55, 75 }
    };
    private final Map<Long, Deposit> deposits = new HashMap<>();

    private static final class Deposit {

        private final Set<Long> chunks = new HashSet<>();
        private final int[] weights = new int[KINDS.length * GRADES.length];
        private long spent;
        private boolean rooted;
        private int total;

        private long stock(long id) {
            // Yield already depends on grade. Only count blocks here to avoid paying that premium twice.
            double geology = .85 + .30 * TerrainNoise.unit(id ^ 0x53544F434BL);
            long capacity = Math.round(10 * Math.pow(total, .9) * geology);
            return Math.max(0, capacity * COST[0] - spent);
        }

        private int draw(int roll) {
            for (int i = 0; i < weights.length; i++) {
                roll -= weights[i];
                if (roll < 0) return i;
            }
            throw new IllegalStateException("Inconsistent vein composition");
        }
    }

    private static PlanetReserves get(ServerLevel level) {
        if (!level.getServer().isSameThread()) throw new IllegalStateException("Off-thread reserve access");
        return level.getDataStorage().computeIfAbsent(PlanetReserves::load, PlanetReserves::new,
                "ctnhastral_planet_reserves");
    }

    /** Include empty chunks too: readiness depends on complete coverage, not on whether the host was replaceable. */
    public static void record(ServerLevel level, long id, int chunkX, int chunkZ, int[] counts, boolean rooted) {
        if (counts.length != KINDS.length * GRADES.length || Arrays.stream(counts).anyMatch(n -> n < 0))
            throw new IllegalArgumentException("Invalid ore counts");
        int[] snapshot = counts.clone();
        level.getServer().execute(() -> {
            PlanetReserves data = get(level);
            Deposit deposit = data.deposits.computeIfAbsent(id, ignored -> new Deposit());
            if (!deposit.chunks.add(ChunkPos.asLong(chunkX, chunkZ))) return;
            deposit.rooted |= rooted;
            for (int i = 0; i < snapshot.length; i++) {
                deposit.weights[i] += snapshot[i];
                deposit.total += snapshot[i];
            }
            data.setDirty();
        });
    }

    public static boolean hasBedrock(ServerLevel level, long id) {
        Deposit deposit = get(level).deposits.get(id);
        return deposit != null && deposit.rooted;
    }

    public static boolean ready(ServerLevel level, long id, int expectedChunks) {
        Deposit deposit = get(level).deposits.get(id);
        return deposit != null && deposit.chunks.size() == expectedChunks;
    }

    public static int[] composition(ServerLevel level, long id) {
        Deposit deposit = get(level).deposits.get(id);
        return deposit == null ? new int[0] : deposit.weights.clone();
    }

    /** Remaining basic draws, including a fractional last draw. */
    public static long remaining(ServerLevel level, long id) {
        Deposit deposit = get(level).deposits.get(id);
        return deposit == null || !deposit.rooted ? 0 : (deposit.stock(id) + COST[0] - 1) / COST[0];
    }

    private static PlanetVeinLayout.Site bedrockSite(ServerLevel level, ChunkPos chunk) {
        var site = PlanetOres.site(level, chunk.x, chunk.z);
        if (site == null || !site.hasBedrock() || chunk.x != site.bedrockChunkX() || chunk.z != site.bedrockChunkZ())
            return null;
        return ready(level, site.id(), site.size() * site.size()) ? site : null;
    }

    /** Machines address the one bottom patch, never a sum of independent per-block reserves. */
    public static long remaining(ServerLevel level, ChunkPos chunk) {
        var site = bedrockSite(level, chunk);
        return site == null ? 0 : remaining(level, site.id());
    }

    public static ItemStack mine(ServerLevel level, ChunkPos chunk, int tier) {
        var site = bedrockSite(level, chunk);
        if (site == null || !level.hasChunk(chunk.x, chunk.z)) return ItemStack.EMPTY;
        return extract(level, site, tier);
    }

    public static ItemStack mine(ServerLevel level, long id, BlockPos bedrock, int tier) {
        if (bedrock.getY() != level.getMinBuildHeight() || !level.hasChunkAt(bedrock)) return ItemStack.EMPTY;
        var site = bedrockSite(level, new ChunkPos(bedrock));
        if (site == null || site.id() != id || !site.bedrock(bedrock.getX(), bedrock.getZ()) ||
                AstralOreBlocks.grade(level.getBlockState(bedrock)) != OreGrade.BEDROCK)
            return ItemStack.EMPTY;
        return extract(level, site, tier);
    }

    private static ItemStack extract(ServerLevel level, PlanetVeinLayout.Site site, int tier) {
        if (tier < 1 || tier > COST.length) return ItemStack.EMPTY;
        PlanetReserves data = get(level);
        long id = site.id();
        Deposit deposit = data.deposits.get(id);
        if (!deposit.rooted) return ItemStack.EMPTY;
        long stock = deposit.stock(id);
        if (stock == 0) return ItemStack.EMPTY;

        int index = deposit.draw(level.random.nextInt(deposit.total));
        int roll = level.random.nextInt(100), stage = 0;
        int[] thresholds = STAGES[tier - 1];
        while (stage < thresholds.length && roll >= thresholds[stage]) stage++;
        ItemStack output = AstralOreItems.product(KINDS[index / GRADES.length], GRADES[index % GRADES.length], stage);
        if (output.isEmpty()) return ItemStack.EMPTY;
        long cost = Math.min(stock, COST[tier - 1]);
        deposit.spent += cost;
        data.setDirty();
        if (stock == cost) deplete(level, site);
        return output;
    }

    private static void deplete(ServerLevel level, PlanetVeinLayout.Site site) {
        ChunkPos chunk = new ChunkPos(site.bedrockChunkX(), site.bedrockChunkZ());
        int bottom = level.getMinBuildHeight();
        for (BlockPos pos : BlockPos.betweenClosed(chunk.getMinBlockX(), bottom, chunk.getMinBlockZ(),
                chunk.getMaxBlockX(), bottom, chunk.getMaxBlockZ())) {
            if (!site.bedrock(pos.getX(), pos.getZ())) continue;
            var state = level.getBlockState(pos);
            if (AstralOreBlocks.grade(state) != OreGrade.BEDROCK) continue;
            var depleted = AstralOreBlocks.depleted(state);
            if (depleted != null) level.setBlock(pos, depleted, 2);
        }
    }

    @Override
    public CompoundTag save(CompoundTag root) {
        ListTag veins = new ListTag();
        deposits.forEach((id, deposit) -> {
            CompoundTag tag = new CompoundTag();
            tag.putLong("id", id);
            tag.putLongArray("chunks", deposit.chunks.stream().mapToLong(Long::longValue).toArray());
            tag.putLong("spent", deposit.spent);
            tag.putBoolean("rooted", deposit.rooted);
            // Persist material names, not ordinals, so adding a mineral does not reinterpret old saves.
            for (OreKind kind : KINDS) {
                int from = kind.ordinal() * GRADES.length;
                int[] row = Arrays.copyOfRange(deposit.weights, from, from + GRADES.length);
                if (Arrays.stream(row).sum() > 0) tag.putIntArray(kind.getSerializedName(), row);
            }
            veins.add(tag);
        });
        root.put("veins", veins);
        return root;
    }

    private static PlanetReserves load(CompoundTag root) {
        PlanetReserves data = new PlanetReserves();
        for (Tag entry : root.getList("veins", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) entry;
            Deposit deposit = new Deposit();
            for (long chunk : tag.getLongArray("chunks")) deposit.chunks.add(chunk);
            deposit.spent = tag.getLong("spent");
            deposit.rooted = tag.getBoolean("rooted");
            for (OreKind kind : KINDS) {
                int[] row = tag.getIntArray(kind.getSerializedName());
                if (row.length != GRADES.length) continue;
                System.arraycopy(row, 0, deposit.weights, kind.ordinal() * GRADES.length, row.length);
                deposit.total += Arrays.stream(row).sum();
            }
            data.deposits.put(tag.getLong("id"), deposit);
        }
        return data;
    }
}
