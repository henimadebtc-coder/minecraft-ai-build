package com.henima.amancity.forge;

import com.henima.amancity.core.Metropolis;
import com.henima.amancity.core.WorldPlan;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** The metropolis, drawn in the last step of a chunk: the ordinary cities come early, so that wild grass and flowers grow in
 *  their parks, but here natural trees would stand on roofs, in zoo pens and on the runway. */
public class MetropolisFeature extends Feature<NoneFeatureConfiguration> {
    public MetropolisFeature(Codec<NoneFeatureConfiguration> codec) { super(codec); }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level(); WorldPlan plan = Plans.get(level.getLevel(), ctx.chunkGenerator()); ForgeOut out = new ForgeOut(level, ctx.origin().getX() >> 4, ctx.origin().getZ() >> 4); Metropolis m = plan.generateMetro(out); if (m == null) return false;
        // branches that the trees of this chunk have just pushed into finished streets next door (ours never decay, wild ones do)
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); int x0 = out.minX, z0 = out.minZ;
        for (int x = x0 - 5; x <= x0 + 20; x++) for (int z = z0 - 5; z <= z0 + 20; z++) { if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16) continue; int c = m.column(x, z); if (c < 0 && c != -1) continue; for (int y = m.G + 1; y < m.G + 26; y++) { BlockState s = level.getBlockState(p.set(x, y, z)); if (s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT) || s.is(Blocks.VINE)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2); } }
        return out.changed;
    }
}
