package com.henima.battlerestore;

import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** The remembered blocks of one 16×16×16 section, bit-packed behind a palette. Immutable. */
final class SectionSnapshot {
	private static final long[] NO_DATA = new long[0];

	/** A null entry is a block that no longer exists (its mod was removed); such positions are never touched. */
	final BlockState[] palette;
	/** log2 of the bits used per block, or -1 when the whole section is palette[0]. */
	final int shift;
	final long[] data;

	SectionSnapshot(BlockState[] palette, int shift, long[] data) {
		this.palette = palette;
		this.shift = shift;
		this.data = data;
	}

	static int index(int x, int y, int z) {
		return y << 8 | z << 4 | x;
	}

	BlockState get(int index) {
		if (shift < 0) return palette[0];
		int perLongShift = 6 - shift;
		int bit = (index & (1 << perLongShift) - 1) << shift;
		int mask = (1 << (1 << shift)) - 1;
		return palette[(int) (data[index >> perLongShift] >>> bit) & mask];
	}

	boolean isAllAir() {
		return shift < 0 && palette[0] != null && palette[0].isAir();
	}

	int nonAirBlocks() {
		if (isAllAir()) return 0;
		int n = 0;
		for (int i = 0; i < 4096; i++) {
			BlockState s = get(i);
			if (s != null && !s.isAir()) n++;
		}
		return n;
	}

	int bytes() {
		return 64 + palette.length * 8 + data.length * 8;
	}

	static SectionSnapshot capture(LevelChunkSection section) {
		if (section.hasOnlyAir()) return uniform(Blocks.AIR.defaultBlockState());
		int[] ids = new int[4096];
		Reference2IntOpenHashMap<BlockState> seen = new Reference2IntOpenHashMap<>();
		seen.defaultReturnValue(-1);
		BlockState[] palette = new BlockState[16];
		int n = 0;
		for (int y = 0, i = 0; y < 16; y++)
			for (int z = 0; z < 16; z++)
				for (int x = 0; x < 16; x++, i++) {
					BlockState s = section.getBlockState(x, y, z);
					int id = seen.getInt(s);
					if (id < 0) {
						id = n++;
						seen.put(s, id);
						if (id == palette.length) palette = java.util.Arrays.copyOf(palette, id * 2);
						palette[id] = s;
					}
					ids[i] = id;
				}
		palette = java.util.Arrays.copyOf(palette, n);
		if (n == 1) return uniform(palette[0]);
		int shift = n <= 2 ? 0 : n <= 4 ? 1 : n <= 16 ? 2 : n <= 256 ? 3 : 4;
		int perLongShift = 6 - shift;
		long[] data = new long[4096 >> perLongShift];
		for (int i = 0; i < 4096; i++) data[i >> perLongShift] |= (long) ids[i] << ((i & (1 << perLongShift) - 1) << shift);
		return new SectionSnapshot(palette, shift, data);
	}

	static SectionSnapshot uniform(BlockState state) {
		return new SectionSnapshot(new BlockState[] {state}, -1, NO_DATA);
	}
}
