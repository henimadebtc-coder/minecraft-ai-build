package com.henima.amancity.forge;

import com.henima.amancity.core.Sampler;
import com.henima.amancity.core.WorldPlan;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

/** One WorldPlan per level, using the chunk generator's own noise to judge the terrain. */
public final class Plans {
    private static final Map<ServerLevel, WorldPlan> PLANS = new WeakHashMap<>();
    private Plans() {}
    public static synchronized WorldPlan get(ServerLevel level, ChunkGenerator gen) {
        return PLANS.computeIfAbsent(level, l -> new WorldPlan(l.getSeed(), sampler(l, gen, l.getChunkSource().randomState())));
    }
    static Sampler sampler(ServerLevel l, ChunkGenerator gen, RandomState rs) {
        return new Sampler() {
            @Override public int height(int x, int z) { return gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, l, rs) - 1; }
            @Override public int seaLevel() { return gen.getSeaLevel(); }
            @Override public int rough(int x, int z) { return gen instanceof NoiseBasedChunkGenerator ? depth(rs, x, z) : height(x, z); }
        };
    }
    /** Terrain height without the small bumps, from one look at the two-dimensional part of the noise. The depth function falls
     *  by 3 over the 384 blocks of the overworld and is zero near the surface. Hundreds of times faster than getBaseHeight. */
    static int depth(RandomState rs, int x, int z) {
        double d = rs.router().depth().compute(new DensityFunction.SinglePointContext(x, 0, z)); return (int) Math.round(Math.max(-60, Math.min(310, d * 128)));
    }
}
