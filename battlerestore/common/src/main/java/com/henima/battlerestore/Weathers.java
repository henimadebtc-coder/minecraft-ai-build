package com.henima.battlerestore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** The weather stations of the running server: their zones, what they do to the world, and telling the clients. */
final class Weathers {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	/** Snow does not pile higher than this many layers. */
	private static final int MAX_SNOW = 3;

	private final ZoneManager manager;
	private final Path file;
	private final Map<Integer, WeatherZone> zones = new TreeMap<>();
	private final Map<UUID, String> lastDimension = new HashMap<>();
	private final RandomSource random = RandomSource.create();
	private int nextId = 1;
	private boolean changed;

	Weathers(ZoneManager manager, Path dir) {
		this.manager = manager;
		this.file = dir.resolve("weather.json");
	}

	Collection<WeatherZone> zones() {
		return zones.values();
	}

	WeatherZone zone(int id) {
		return zones.get(id);
	}

	WeatherZone byStation(ServerLevel level, BlockPos pos) {
		String dimension = Compat.dimensionId(level);
		for (WeatherZone z : zones.values()) if (z.station.equals(pos) && z.dimension.equals(dimension)) return z;
		return null;
	}

	Component create(ServerPlayer p, ServerLevel level, Bounds bounds, BlockPos station) {
		String dimension = Compat.dimensionId(level);
		if (bounds.chunkCount() > ZoneManager.MAX_CHUNKS) return Component.translatable("battlerestore.error.too_big", bounds.sizeX(), bounds.sizeZ());
		for (WeatherZone o : zones.values())
			if (o.dimension.equals(dimension) && o.bounds.minX() <= bounds.maxX() && bounds.minX() <= o.bounds.maxX() && o.bounds.minZ() <= bounds.maxZ() && bounds.minZ() <= o.bounds.maxZ())
				return Component.translatable("battlerestore.error.overlap_weather", o.name);
		WeatherZone z = new WeatherZone(nextId, "#" + nextId, dimension, bounds, station.immutable());
		nextId++;
		if (p != null) {
			z.owner = p.getUUID();
			z.ownerName = p.getName().getString();
		}
		zones.put(z.id, z);
		setMode(level, station, 1);
		changed();
		return null;
	}

	void delete(WeatherZone z) {
		zones.remove(z.id);
		ServerLevel level = manager.server.getLevel(Compat.dimensionKey(z.dimension));
		if (level != null) setMode(level, z.station, 0);
		changed();
	}

	boolean mayEdit(WeatherZone z, ServerPlayer p) {
		return z.everyoneMayEdit || p.getUUID().equals(z.owner) || Compat.isOperator(p);
	}

	/** Saves, rebuilds the lookup the mixins use, and tells every client. */
	void changed() {
		changed = true;
	}

	private static void setMode(ServerLevel level, BlockPos pos, int mode) {
		if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) return;
		BlockState s = level.getBlockState(pos);
		if (s.getBlock() == Content.station() && s.getValue(RestoreCoreBlock.MODE) != mode) level.setBlock(pos, s.setValue(RestoreCoreBlock.MODE, mode), 3);
	}

	// ------------------------------------------------------------------ every tick

	void tick(long clock) {
		for (WeatherZone z : zones.values()) {
			boolean wasChanging = z.changing();
			z.tick();
			if (wasChanging != z.changing()) changed = true;
			ServerLevel level = manager.server.getLevel(Compat.dimensionKey(z.dimension));
			if (level != null) effects(level, z);
		}
		if (changed) {
			changed = false;
			publish();
			save();
			sync(null);
		} else if (clock % 100 == 0 && !zones.isEmpty()) sync(null);
		else if (clock % 20 == 0) sync(lastDimension);
		if (clock % 6000 == 0 && !zones.isEmpty()) save();
	}

	/** Snow, leaf litter and lightning: the parts of the weather that change the world itself. */
	private void effects(ServerLevel level, WeatherZone z) {
		if (level.players().isEmpty()) return;
		Bounds b = z.bounds;
		boolean raining = level.isRaining();
		int precipitation = z.precipitation(raining);
		boolean snowing = precipitation == WeatherZone.SNOW;
		boolean natural = precipitation == WeatherZone.NATURAL || precipitation == WeatherZone.VANILLA && raining;
		double phase = z.phase;
		boolean litterFalls = phase >= 2.35 && phase < 3.7, litterRots = phase >= 0.1 && phase < 1.3;
		int tries = (b.sizeX() * b.sizeZ()) / 400 + 1;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < tries; i++) {
			int x = b.minX() + random.nextInt(b.sizeX()), zz = b.minZ() + random.nextInt(b.sizeZ());
			LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, zz >> 4);
			if (chunk == null) continue;
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, zz);
			pos.set(x, top, zz);
			BlockState at = level.getBlockState(pos);
			boolean cold = snowing || natural && !Compat.isWarm(level, pos);
			if (cold) {
				if (at.isAir()) {
					BlockState snow = Blocks.SNOW.defaultBlockState();
					if (snow.canSurvive(level, pos) && level.getBrightness(LightLayer.BLOCK, pos) < 10) level.setBlock(pos, snow, 3);
				} else if (at.is(Blocks.SNOW) && at.getValue(SnowLayerBlock.LAYERS) < MAX_SNOW && random.nextInt(4) == 0)
					level.setBlock(pos, at.setValue(SnowLayerBlock.LAYERS, at.getValue(SnowLayerBlock.LAYERS) + 1), 3);
			} else if (at.is(Blocks.SNOW) && !z.isWinter() && Compat.isWarm(level, pos)) {
				int layers = at.getValue(SnowLayerBlock.LAYERS);
				level.setBlock(pos, layers > 1 ? at.setValue(SnowLayerBlock.LAYERS, layers - 1) : Blocks.AIR.defaultBlockState(), 3);
			}
			if (litterFalls || litterRots) {
				int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, zz);
				if (top > ground + 2 || litterRots) Compat.leafLitter(level, pos.set(x, ground, zz), litterFalls ? 1 : -1, random);
			}
		}
		if (z.weather == WeatherZone.Weather.THUNDER && !z.isWinter() && random.nextInt(160) == 0) {
			int x = b.minX() + random.nextInt(b.sizeX()), zz = b.minZ() + random.nextInt(b.sizeZ());
			if (level.getChunkSource().getChunkNow(x >> 4, zz >> 4) != null) Compat.lightning(level, x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, zz), zz + 0.5);
		}
	}

	// ------------------------------------------------------------------ clients and the mixins

	private void publish() {
		Map<Level, WeatherZone[]> byLevel = new IdentityHashMap<>();
		for (ServerLevel level : manager.server.getAllLevels()) {
			String dimension = Compat.dimensionId(level);
			List<WeatherZone> l = new ArrayList<>();
			for (WeatherZone z : zones.values()) if (z.dimension.equals(dimension)) l.add(z);
			if (!l.isEmpty()) byLevel.put(level, l.toArray(new WeatherZone[0]));
		}
		WeatherHooks.server = byLevel;
	}

	/** @param onlyMoved when given, only players whose dimension differs from the one remembered there */
	private void sync(Map<UUID, String> onlyMoved) {
		Map<String, byte[]> cache = new HashMap<>();
		for (ServerPlayer p : manager.server.getPlayerList().getPlayers()) {
			String dimension = Compat.dimensionId(Compat.levelOf(p));
			if (onlyMoved != null && dimension.equals(onlyMoved.get(p.getUUID()))) continue;
			lastDimension.put(p.getUUID(), dimension);
			Compat.sendWeather(p, cache.computeIfAbsent(dimension, this::encode));
		}
	}

	private byte[] encode(String dimension) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(bytes)) {
			List<WeatherZone> l = new ArrayList<>();
			for (WeatherZone z : zones.values()) if (z.dimension.equals(dimension)) l.add(z);
			out.writeInt(l.size());
			for (WeatherZone z : l) z.write(out);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
		return bytes.toByteArray();
	}

	// ------------------------------------------------------------------ files

	void save() {
		JsonObject root = new JsonObject();
		root.addProperty("nextId", nextId);
		JsonArray list = new JsonArray();
		for (WeatherZone z : zones.values()) list.add(z.toJson());
		root.add("zones", list);
		String text = GSON.toJson(root);
		manager.writeLater(() -> {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling("weather.json.tmp");
			Files.writeString(tmp, text);
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		});
	}

	void load() {
		if (!Files.exists(file)) return;
		try {
			JsonObject root = GSON.fromJson(Files.readString(file), JsonObject.class);
			nextId = root.get("nextId").getAsInt();
			for (JsonElement e : root.getAsJsonArray("zones")) {
				WeatherZone z = WeatherZone.fromJson(e.getAsJsonObject());
				zones.put(z.id, z);
			}
		} catch (IOException | RuntimeException e) {
			Path aside = file.resolveSibling("weather.broken-" + System.currentTimeMillis() + ".json");
			ZoneManager.LOG.error("could not read {}; it is kept as {}", file, aside, e);
			try {
				Files.move(file, aside);
			} catch (IOException e2) {
				ZoneManager.LOG.error("could not move it aside", e2);
			}
		}
		changed = true;
	}

	void stop() {
		save();
		WeatherHooks.server = new IdentityHashMap<>();
	}
}
