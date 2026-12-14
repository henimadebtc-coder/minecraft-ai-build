package com.henima.megastructure;

import com.henima.megastructure.gen.Noise;
import com.henima.megastructure.gen.Planet;
import com.henima.megastructure.gen.Shape;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Maps generator codes (terrain codes, or palette*16+role) to block states, with a little weathering. */
public final class Palette {
	// role order: BODY, RIB, TRIM, LIGHT, DARK, GLASS, METAL ; then an optional weathered variant of BODY
	private static final String[][] SETS = {
		{}, // palette 0 unused
		// 1 白砼 pale concrete
		{"light_gray_concrete", "smooth_stone", "stone_bricks", "sea_lantern", "gray_concrete", "light_gray_stained_glass", "polished_andesite", "cracked_stone_bricks"},
		// 2 砂岩 sandstone monolith
		{"smooth_sandstone", "cut_sandstone", "chiseled_sandstone", "ochre_froglight", "terracotta", "orange_stained_glass", "cut_sandstone", "sandstone"},
		// 3 玄武 dark deepslate
		{"polished_deepslate", "deepslate_tiles", "polished_blackstone", "verdant_froglight", "black_concrete", "gray_stained_glass", "deepslate_bricks", "cracked_deepslate_tiles"},
		// 4 方解石 white calcite
		{"calcite", "smooth_quartz", "quartz_block", "pearlescent_froglight", "light_gray_concrete", "white_stained_glass", "diorite", "calcite"},
		// 5 凝灰 tuff green-grey
		{"polished_tuff", "tuff_bricks", "chiseled_tuff", "glowstone", "cobbled_deepslate", "green_stained_glass", "tuff", "mossy_stone_bricks"},
		// 6 风化 weathered grey
		{"stone", "andesite", "polished_andesite", "shroomlight", "gray_concrete", "cyan_stained_glass", "smooth_stone", "mossy_cobblestone"},
	};

	private static BlockState[][] states;
	private static BlockState[] terrain;

	private static BlockState get(String id) {
		Block b = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id));
		if (b == null || b == Blocks.AIR) b = Blocks.STONE;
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
		states = s;
	}

	public static BlockState state(int code, int x, int y, int z) {
		if (states == null) init();
		if (code < 16) return terrain[code];
		int p = code >> 4, role = code & 15;
		if (p >= states.length || role < 1 || role > 7) return terrain[Planet.T_STONE];
		BlockState[] set = states[p];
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
