package com.henima.amancity.forge;

import com.henima.amancity.core.Sampler;
import com.henima.amancity.core.WorldPlan;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/** One WorldPlan per level, using the chunk generator's own noise to judge the terrain. */
public final class Plans {
    private static final Map<ServerLevel, WorldPlan> PLANS = new WeakHashMap<>();
    private Plans() {}
    public static synchronized WorldPlan get(ServerLevel level, ChunkGenerator gen) {
        return PLANS.computeIfAbsent(level, l -> {
            RandomState rs = l.getChunkSource().randomState();
            Sampler s = new Sampler() {
                @Override public int height(int x, int z) { return gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, l, rs) - 1; }
                @Override public int seaLevel() { return gen.getSeaLevel(); }
            };
            return new WorldPlan(l.getSeed(), s);
        });
    }
}
