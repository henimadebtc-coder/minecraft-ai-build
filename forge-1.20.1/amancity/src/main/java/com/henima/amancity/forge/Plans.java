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
        return PLANS.computeIfAbsent(level, l -> new WorldPlan(l.getSeed(), sampler(l, gen, l.getChunkSource().randomState()), metros(l, gen)));
    }
    /** Worlds started with this version get a metropolis near the start; older ones only far away from everything explored so far.
     *  Remembered in a small file in the world folder. */
    private static int metros(ServerLevel l, ChunkGenerator gen) {
        if (l.dimension() != net.minecraft.world.level.Level.OVERWORLD || !(gen instanceof NoiseBasedChunkGenerator)) return 0;
        java.nio.file.Path f = l.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("amancity_metropolis.txt");
        try { if (java.nio.file.Files.exists(f)) return java.nio.file.Files.readString(f).startsWith("far") ? 2 : 1; } catch (java.io.IOException ignored) {}
        boolean fresh = !l.getServer().getWorldData().overworldData().isInitialized();
        try { java.nio.file.Files.createDirectories(f.getParent()); java.nio.file.Files.writeString(f, fresh ? "near\n" : "far\n"); } catch (java.io.IOException e) { com.mojang.logging.LogUtils.getLogger().warn("[amancity] cannot write {}", f, e); }
        return fresh ? 1 : 2;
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
