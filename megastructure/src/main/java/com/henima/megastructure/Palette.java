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
	// entries: BODY, RIB, TRIM, LIGHT, DARK, GLASS, METAL, weathered BODY, FLOOR, PANEL, PANEL2, PAVE
	private static final String[][] SETS = {
		{}, // palette 0 unused
		// 1 白砼 pale concrete
		{"light_gray_concrete", "smooth_stone", "stone_bricks", "sea_lantern", "gray_concrete", "light_gray_stained_glass", "waxed_weathered_cut_copper", "cracked_stone_bricks", "polished_andesite", "smooth_stone", "stone", "smooth_stone"},
		// 2 砂岩 sandstone monolith
		{"smooth_sandstone", "cut_sandstone", "chiseled_sandstone", "ochre_froglight", "terracotta", "orange_stained_glass", "cut_sandstone", "sandstone", "cut_sandstone", "sandstone", "smooth_red_sandstone", "smooth_sandstone"},
		// 3 玄武 dark deepslate
		{"polished_deepslate", "deepslate_tiles", "polished_blackstone", "verdant_froglight", "black_concrete", "gray_stained_glass", "deepslate_bricks", "cracked_deepslate_tiles", "polished_deepslate", "deepslate_tiles", "cobbled_deepslate", "polished_blackstone"},
		// 4 方解石 white calcite
		{"calcite", "smooth_quartz", "quartz_block", "pearlescent_froglight", "light_gray_concrete", "white_stained_glass", "iron_block", "calcite", "smooth_quartz", "white_concrete", "polished_diorite", "smooth_quartz"},
		// 5 凝灰 tuff green-grey
		{"polished_tuff", "tuff_bricks", "chiseled_tuff", "glowstone", "cobbled_deepslate", "green_stained_glass", "waxed_oxidized_cut_copper", "mossy_stone_bricks", "polished_tuff", "tuff", "tuff_bricks", "polished_tuff"},
		// 6 风化 weathered grey
		{"stone", "andesite", "polished_andesite", "shroomlight", "gray_concrete", "cyan_stained_glass", "waxed_weathered_copper", "mossy_cobblestone", "smooth_stone", "andesite", "cobblestone", "smooth_stone"},
		// 7 夜城 dark-frame city (grid windows)
		{"gray_concrete", "black_concrete", "polished_blackstone", "sea_lantern", "black_concrete", "tinted_glass", "iron_block", "cobbled_deepslate", "polished_andesite", "light_gray_concrete", "andesite", "gray_concrete"},
		// 8 银壳 silver shell plating
		{"light_gray_concrete", "white_concrete", "iron_block", "pearlescent_froglight", "gray_concrete", "light_blue_stained_glass", "iron_block", "stone", "polished_andesite", "white_concrete", "smooth_stone", "smooth_stone"},
	};

	private static BlockState[][] states;
	private static BlockState[] terrain;

	private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("megastructure");
	private static BlockState[] ladders;

	private static BlockState get(String id) {
		Block b = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id));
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
