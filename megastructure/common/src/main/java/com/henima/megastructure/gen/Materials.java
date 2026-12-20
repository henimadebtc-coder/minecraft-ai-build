package com.henima.megastructure.gen;

/**
 * Block ids for each palette, shared by every Minecraft version. An entry "a|b" means: use a if this
 * version has it, else b (1.20.1 has no polished tuff, for example).
 */
public final class Materials {
	private Materials() {}

	/** Entries: BODY, RIB, TRIM, LIGHT, DARK, GLASS, METAL, weathered BODY, FLOOR, PANEL, PANEL2, PAVE. */
	public static final String[][] SETS = {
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
		{"polished_tuff|tuff", "tuff_bricks|polished_andesite", "chiseled_tuff|polished_deepslate", "glowstone", "cobbled_deepslate", "green_stained_glass", "waxed_oxidized_cut_copper", "mossy_stone_bricks", "polished_tuff|smooth_stone", "tuff", "tuff_bricks|andesite", "polished_tuff|smooth_stone"},
		// 6 风化 weathered grey
		{"stone", "andesite", "polished_andesite", "shroomlight", "gray_concrete", "cyan_stained_glass", "waxed_weathered_copper", "mossy_cobblestone", "smooth_stone", "andesite", "cobblestone", "smooth_stone"},
		// 7 夜城 dark-frame city (grid windows)
		{"gray_concrete", "black_concrete", "polished_blackstone", "sea_lantern", "black_concrete", "tinted_glass", "iron_block", "cobbled_deepslate", "polished_andesite", "light_gray_concrete", "andesite", "gray_concrete"},
		// 8 银壳 silver shell plating
		{"light_gray_concrete", "white_concrete", "iron_block", "pearlescent_froglight", "gray_concrete", "light_blue_stained_glass", "iron_block", "stone", "polished_andesite", "white_concrete", "smooth_stone", "smooth_stone"},
	};
}
