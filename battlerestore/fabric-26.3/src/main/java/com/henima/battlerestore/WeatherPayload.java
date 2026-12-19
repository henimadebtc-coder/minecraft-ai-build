package com.henima.battlerestore;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The weather zones of a dimension, for the client. The content is made by {@link Weathers}. */
record WeatherPayload(byte[] data) implements CustomPacketPayload {
	static final Type<WeatherPayload> TYPE = new Type<>(Content.id("weather"));
	static final StreamCodec<RegistryFriendlyByteBuf, WeatherPayload> CODEC = CustomPacketPayload.codec(WeatherPayload::write, WeatherPayload::new);

	private WeatherPayload(RegistryFriendlyByteBuf buf) {
		this(buf.readByteArray());
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeByteArray(data);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
