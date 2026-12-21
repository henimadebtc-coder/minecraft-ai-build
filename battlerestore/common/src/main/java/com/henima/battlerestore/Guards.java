package com.henima.battlerestore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The spawn guards of the running server. */
final class Guards {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final ZoneManager manager;
	private final Path file;
	private final Map<Integer, GuardZone> zones = new TreeMap<>();
	private int nextId = 1;
	private boolean changed;

	Guards(ZoneManager manager, Path dir) {
		this.manager = manager;
		this.file = dir.resolve("guards.json");
	}

	Collection<GuardZone> zones() {
		return zones.values();
	}

	GuardZone zone(int id) {
		return zones.get(id);
	}

	GuardZone byDevice(ServerLevel level, BlockPos pos) {
		String dimension = Compat.dimensionId(level);
		for (GuardZone z : zones.values()) if (z.device.equals(pos) && z.dimension.equals(dimension)) return z;
		return null;
	}

	Component create(ServerPlayer p, ServerLevel level, Bounds bounds, BlockPos device) {
		String dimension = Compat.dimensionId(level);
		if (bounds.chunkCount() > ZoneManager.MAX_CHUNKS) return Component.translatable("battlerestore.error.too_big", bounds.sizeX(), bounds.sizeZ());
		for (GuardZone o : zones.values())
			if (o.dimension.equals(dimension) && o.bounds.minX() <= bounds.maxX() && bounds.minX() <= o.bounds.maxX() && o.bounds.minZ() <= bounds.maxZ() && bounds.minZ() <= o.bounds.maxZ())
				return Component.translatable("battlerestore.error.overlap_guard", o.name);
		GuardZone z = new GuardZone(nextId, "#" + nextId, dimension, bounds, device.immutable());
		nextId++;
		if (p != null) {
			z.owner = p.getUUID();
			z.ownerName = p.getName().getString();
		}
		zones.put(z.id, z);
		setMode(level, device, 1);
		changed();
		return null;
	}

	void delete(GuardZone z) {
		zones.remove(z.id);
		ServerLevel level = level(z);
		if (level != null) setMode(level, z.device, 0);
		changed();
	}

	boolean mayEdit(GuardZone z, ServerPlayer p) {
		return z.everyoneMayEdit || p.getUUID().equals(z.owner) || Compat.isOperator(p);
	}

	/** Saves, and rebuilds the lookup the mixins use. */
	void changed() {
		changed = true;
	}

	ServerLevel level(GuardZone z) {
		return manager.server.getLevel(Compat.dimensionKey(z.dimension));
	}

	private static void setMode(ServerLevel level, BlockPos pos, int mode) {
		if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) return;
		BlockState s = level.getBlockState(pos);
		if (s.getBlock() == Content.guard() && s.getValue(RestoreCoreBlock.MODE) != mode) level.setBlock(pos, s.setValue(RestoreCoreBlock.MODE, mode), 3);
	}

	// ------------------------------------------------------------------ the mobs already there

	/** Hostile mobs inside: they did not ask for a name tag, so they may go. */
	List<Entity> monstersInside(GuardZone z) {
		ServerLevel level = level(z);
		if (level == null) return List.of();
		Bounds b = z.bounds;
		AABB box = new AABB(b.minX(), Compat.minY(level), b.minZ(), b.maxX() + 1, Compat.maxY(level) + 1, b.maxZ() + 1);
		return level.getEntitiesOfClass(Entity.class, box, e -> e.isAlive() && e.getType().getCategory() == MobCategory.MONSTER && !e.hasCustomName());
	}

	/** Takes them away without drops. */
	int clear(GuardZone z) {
		List<Entity> l = monstersInside(z);
		for (Entity e : l) e.discard();
		return l.size();
	}

	// ------------------------------------------------------------------ every tick

	void tick(long clock) {
		if (changed) {
			changed = false;
			publish();
			save();
		}
		if (clock % 20 == 0) for (GuardZone z : zones.values()) if (z.sweep && z.monsters) clear(z);
	}

	private void publish() {
		Map<Level, GuardZone[]> byLevel = new IdentityHashMap<>();
		for (ServerLevel level : manager.server.getAllLevels()) {
			String dimension = Compat.dimensionId(level);
			List<GuardZone> l = new ArrayList<>();
			for (GuardZone z : zones.values()) if (z.dimension.equals(dimension)) l.add(z);
			if (!l.isEmpty()) byLevel.put(level, l.toArray(new GuardZone[0]));
		}
		SpawnHooks.server = byLevel;
	}

	// ------------------------------------------------------------------ files

	void save() {
		JsonObject root = new JsonObject();
		root.addProperty("nextId", nextId);
		JsonArray list = new JsonArray();
		for (GuardZone z : zones.values()) list.add(z.toJson());
		root.add("zones", list);
		String text = GSON.toJson(root);
		manager.writeLater(() -> {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling("guards.json.tmp");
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
				GuardZone z = GuardZone.fromJson(e.getAsJsonObject());
				zones.put(z.id, z);
			}
		} catch (IOException | RuntimeException e) {
			Path aside = file.resolveSibling("guards.broken-" + System.currentTimeMillis() + ".json");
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
		SpawnHooks.server = new IdentityHashMap<>();
	}
}
