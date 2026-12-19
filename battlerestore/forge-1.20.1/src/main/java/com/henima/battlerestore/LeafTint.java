package com.henima.battlerestore;

import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Wraps the colour of leaves, so weather stations can give them the colour of the season. */
public final class LeafTint implements BlockColor {
	private final BlockColor inner;

	private LeafTint(BlockColor inner) {
		this.inner = inner;
	}

	public static BlockColor wrap(BlockColor color) {
		return color == null || color instanceof LeafTint ? color : new LeafTint(color);
	}

	@Override
	public int getColor(BlockState state, BlockAndTintGetter level, BlockPos pos, int tint) {
		int c = inner.getColor(state, level, pos, tint);
		return level == null || pos == null ? c : WeatherHooks.leafColor(state, pos.getX(), pos.getY(), pos.getZ(), c);
	}
}
