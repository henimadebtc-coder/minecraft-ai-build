package com.henima.megastructure;

import com.henima.megastructure.gen.Noise;
import com.henima.megastructure.gen.Planet;
import com.henima.megastructure.gen.Shape;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Maps generator codes (terrain codes, or palette*16+role) to block states, with a little weathering. */
public final class Palette {
	private static final String[][] SETS = com.henima.megastructure.gen.Materials.SETS;

	private static BlockState[][] states;
	private static BlockState[] terrain;

	private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("megastructure");
	private static BlockState[] ladders;

	private static BlockState get(String ids) {
		Block b = null;
		for (String id : ids.split("\\|")) {
			b = BuiltInRegistries.BLOCK.get(new ResourceLocation("minecraft", id));
			if (b != null && b != Blocks.AIR) break;
		}
		String id = ids;
		if (b == null || b == Blocks.AIR) {
			LOG.warn("[megastructure] unknown block id {}, using stone", id);
			b = Blocks.STONE;
		}
		return b.defaultBlockState();
	}

	private static synchronized void init() {
		if (states != null) return;
		BlockState[][] s = new BlockState[SETS.length][];
		for (int p = 1; p < SETS.length; p++) {
			s[p] = new BlockState[SETS[p].length];
			for (int i = 0; i < SETS[p].length; i++) s[p][i] = get(SETS[p][i]);
		}
		BlockState[] t = new BlockState[9];
		t[Planet.T_STONE] = Blocks.STONE.defaultBlockState();
		t[Planet.T_DIRT] = Blocks.DIRT.defaultBlockState();
		t[Planet.T_GRASS] = Blocks.GRASS_BLOCK.defaultBlockState();
		t[Planet.T_WATER] = Blocks.WATER.defaultBlockState();
		t[Planet.T_BEDROCK] = Blocks.BEDROCK.defaultBlockState();
		t[Planet.T_GRAVEL] = Blocks.GRAVEL.defaultBlockState();
		t[Planet.T_SAND] = Blocks.SAND.defaultBlockState();
		t[Planet.T_AIR] = Blocks.AIR.defaultBlockState();
		terrain = t;
		BlockState l = Blocks.LADDER.defaultBlockState();
		ladders = new BlockState[] {
			l.setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.NORTH),
			l.setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.EAST),
			l.setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.SOUTH),
			l.setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.WEST)};
		states = s;
	}

	public static BlockState state(int code, int x, int y, int z) {
		if (states == null) init();
		if (code < 16) return terrain[code];
		int p = code >> 4, role = code & 15;
		if (role >= Shape.LADDER_N) return ladders[role - Shape.LADDER_N];
		if (p >= states.length || role < 1) return terrain[Planet.T_STONE];
		BlockState[] set = states[p];
		if (role >= Shape.FLOOR) return set[role]; // FLOOR=8 .. PAVE=11 sit right after the weathered entry
		if (role == Shape.BODY) {
			double w = Noise.speckle(0x5EED, x, y, z);
			// weathering: more decay near the ground
			double decay = y < 140 ? 0.16 : y < 400 ? 0.07 : 0.03;
			if (w < decay) return set[7];
		}
		return set[role - 1];
	}

	private Palette() {}
}
