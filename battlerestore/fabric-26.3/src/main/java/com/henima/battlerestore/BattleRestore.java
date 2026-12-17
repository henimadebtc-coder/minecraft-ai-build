package com.henima.battlerestore;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** 战场复原 — Fabric entry point (Minecraft 26.3). */
public class BattleRestore implements ModInitializer {
	@Override
	public void onInitialize() {
		Content.init();
		ServerLifecycleEvents.SERVER_STARTED.register(ZoneManager::serverStarted);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> ZoneManager.serverStopping());
		ServerTickEvents.END_SERVER_TICK.register(s -> ZoneManager.serverTick());
		ServerChunkEvents.CHUNK_UNLOAD.register(ZoneManager::chunkUnloading);
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> BrCommands.register(dispatcher));
		ZoneManager.startSelfTestIfAsked(r -> ServerTickEvents.END_SERVER_TICK.register(r::accept));
	}
}
