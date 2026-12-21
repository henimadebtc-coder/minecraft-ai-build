package com.henima.battlerestore;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobCategory;

/** An area where mobs do not spawn by themselves, set by a spawn guard (防刷怪装置). Lives on the server only. */
final class GuardZone {
	final int id;
	String name;
	final String dimension;
	final Bounds bounds;
	final BlockPos device;
	UUID owner;
	String ownerName = "";
	boolean everyoneMayEdit;
	/** Zombies, skeletons, creepers, phantoms, patrols and the hostile mobs of other mods. */
	boolean monsters = true;
	/** Animals, bats, fish and squid. */
	boolean animals;
	/** Monster spawners inside stop working. */
	boolean spawners = true;
	/** Hostile mobs that walk in are removed too, every second. */
	boolean sweep;
	long showUntil;

	GuardZone(int id, String name, String dimension, Bounds bounds, BlockPos device) {
		this.id = id;
		this.name = name;
		this.dimension = dimension;
		this.bounds = bounds;
		this.device = device;
	}

	boolean contains(int x, int z) {
		return x >= bounds.minX() && x <= bounds.maxX() && z >= bounds.minZ() && z <= bounds.maxZ();
	}

	/** Whether mobs of this kind may not spawn here by themselves. */
	boolean blocks(MobCategory category) {
		if (category == MobCategory.MONSTER) return monsters;
		return category != MobCategory.MISC && animals;
	}

	JsonObject toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("id", id);
		o.addProperty("name", name);
		o.addProperty("dimension", dimension);
		JsonArray b = new JsonArray();
		for (int v : new int[] {bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ()}) b.add(v);
		o.add("bounds", b);
		JsonArray s = new JsonArray();
		for (int v : new int[] {device.getX(), device.getY(), device.getZ()}) s.add(v);
		o.add("device", s);
		if (owner != null) o.addProperty("owner", owner.toString());
		o.addProperty("ownerName", ownerName);
		o.addProperty("everyoneMayEdit", everyoneMayEdit);
		o.addProperty("monsters", monsters);
		o.addProperty("animals", animals);
		o.addProperty("spawners", spawners);
		o.addProperty("sweep", sweep);
		return o;
	}

	static GuardZone fromJson(JsonObject o) {
		JsonArray b = o.getAsJsonArray("bounds"), s = o.getAsJsonArray("device");
		GuardZone z = new GuardZone(o.get("id").getAsInt(), o.get("name").getAsString(), o.get("dimension").getAsString(),
				new Bounds(b.get(0).getAsInt(), b.get(1).getAsInt(), b.get(2).getAsInt(), b.get(3).getAsInt(), b.get(4).getAsInt(), b.get(5).getAsInt()),
				new BlockPos(s.get(0).getAsInt(), s.get(1).getAsInt(), s.get(2).getAsInt()));
		if (o.has("owner")) z.owner = UUID.fromString(o.get("owner").getAsString());
		z.ownerName = o.get("ownerName").getAsString();
		z.everyoneMayEdit = o.get("everyoneMayEdit").getAsBoolean();
		z.monsters = o.get("monsters").getAsBoolean();
		z.animals = o.get("animals").getAsBoolean();
		z.spawners = o.get("spawners").getAsBoolean();
		z.sweep = o.get("sweep").getAsBoolean();
		return z;
	}
}
