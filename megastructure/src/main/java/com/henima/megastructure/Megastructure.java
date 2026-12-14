package com.henima.megastructure;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public class Megastructure implements ModInitializer {
	public static final String MOD_ID = "megastructure";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("planet"), PlanetChunkGenerator.CODEC);
		MegaCommands.init();
	}
}
