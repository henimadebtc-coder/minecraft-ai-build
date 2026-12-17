package com.henima.battlerestore;

import net.minecraft.core.BlockPos;

/** A box of blocks, both ends inclusive. */
record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	/** From {@code depth} blocks under the lower corner up to the build limit. */
	static Bounds of(BlockPos a, BlockPos b, int depth, int worldMinY, int worldMaxY) {
		int low = Math.min(a.getY(), b.getY());
		int bottom = depth >= low - worldMinY ? worldMinY : low - depth;
		return new Bounds(Math.min(a.getX(), b.getX()), bottom, Math.min(a.getZ(), b.getZ()),
				Math.max(a.getX(), b.getX()), worldMaxY, Math.max(a.getZ(), b.getZ()));
	}

	/** A square of n×n whole chunks centred on the chunk of {@code centre}. */
	static Bounds chunks(BlockPos centre, int n, int depth, int worldMinY, int worldMaxY) {
		int r = n / 2, cx = centre.getX() >> 4, cz = centre.getZ() >> 4;
		return of(new BlockPos(cx - r << 4, centre.getY(), cz - r << 4),
				new BlockPos((cx + r << 4) + 15, centre.getY(), (cz + r << 4) + 15), depth, worldMinY, worldMaxY);
	}

	int sizeX() {
		return maxX - minX + 1;
	}

	int sizeZ() {
		return maxZ - minZ + 1;
	}

	int chunkCount() {
		return ((maxX >> 4) - (minX >> 4) + 1) * ((maxZ >> 4) - (minZ >> 4) + 1);
	}

	boolean contains(int x, int y, int z) {
		return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
	}

	boolean intersects(Bounds o) {
		return minX <= o.maxX && o.minX <= maxX && minY <= o.maxY && o.minY <= maxY && minZ <= o.maxZ && o.minZ <= maxZ;
	}
}
