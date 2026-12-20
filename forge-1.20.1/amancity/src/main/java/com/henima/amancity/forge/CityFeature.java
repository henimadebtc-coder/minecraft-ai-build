package com.henima.amancity.forge;

import com.henima.amancity.core.WorldPlan;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Runs once per chunk (the placed feature has no placement modifiers, so its origin is the chunk corner). */
public class CityFeature extends Feature<NoneFeatureConfiguration> {
    public CityFeature(Codec<NoneFeatureConfiguration> codec) { super(codec); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        WorldPlan plan = Plans.get(level.getLevel(), ctx.chunkGenerator());
        ForgeOut out = new ForgeOut(level, ctx.origin().getX() >> 4, ctx.origin().getZ() >> 4);
        plan.generate(out);
        return out.changed;
    }
}
