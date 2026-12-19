package com.henima.battlerestore;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** 战场复原 — client side (weather and seasons are drawn here). */
public class BattleRestoreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(WeatherPayload.TYPE, (payload, context) -> WeatherView.receive(payload.data()));
		ClientTickEvents.END_CLIENT_TICK.register(ClientWeather::tick);
	}
}
