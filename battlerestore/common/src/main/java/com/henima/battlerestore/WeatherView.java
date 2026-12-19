package com.henima.battlerestore;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the client knows about the weather zones of the dimension it is in, and the smoothed values its
 * renderer asks for. No client classes here: the per-version glue feeds it the camera position.
 */
public final class WeatherView {
	private static final WeatherZone[] NONE = new WeatherZone[0];
	/** Blocks from a border within which the weather on the other side is still felt. */
	private static final double REACH = 10;
	/** Leaf colours are recomputed in this many steps per season. */
	private static final int STEPS = 12;

	private static volatile WeatherZone[] zones = NONE;
	/** Phase each zone's leaves are drawn with, rounded to a step; the chunk builders read it. */
	private static volatile double[] shown = new double[0];
	private static final List<Bounds> dirty = new ArrayList<>();

	/** The world's own rain and thunder, as last seen. */
	static volatile float worldRain, worldThunder;
	private static float rainNow, rainBefore, thunderNow, thunderBefore, fogNow, fogBefore;
	private static boolean rainActive, thunderActive;
	private static int fogKind;
	private static double camX, camZ;

	private WeatherView() {
	}

	// ------------------------------------------------------------------ fed by the glue

	/** A sync from the server: all zones of the player's dimension. */
	public static void receive(byte[] data) {
		WeatherZone[] old = zones;
		WeatherZone[] fresh;
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
			fresh = new WeatherZone[in.readInt()];
			for (int i = 0; i < fresh.length; i++) fresh[i] = WeatherZone.read(in);
		} catch (IOException e) {
			ZoneManager.LOG.warn("battlerestore: bad weather data", e);
			return;
		}
		double[] seen = new double[fresh.length];
		synchronized (dirty) {
			for (int i = 0; i < fresh.length; i++) {
				seen[i] = step(fresh[i].phase);
				WeatherZone before = null;
				for (WeatherZone o : old) if (o.id == fresh[i].id && o.bounds.equals(fresh[i].bounds)) before = o;
				if (before == null || step(before.phase) != seen[i]) dirty.add(fresh[i].bounds);
			}
			for (WeatherZone o : old) {
				boolean kept = false;
				for (WeatherZone f : fresh) kept |= f.id == o.id && f.bounds.equals(o.bounds);
				if (!kept) dirty.add(o.bounds);
			}
		}
		shown = seen;
		zones = fresh;
	}

	public static void clear() {
		if (zones.length > 0) receive(new byte[4]);
		rainActive = thunderActive = false;
		fogNow = fogBefore = 0;
	}

	/** Once per client tick. */
	public static void tick(double x, double z) {
		camX = x;
		camZ = z;
		WeatherZone[] all = zones;
		double[] seen = shown;
		for (int i = 0; i < all.length; i++) {
			all[i].tick();
			double s = step(all[i].phase);
			if (s != seen[i]) {
				seen[i] = s;
				synchronized (dirty) {
					dirty.add(all[i].bounds);
				}
			}
		}
		boolean worldRaining = worldRain > 0.2f;
		float rainTarget = worldRain, thunderTarget = worldThunder, fogTarget = 0;
		boolean near = false;
		WeatherZone in = at(x, z);
		if (in != null) {
			near = true;
			float r = in.rain(worldRaining), t = in.thunder();
			double out = Math.max(0, 1 - in.depthInside(x, z) / REACH);
			rainTarget = (float) Math.max(r < 0 ? worldRain : r, worldRain * out);
			thunderTarget = (float) Math.max(t < 0 ? worldThunder : t, worldThunder * out);
			if (in.weather == WeatherZone.Weather.FOG || in.weather == WeatherZone.Weather.SANDSTORM) {
				fogTarget = 1;
				fogKind = in.weather.ordinal();
			}
		}
		for (WeatherZone w : all) {
			if (w == in) continue;
			double d = w.distance(x, z);
			if (d > REACH * 2) continue;
			near = true;
			double c = Math.max(0, 1 - d / REACH);
			float r = w.rain(worldRaining), t = w.thunder();
			if (r > 0) rainTarget = (float) Math.max(rainTarget, r * c);
			if (t > 0) thunderTarget = (float) Math.max(thunderTarget, t * c);
		}
		rainBefore = rainNow;
		thunderBefore = thunderNow;
		fogBefore = fogNow;
		rainNow = approach(rainActive ? rainNow : worldRain, rainTarget, 0.02f);
		thunderNow = approach(thunderActive ? thunderNow : worldThunder, thunderTarget, 0.02f);
		fogNow = approach(fogNow, fogTarget, 0.025f);
		// Far from every zone the world's own weather is shown untouched.
		rainActive = near || Math.abs(rainNow - worldRain) > 0.01f;
		thunderActive = near || Math.abs(thunderNow - worldThunder) > 0.01f;
		if (!rainActive) rainBefore = rainNow = worldRain;
		if (!thunderActive) thunderBefore = thunderNow = worldThunder;
	}

	/** Areas whose leaves need to be drawn again. */
	public static List<Bounds> takeDirty() {
		synchronized (dirty) {
			List<Bounds> l = new ArrayList<>(dirty);
			dirty.clear();
			return l;
		}
	}

	// ------------------------------------------------------------------ asked by the renderer

	public static float worldRain() {
		return worldRain;
	}

	public static boolean any() {
		return zones.length > 0;
	}

	static WeatherZone at(double x, double z) {
		for (WeatherZone w : zones) if (w.contains(x, z)) return w;
		return null;
	}

	/** {@link WeatherZone#precipitation} for a column. */
	public static int column(int x, int z) {
		WeatherZone w = at(x + 0.5, z + 0.5);
		return w == null ? WeatherZone.VANILLA : w.precipitation(worldRain > 0.2f);
	}

	public static float rain(float world, float partial) {
		worldRain = world;
		return rainActive ? rainBefore + (rainNow - rainBefore) * partial : world;
	}

	public static float thunder(float world, float partial) {
		worldThunder = world;
		return thunderActive ? thunderBefore + (thunderNow - thunderBefore) * partial : world;
	}

	public static float fog(float partial) {
		return fogBefore + (fogNow - fogBefore) * partial;
	}

	public static boolean sandstorm() {
		return fogKind == WeatherZone.Weather.SANDSTORM.ordinal();
	}

	/** Fog colour before it is darkened for the time of day. */
	public static int fogColor() {
		return sandstorm() ? 0xC9A267 : 0xBCC3CB;
	}

	public static float fogEnd() {
		return sandstorm() ? 14 : 22;
	}

	public static int leafColor(BlockState state, int x, int y, int z, int base) {
		if (base == -1) return base;
		WeatherZone[] all = zones;
		if (all.length == 0) return base;
		double[] seen = shown;
		for (int i = 0; i < all.length; i++) {
			if (!all[i].contains(x + 0.5, z + 0.5)) continue;
			int kind = Seasons.kind(state);
			return kind == Seasons.NOT_LEAVES || i >= seen.length ? base : Seasons.leafColor(kind, base, seen[i], x, y, z);
		}
		return base;
	}

	/** How many leaves fall around the camera, 0…1, for this kind of leaf. */
	public static double falling(BlockState state, int x, int z) {
		WeatherZone w = at(x + 0.5, z + 0.5);
		if (w == null) return 0;
		int kind = Seasons.kind(state);
		return kind == Seasons.NOT_LEAVES ? 0 : Seasons.falling(kind, w.phase);
	}

	/** Most falling in any zone within reach of the camera. */
	public static double fallingNear() {
		double best = 0;
		for (WeatherZone w : zones) if (w.distance(camX, camZ) < 24) best = Math.max(best, Seasons.falling(Seasons.DECIDUOUS, w.phase));
		return best;
	}

	private static double step(double phase) {
		return Math.floor(phase * STEPS) / STEPS;
	}

	private static float approach(float from, float to, float max) {
		return from + Math.max(-max, Math.min(max, to - from));
	}
}
