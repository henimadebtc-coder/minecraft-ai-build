package com.henima.battlerestore;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;

/** Asked by the spawning mixins of both versions: may something spawn here? */
public final class SpawnHooks {
	/** Spawn guards by world. Replaced as a whole whenever one changes. */
	static volatile Map<Level, GuardZone[]> server = new IdentityHashMap<>();

	private SpawnHooks() {
	}

	/** Natural spawning, patrols and phantoms. */
	public static boolean blockNatural(Level level, MobCategory category, int x, int z) {
		GuardZone[] zones = server.get(level);
		if (zones == null) return false;
		for (GuardZone g : zones) if (g.contains(x, z) && g.blocks(category)) return true;
		return false;
	}

	public static boolean blockNatural(Level level, Entity e) {
		return blockNatural(level, e.getType().getCategory(), e.getBlockX(), e.getBlockZ());
	}

	/** Monster spawners. */
	public static boolean blockSpawner(Level level, BlockPos pos) {
		GuardZone[] zones = server.get(level);
		if (zones == null) return false;
		for (GuardZone g : zones) if (g.spawners && g.contains(pos.getX(), pos.getZ())) return true;
		return false;
	}
}
