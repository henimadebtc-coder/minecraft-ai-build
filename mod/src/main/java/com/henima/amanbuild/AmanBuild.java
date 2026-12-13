package com.henima.amanbuild;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

/** 安缦建材 — architectural blocks for Japanese-minimalist builds. */
public class AmanBuild implements ModInitializer {
	public static final String MOD_ID = "amanbuild";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModBlocks.init();
	}
}
