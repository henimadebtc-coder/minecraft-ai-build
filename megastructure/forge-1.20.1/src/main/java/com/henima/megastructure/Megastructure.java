package com.henima.megastructure;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

/** 巨构 Megastructure for Minecraft 1.20.1 (Forge 47; also runs on NeoForge 1.20.1). */
@Mod(Megastructure.MOD_ID)
public class Megastructure {
	public static final String MOD_ID = "megastructure";

	public static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS =
			DeferredRegister.create(Registries.CHUNK_GENERATOR, MOD_ID);

	static {
		GENERATORS.register("planet", () -> PlanetChunkGenerator.CODEC);
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}

	public Megastructure() {
		GENERATORS.register(FMLJavaModLoadingContext.get().getModEventBus());
		MinecraftForge.EVENT_BUS.addListener(MegaCommands::register);
	}
}
