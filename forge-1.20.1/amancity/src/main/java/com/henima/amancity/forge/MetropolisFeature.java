package com.henima.amancity.forge;

import com.henima.amancity.core.Metropolis;
import com.henima.amancity.core.Out;
import com.henima.amancity.core.WorldPlan;
import com.mojang.serialization.Codec;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** The metropolis, drawn in the last step of a chunk: the ordinary cities come early, so that wild grass and flowers grow in
 *  their parks, but here natural trees would stand on roofs, in zoo pens and on the runway. */
public class MetropolisFeature extends Feature<NoneFeatureConfiguration> {
    public MetropolisFeature(Codec<NoneFeatureConfiguration> codec) { super(codec); }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level(); WorldPlan plan = Plans.get(level.getLevel(), ctx.chunkGenerator()); ForgeOut out = new ForgeOut(level, ctx.origin().getX() >> 4, ctx.origin().getZ() >> 4); int x0 = out.minX, z0 = out.minZ;
        Metropolis m = plan.metroAt((x0 + out.maxX) / 2, (z0 + out.maxZ) / 2); if (m == null) return false;
        // The trees of this chunk have just pushed branches, and half of their thick trunks, into finished streets next door. They
        // may stand on a hill that the city takes away, so they are measured before it is drawn.
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); int top = m.G, low = m.G - 6; ArrayDeque<BlockPos> wood = new ArrayDeque<>(); Set<BlockPos> seen = new HashSet<>();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) { int h = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); top = Math.max(top, h); if (x > x0 && x < x0 + 15 && z > z0 && z < z0 + 15) continue; int g = out.ground(x, z) + 1; low = Math.min(low, g); for (int y = g; y <= h; y++) if (wood(level.getBlockState(p.set(x, y, z)))) { BlockPos q = p.immutable(); wood.add(q); seen.add(q); } }
        m.generate(out); if (!out.changed) return false;
        Map<Long, Set<BlockPos>> ours = new HashMap<>();
        while (!wood.isEmpty() && seen.size() < 4000) { BlockPos a = wood.poll(); for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) { p.set(a.getX() + i, a.getY() + j, a.getZ() + k); if (own(p, x0, z0) || Math.abs(p.getX() - x0 - 8) > 20 || Math.abs(p.getZ() - z0 - 8) > 20 || !built(m, p.getX(), p.getZ()) || !wood(level.getBlockState(p))) continue; BlockPos q = p.immutable(); if (seen.contains(q) || ours.computeIfAbsent(ChunkPos.asLong(q), c -> timber(m, out, ChunkPos.getX(c), ChunkPos.getZ(c))).contains(q)) continue; if (seen.add(q)) { wood.add(q); level.setBlock(q, Blocks.AIR.defaultBlockState(), 2); } } }
        // leaves over the city, and leaves of the slopes around it that have lost their trunk (no wood within six leaves)
        int n = 46, h = top + 9 - low, X = x0 - 15, Z = z0 - 15; byte[] what = new byte[n * n * h]; ArrayDeque<Integer> next = new ArrayDeque<>();
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) { int sky = Math.min(h, level.getHeight(Heightmap.Types.WORLD_SURFACE, X + x, Z + z) + 1 - low); for (int y = 0; y < sky; y++) { BlockState b = level.getBlockState(p.set(X + x, low + y, Z + z)); int k = (x * n + z) * h + y; if (b.isAir()) continue; if (wild(b)) what[k] = 1; else if (b.is(BlockTags.LOGS)) { what[k] = 8; next.add(k); } } }
        int[] d = {1, -1, h, -h, n * h, -n * h};
        while (!next.isEmpty()) { int k = next.poll(), left = what[k]; if (left <= 2) continue; for (int e : d) { int q = k + e; if (q >= 0 && q < what.length && what[q] == 1) { what[q] = (byte) (left - 1); next.add(q); } } }
        for (int x = 6; x < 40; x++) for (int z = 6; z < 40; z++) { p.set(X + x, 0, Z + z); boolean own = own(p, x0, z0), built = !own && built(m, X + x, Z + z); for (int y = 0; y < h; y++) { int k = what[(x * n + z) * h + y]; if (k == 1 || built && k > 1 && k < 8) level.setBlock(p.set(X + x, low + y, Z + z), Blocks.AIR.defaultBlockState(), 2); } }
        return true;
    }
    /** the wood that belongs to our own houses and park trees in a chunk next door: drawn again on paper */
    private static Set<BlockPos> timber(Metropolis m, ForgeOut land, int cx, int cz) {
        Set<BlockPos> r = new HashSet<>();
        m.generate(new Out(cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15, land.minY, land.maxY) {
            @Override protected void put(int x, int y, int z, String s) { BlockPos q = new BlockPos(x, y, z); if (s.contains("_log") || s.contains("_wood") || s.contains("_stem") || s.contains("_hyphae") || s.contains("mushroom")) r.add(q); else r.remove(q); }
            @Override public int ground(int x, int z) { return land.ground(x, z); }
            @Override public void clearAbove(int x, int z, int y, boolean all) {}
        });
        return r;
    }
    private static boolean own(BlockPos p, int x0, int z0) { return p.getX() >= x0 && p.getX() < x0 + 16 && p.getZ() >= z0 && p.getZ() < z0 + 16; }
    private static boolean wood(BlockState s) { return s.is(BlockTags.LOGS) || s.getBlock() instanceof HugeMushroomBlock; }
    /** ours never decay, wild ones do */
    static boolean wild(BlockState s) { return s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT) || s.is(Blocks.VINE); }
    static boolean built(Metropolis m, int x, int z) { return m.column(x, z) >= -2; }
}
