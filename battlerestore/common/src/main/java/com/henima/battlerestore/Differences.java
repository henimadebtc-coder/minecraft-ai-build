package com.henima.battlerestore;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

/** Decides which changes count as damage, and which are just the world living its life. */
final class Differences {
	/** Properties that change by themselves (redstone, growth, leaf decay distance, …) and never count as damage. */
	private static final Set<String> VOLATILE = Set.of("powered", "power", "lit", "triggered", "distance", "age", "moisture",
			"enabled", "stage", "occupied", "signal_fire", "has_record", "tilt", "sculk_sensor_phase", "shrieking", "crafting", "snowy");

	/** Order in which blocks come back: clear rubble, then structure, then things attached to it, then liquids. */
	static final int CLEAR = 0, STRUCTURE = 1, ATTACHED = 2, LIQUID = 3;

	private Differences() {
	}

	/** @param was the remembered state, @param is the current one */
	static boolean isDamage(BlockState was, BlockState is) {
		if (was == is || was == null) return false;
		// Snow and fallen leaves come and go with the weather stations' seasons.
		if ((was.isAir() || Compat.isSeasonalCover(was)) && (is.isAir() || Compat.isSeasonalCover(is))) return false;
		Block a = was.getBlock(), b = is.getBlock();
		// Restore cores, weather stations and spawn guards put up after the area was remembered stay where they are.
		if (b == Content.core() || b == Content.station() || b == Content.guard()) return false;
		if (a == b) {
			if (a instanceof LiquidBlock) return was.getFluidState().isSource() != is.getFluidState().isSource();
			for (Property<?> p : was.getProperties()) {
				if (was.getValue(p).equals(is.getValue(p)) || VOLATILE.contains(p.getName())) continue;
				if (p == BlockStateProperties.SNOWY && is.getValue(BlockStateProperties.SNOWY)) continue;
				return true;
			}
			return false;
		}
		if (was.isAir()) return !(is.isAir() || b instanceof SnowLayerBlock);
		// Grass spreads to dirt and dies under buildings all the time.
		if (a == Blocks.DIRT && b == Blocks.GRASS_BLOCK || a == Blocks.GRASS_BLOCK && b == Blocks.DIRT) return false;
		if (a == Blocks.WATER && b == Blocks.ICE) return false;
		return true;
	}

	/** Air, plants, fire, liquids: changes between these alone (growth, flowing water, weather) are not fighting. */
	private static boolean isSoft(BlockState s, BlockGetter level, BlockPos pos) {
		return s.isAir() || s.canBeReplaced() || s.getBlock() instanceof LiquidBlock || s.getBlock() instanceof BaseFireBlock
				|| s.getCollisionShape(level, pos).isEmpty();
	}

	/** Whether a newly found difference means people are fighting here, so that rebuilding has to wait. */
	static boolean isCombat(BlockState was, BlockState is, BlockGetter level, BlockPos pos) {
		return (!isSoft(was, level, pos) || !isSoft(is, level, pos)) && !isBurning(is, level, pos);
	}

	/** Fires can smoulder for many minutes after a battle; what they eat must not keep the rebuilding from starting. */
	private static boolean isBurning(BlockState is, BlockGetter level, BlockPos pos) {
		if (isFire(is)) return true;
		for (Direction d : Direction.values()) if (isFire(level.getBlockState(pos.relative(d)))) return true;
		return false;
	}

	private static boolean isFire(BlockState s) {
		return s.getBlock() instanceof BaseFireBlock || s.getBlock() == Blocks.LAVA;
	}

	static int phase(BlockState was, BlockState is, BlockGetter level, BlockPos pos) {
		if (was.isAir() || is.getBlock() instanceof BaseFireBlock) return CLEAR;
		if (was.getBlock() instanceof LiquidBlock) return LIQUID;
		if (was.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || was.hasProperty(BlockStateProperties.BED_PART)
				|| was.getCollisionShape(level, pos).isEmpty()) return ATTACHED;
		return STRUCTURE;
	}
}
