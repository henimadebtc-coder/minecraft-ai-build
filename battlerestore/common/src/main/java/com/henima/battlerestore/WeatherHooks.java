package com.henima.battlerestore;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Called from the mixins of both versions. Must stay free of client classes. */
public final class WeatherHooks {
	public static final int VANILLA = WeatherZone.VANILLA, NONE = WeatherZone.NONE, NATURAL = WeatherZone.NATURAL, SNOW = WeatherZone.SNOW;

	/** Weather zones by world, on the server. Replaced as a whole whenever a zone changes. */
	static volatile Map<Level, WeatherZone[]> server = new IdentityHashMap<>();

	/** Gives access to a world's own rain and thunder without going through our changes. */
	public interface RawWeather {
		float battlerestore$rawRain(float partial);

		float battlerestore$rawThunder(float partial);
	}

	private WeatherHooks() {
	}

	/** -1: leave it to the game; otherwise one of {@link WeatherZone#NONE}, NATURAL or SNOW. */
	public static int precipitation(Level level, int x, int z, boolean worldRaining) {
		if (level.isClientSide()) return WeatherView.column(x, z);
		WeatherZone[] zones = server.get(level);
		if (zones == null) return WeatherZone.VANILLA;
		for (WeatherZone w : zones) if (w.contains(x + 0.5, z + 0.5)) return w.precipitation(worldRaining);
		return WeatherZone.VANILLA;
	}

	public static int leafColor(BlockState state, int x, int y, int z, int base) {
		return WeatherView.leafColor(state, x, y, z, base);
	}
}
