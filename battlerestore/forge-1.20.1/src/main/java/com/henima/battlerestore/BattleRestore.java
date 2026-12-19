package com.henima.battlerestore;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** 战场复原 — Forge entry point (Minecraft 1.20.1). */
@Mod(Content.MOD_ID)
public class BattleRestore {
	public BattleRestore() {
		Content.init(FMLJavaModLoadingContext.get().getModEventBus());
		if (FMLEnvironment.dist == Dist.CLIENT) ClientGlue.init();
		MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> ZoneManager.serverStarted(e.getServer()));
		MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> ZoneManager.serverStopping());
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
			if (e.phase == TickEvent.Phase.END) ZoneManager.serverTick();
		});
		MinecraftForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
			if (e.getLevel() instanceof ServerLevel level && e.getChunk() instanceof LevelChunk chunk) ZoneManager.chunkUnloading(level, chunk);
		});
		MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> BrCommands.register(e.getDispatcher()));
		ZoneManager.startSelfTestIfAsked(r -> MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
			if (e.phase == TickEvent.Phase.END) r.accept(e.getServer());
		}));
	}
}
