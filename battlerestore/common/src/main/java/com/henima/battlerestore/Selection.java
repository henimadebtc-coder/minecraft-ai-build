package com.henima.battlerestore;

import net.minecraft.core.BlockPos;

/** What one player has marked with the surveying tool. Two corners on the ground; the height is handled separately. */
final class Selection {
	/** How far below the lower corner a zone reaches. The last one means "down to the bottom of the world". */
	static final int[] DEPTHS = {16, 32, 64, 8, Integer.MAX_VALUE};

	String dimension = "";
	BlockPos a, b;
	int depthIndex;

	int depth() {
		return DEPTHS[depthIndex];
	}

	boolean complete() {
		return a != null && b != null;
	}

	Bounds bounds(int worldMinY, int worldMaxY) {
		return Bounds.of(a, b, depth(), worldMinY, worldMaxY);
	}
}
