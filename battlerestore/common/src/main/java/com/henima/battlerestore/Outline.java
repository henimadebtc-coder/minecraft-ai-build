package com.henima.battlerestore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Draws zone borders with particles, only to the player who asked to see them. */
final class Outline {
	private static final double RANGE = 48;

	private Outline() {
	}

	static void draw(ZoneManager manager, ServerPlayer p, long now) {
		boolean holding = p.getMainHandItem().is(Content.marker()) || p.getOffhandItem().is(Content.marker());
		ServerLevel level = Compat.levelOf(p);
		String dimension = Compat.dimensionId(level);
		for (WeatherZone w : manager.weather().zones())
			if (w.dimension.equals(dimension) && (holding || w.showUntil > now)) box(p, w.bounds, ParticleTypes.END_ROD);
		for (GuardZone g : manager.guards().zones())
			if (g.dimension.equals(dimension) && (holding || g.showUntil > now)) box(p, g.bounds, ParticleTypes.HAPPY_VILLAGER);
		for (Zone z : manager.zones())
			if (z.dimension.equals(dimension) && (holding || z.showUntil > now)) box(p, z.bounds, ParticleTypes.SOUL_FIRE_FLAME);
		if (!holding) return;
		Selection s = manager.selection(p);
		if (s.a == null || !s.dimension.equals(dimension)) return;
		BlockPos b = s.b == null ? s.a : s.b;
		box(p, Bounds.of(s.a, b, s.depth(), Compat.minY(level), Compat.maxY(level)), ParticleTypes.FLAME);
	}

	/** A ring at the player's height and one a little above, plus the four corner posts. */
	private static void box(ServerPlayer p, Bounds b, SimpleParticleType type) {
		double x0 = b.minX(), x1 = b.maxX() + 1, z0 = b.minZ(), z1 = b.maxZ() + 1;
		double px = p.getX(), py = p.getY(), pz = p.getZ();
		if (px < x0 - RANGE || px > x1 + RANGE || pz < z0 - RANGE || pz > z1 + RANGE) return;
		for (double y = py + 0.2; y < py + 4; y += 2.5) {
			if (y < b.minY() || y > b.maxY() + 1) continue;
			for (double x = Math.max(x0, Math.floor(px - RANGE)); x <= Math.min(x1, px + RANGE); x += 1.5) {
				dot(p, type, x, y, z0);
				dot(p, type, x, y, z1);
			}
			for (double z = Math.max(z0, Math.floor(pz - RANGE)); z <= Math.min(z1, pz + RANGE); z += 1.5) {
				dot(p, type, x0, y, z);
				dot(p, type, x1, y, z);
			}
		}
		for (double y = Math.max(b.minY(), Math.floor(py) - 8); y <= Math.min(b.maxY() + 1, py + 24); y += 1) {
			dot(p, type, x0, y, z0);
			dot(p, type, x1, y, z0);
			dot(p, type, x0, y, z1);
			dot(p, type, x1, y, z1);
		}
	}

	private static void dot(ServerPlayer p, SimpleParticleType type, double x, double y, double z) {
		double dx = x - p.getX(), dz = z - p.getZ();
		if (dx * dx + dz * dz <= RANGE * RANGE) Compat.particle(p, type, x, y, z);
	}
}
