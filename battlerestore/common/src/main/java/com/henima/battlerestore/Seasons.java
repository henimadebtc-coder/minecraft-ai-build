package com.henima.battlerestore;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** How leaves look in each season. Pure arithmetic, safe to call from the chunk-building threads. */
final class Seasons {
	static final int NOT_LEAVES = -1, DECIDUOUS = 0, BIRCH = 1, EVERGREEN = 2, TROPICAL = 3, VINE = 4;
	private static final Map<Block, Integer> KINDS = new ConcurrentHashMap<>();

	private static final int[] AUTUMN = {0xF2C22E, 0xF08F24, 0xE3612A, 0xCC3B26, 0xE6A830, 0xF0A12A};
	private static final int[] AUTUMN_BIRCH = {0xF5D23C, 0xEDC52E, 0xFAE15A, 0xE8B32A};
	private static final int[] AUTUMN_VINE = {0xD0302A, 0xDA4A26, 0xB82A2A};
	/** Leaves pass through yellow on their way to orange and red, instead of through olive. */
	private static final int TURNING = 0xD8C43C;
	private static final int SPRING = 0x9CD24B, WINTER_BROWN = 0x6A4B2C;

	private Seasons() {
	}

	static int kind(BlockState state) {
		Block b = state.getBlock();
		Integer k = KINDS.get(b);
		if (k == null) {
			k = classify(b);
			KINDS.put(b, k);
		}
		return k;
	}

	private static int classify(Block b) {
		if (b == Blocks.VINE) return VINE;
		if (!(b instanceof LeavesBlock)) return NOT_LEAVES;
		String id = String.valueOf(BuiltInRegistries.BLOCK.getKey(b));
		if (id.matches(".*(spruce|pine|fir|cedar|hemlock|redwood|yew|evergreen).*")) return EVERGREEN;
		if (id.matches(".*(birch|aspen|poplar|ginkgo|larch).*")) return BIRCH;
		if (id.matches(".*(jungle|mangrove|palm|bamboo|tropic|banana|mahogany).*")) return TROPICAL;
		return DECIDUOUS;
	}

	/**
	 * @param base  the colour the game would use
	 * @param phase 0…4, see {@link WeatherZone#phase}
	 */
	static int leafColor(int kind, int base, double phase, int x, int y, int z) {
		if (phase >= 1.0 && phase < 2.0) return base;
		return base & 0xff000000 | color(kind, base, phase, x, y, z) & 0xffffff;
	}

	private static int color(int kind, int base, double phase, int x, int y, int z) {
		// Neighbouring leaves (about one tree) turn together; single leaves still differ a little.
		int cluster = hash(x >> 2, y >> 3, z >> 2), own = hash(x, y, z);
		double h = 0.75 * (cluster & 1023) / 1023.0 + 0.25 * (own & 1023) / 1023.0;
		int autumn, winter, spring;
		switch (kind) {
			case EVERGREEN -> {
				autumn = mix(base, 0x4D6B3A, 0.2);
				winter = mix(base, 0x2F4A3A, 0.45);
				spring = mix(base, SPRING, 0.25);
			}
			case TROPICAL -> {
				autumn = mix(base, 0xB8A23A, 0.25);
				winter = mix(autumn, 0x7A7A3A, 0.25);
				spring = mix(base, SPRING, 0.3);
			}
			default -> {
				int[] palette = kind == BIRCH ? AUTUMN_BIRCH : kind == VINE ? AUTUMN_VINE : AUTUMN;
				autumn = palette[(cluster >>> 10) % palette.length];
				autumn = scale(autumn, 0.9 + 0.2 * ((own >>> 12) & 255) / 255.0);
				winter = scale(mix(autumn, WINTER_BROWN, 0.6), 0.78);
				spring = mix(base, SPRING, 0.6);
			}
		}
		if (phase < 1) {
			double a = smooth((phase - h * 0.25) / 0.45), b = smooth((phase - 0.6) / 0.4);
			return mix(mix(winter, spring, a), base, b);
		}
		if (phase < 3) {
			double a = smooth((phase - 2.0 - h * 0.3) / 0.25);
			int mid = mix(TURNING, autumn, 0.3);
			return a < 0.5 ? mix(base, mid, a * 2) : mix(mid, autumn, (a - 0.5) * 2);
		}
		return mix(autumn, winter, smooth((phase - 3.0 - h * 0.2) / 0.5));
	}

	/** How many leaves fall, 0…1. */
	static double falling(int kind, double phase) {
		if (kind == EVERGREEN || kind == TROPICAL) return 0.03;
		if (phase >= 2 && phase < 3.6) return Math.max(0.05, 1 - Math.abs(phase - 2.75) / 0.75);
		return phase >= 1 && phase < 2 ? 0.03 : 0;
	}

	static int hash(int x, int y, int z) {
		int h = x * 0x27d4eb2d ^ y * 0x165667b1 ^ z * 0x5bd1e995;
		h ^= h >>> 15;
		h *= 0x2c1b3c6d;
		h ^= h >>> 12;
		return h & 0x7fffffff;
	}

	private static double smooth(double t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	static int mix(int a, int b, double t) {
		int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return a & 0xff000000 | r << 16 | g << 8 | bl;
	}

	private static int scale(int c, double f) {
		int r = (int) Math.min(255, ((c >> 16) & 255) * f), g = (int) Math.min(255, ((c >> 8) & 255) * f), b = (int) Math.min(255, (c & 255) * f);
		return c & 0xff000000 | r << 16 | g << 8 | b;
	}
}
