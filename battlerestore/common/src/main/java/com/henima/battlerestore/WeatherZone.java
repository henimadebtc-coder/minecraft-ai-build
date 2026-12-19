package com.henima.battlerestore;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import net.minecraft.core.BlockPos;

/**
 * An area with its own weather and season, set by a weather station. The same class is used on the server
 * (the real thing) and on the client (a copy it keeps in step).
 */
final class WeatherZone {
	enum Weather {
		FOLLOW, CLEAR, RAIN, THUNDER, SNOW, FOG, SANDSTORM;

		static Weather of(int i) {
			Weather[] v = values();
			return v[Math.floorMod(i, v.length)];
		}
	}

	/** Length of one season when seasons change by themselves, in minutes. 20 minutes = one Minecraft day. */
	static final int[] SEASON_MINUTES = {5, 10, 20, 60, 180, 480};
	/** How long a season picked by hand takes to arrive, in seconds. */
	static final int CHANGE_SECONDS = 180;
	static final String[] SEASONS = {"spring", "summer", "autumn", "winter"};

	/** What {@link #precipitation} answers. */
	static final int VANILLA = -1, NONE = 0, NATURAL = 1, SNOW = 2;

	final int id;
	String name;
	final String dimension;
	final Bounds bounds;
	BlockPos station;
	UUID owner;
	String ownerName = "";
	boolean everyoneMayEdit;
	Weather weather = Weather.FOLLOW;
	boolean autoSeasons;
	int seasonMinutes = 20;
	/** 0…4: spring from 0, summer from 1, autumn from 2, winter from 3. */
	double phase = 1.5;
	/** Where a season picked by hand is heading (its middle), or -1. */
	double target = -1;
	/** Phase per tick while heading for the target. */
	double changeRate;
	long showUntil;
	boolean dirty;

	WeatherZone(int id, String name, String dimension, Bounds bounds, BlockPos station) {
		this.id = id;
		this.name = name;
		this.dimension = dimension;
		this.bounds = bounds;
		this.station = station;
	}

	// ------------------------------------------------------------------ seasons

	void tick() {
		if (target >= 0) {
			double d = forward(phase, target);
			if (d <= changeRate) {
				phase = target;
				target = -1;
			} else phase = (phase + changeRate) % 4;
		} else if (autoSeasons) phase = (phase + 1.0 / (seasonMinutes * 1200.0)) % 4;
	}

	void pickSeason(int season) {
		double t = season + 0.5;
		double d = forward(phase, t);
		if (d < 1e-4 || d > 4 - 1e-4) {
			target = -1;
			return;
		}
		target = t;
		changeRate = Math.max(d, 0.5) / (CHANGE_SECONDS * 20.0);
	}

	/** The season shown, or the one it is heading for. */
	int season() {
		return (int) Math.floor(target >= 0 ? target : phase) & 3;
	}

	boolean changing() {
		return target >= 0;
	}

	boolean isWinter() {
		return phase >= 3;
	}

	static double forward(double from, double to) {
		double d = (to - from) % 4;
		return d < 0 ? d + 4 : d;
	}

	// ------------------------------------------------------------------ weather

	int precipitation(boolean worldRaining) {
		return switch (weather) {
			case FOLLOW -> isWinter() && worldRaining ? SNOW : VANILLA;
			case CLEAR, FOG, SANDSTORM -> NONE;
			case RAIN, THUNDER -> isWinter() ? SNOW : NATURAL;
			case SNOW -> SNOW;
		};
	}

	/** 0…1 rain intensity seen inside, or -1 for the world's own. */
	float rain(boolean worldRaining) {
		int p = precipitation(worldRaining);
		return p == VANILLA ? -1 : p == NONE ? 0 : 1;
	}

	/** 0…1 thunder seen inside, or -1 for the world's own. */
	float thunder() {
		return weather == Weather.FOLLOW ? -1 : weather == Weather.THUNDER ? 1 : 0;
	}

	boolean contains(double x, double z) {
		return x >= bounds.minX() && x < bounds.maxX() + 1 && z >= bounds.minZ() && z < bounds.maxZ() + 1;
	}

	/** Horizontal distance to the area: 0 inside. */
	double distance(double x, double z) {
		double dx = Math.max(0, Math.max(bounds.minX() - x, x - bounds.maxX() - 1));
		double dz = Math.max(0, Math.max(bounds.minZ() - z, z - bounds.maxZ() - 1));
		return Math.sqrt(dx * dx + dz * dz);
	}

	/** Horizontal distance from a point inside to the border. */
	double depthInside(double x, double z) {
		return Math.min(Math.min(x - bounds.minX(), bounds.maxX() + 1 - x), Math.min(z - bounds.minZ(), bounds.maxZ() + 1 - z));
	}

	// ------------------------------------------------------------------ saving and sending

	JsonObject toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("id", id);
		o.addProperty("name", name);
		o.addProperty("dimension", dimension);
		JsonArray b = new JsonArray();
		for (int v : new int[] {bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ()}) b.add(v);
		o.add("bounds", b);
		JsonArray s = new JsonArray();
		for (int v : new int[] {station.getX(), station.getY(), station.getZ()}) s.add(v);
		o.add("station", s);
		if (owner != null) o.addProperty("owner", owner.toString());
		o.addProperty("ownerName", ownerName);
		o.addProperty("everyoneMayEdit", everyoneMayEdit);
		o.addProperty("weather", weather.name());
		o.addProperty("autoSeasons", autoSeasons);
		o.addProperty("seasonMinutes", seasonMinutes);
		o.addProperty("phase", phase);
		o.addProperty("target", target);
		o.addProperty("changeRate", changeRate);
		return o;
	}

	static WeatherZone fromJson(JsonObject o) {
		JsonArray b = o.getAsJsonArray("bounds"), s = o.getAsJsonArray("station");
		WeatherZone z = new WeatherZone(o.get("id").getAsInt(), o.get("name").getAsString(), o.get("dimension").getAsString(),
				new Bounds(b.get(0).getAsInt(), b.get(1).getAsInt(), b.get(2).getAsInt(), b.get(3).getAsInt(), b.get(4).getAsInt(), b.get(5).getAsInt()),
				new BlockPos(s.get(0).getAsInt(), s.get(1).getAsInt(), s.get(2).getAsInt()));
		if (o.has("owner")) z.owner = UUID.fromString(o.get("owner").getAsString());
		z.ownerName = o.get("ownerName").getAsString();
		z.everyoneMayEdit = o.get("everyoneMayEdit").getAsBoolean();
		z.weather = Weather.valueOf(o.get("weather").getAsString());
		z.autoSeasons = o.get("autoSeasons").getAsBoolean();
		z.seasonMinutes = o.get("seasonMinutes").getAsInt();
		z.phase = o.get("phase").getAsDouble();
		z.target = o.get("target").getAsDouble();
		z.changeRate = o.get("changeRate").getAsDouble();
		return z;
	}

	/** What a client needs to know. */
	void write(DataOutputStream out) throws IOException {
		out.writeInt(id);
		out.writeInt(bounds.minX());
		out.writeInt(bounds.minZ());
		out.writeInt(bounds.maxX());
		out.writeInt(bounds.maxZ());
		out.writeByte(weather.ordinal());
		out.writeBoolean(autoSeasons);
		out.writeInt(seasonMinutes);
		out.writeDouble(phase);
		out.writeDouble(target);
		out.writeDouble(changeRate);
	}

	static WeatherZone read(DataInputStream in) throws IOException {
		int id = in.readInt();
		int x0 = in.readInt(), z0 = in.readInt(), x1 = in.readInt(), z1 = in.readInt();
		WeatherZone z = new WeatherZone(id, "", "", new Bounds(x0, 0, z0, x1, 0, z1), BlockPos.ZERO);
		z.weather = Weather.of(in.readByte());
		z.autoSeasons = in.readBoolean();
		z.seasonMinutes = in.readInt();
		z.phase = in.readDouble();
		z.target = in.readDouble();
		z.changeRate = in.readDouble();
		return z;
	}
}
