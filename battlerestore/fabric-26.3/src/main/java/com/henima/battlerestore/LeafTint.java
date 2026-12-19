package com.henima.battlerestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Wraps the colour of leaves, so weather stations can give them the colour of the season. */
public final class LeafTint implements BlockTintSource {
	private final BlockTintSource inner;

	private LeafTint(BlockTintSource inner) {
		this.inner = inner;
	}

	public static List<BlockTintSource> wrap(List<BlockTintSource> sources) {
		List<BlockTintSource> out = new ArrayList<>(sources.size());
		for (BlockTintSource s : sources) out.add(s == null || s instanceof LeafTint ? s : new LeafTint(s));
		return out;
	}

	@Override
	public int color(BlockState state) {
		return inner.color(state);
	}

	@Override
	public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
		return WeatherHooks.leafColor(state, pos.getX(), pos.getY(), pos.getZ(), inner.colorInWorld(state, level, pos));
	}

	@Override
	public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
		return WeatherHooks.leafColor(state, pos.getX(), pos.getY(), pos.getZ(), inner.colorAsTerrainParticle(state, level, pos));
	}

	@Override
	public Set<Property<?>> relevantProperties() {
		return inner.relevantProperties();
	}
}
