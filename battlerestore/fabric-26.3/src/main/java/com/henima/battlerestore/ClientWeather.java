package com.henima.battlerestore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Per client tick: keeps {@link WeatherView} up to date, redraws recoloured leaves, drops leaves and blows sand. */
final class ClientWeather {
	private static final int REDRAW_RADIUS = 32;
	private static final RandomSource RANDOM = RandomSource.create();
	private static ClientLevel last;

	private ClientWeather() {
	}

	static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level != last) {
			last = level;
			WeatherView.clear();
		}
		Entity eye = mc.getCameraEntity();
		if (level == null || eye == null) return;
		if (level instanceof WeatherHooks.RawWeather raw) {
			WeatherView.worldRain = raw.battlerestore$rawRain(1);
			WeatherView.worldThunder = raw.battlerestore$rawThunder(1);
		}
		if (mc.isPaused()) return;
		WeatherView.tick(eye.getX(), eye.getZ());
		redraw(level, eye);
		particles(level, eye);
	}

	private static void redraw(ClientLevel level, Entity eye) {
		int cx = eye.blockPosition().getX() >> 4, cz = eye.blockPosition().getZ() >> 4;
		int sy0 = level.getMinY() >> 4, sy1 = level.getMaxY() >> 4;
		for (Bounds b : WeatherView.takeDirty()) {
			int x0 = Math.max(b.minX() >> 4, cx - REDRAW_RADIUS), x1 = Math.min(b.maxX() >> 4, cx + REDRAW_RADIUS);
			int z0 = Math.max(b.minZ() >> 4, cz - REDRAW_RADIUS), z1 = Math.min(b.maxZ() >> 4, cz + REDRAW_RADIUS);
			for (int x = x0; x <= x1; x++)
				for (int z = z0; z <= z1; z++)
					for (int y = sy0; y <= sy1; y++) level.setSectionDirtyWithNeighbors(x, y, z);
		}
	}

	private static void particles(ClientLevel level, Entity eye) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		double near = WeatherView.fallingNear();
		int tries = (int) Math.round(near * 60);
		for (int i = 0; i < tries; i++) {
			pos.set(eye.getBlockX() + RANDOM.nextInt(33) - 16, eye.getBlockY() + RANDOM.nextInt(24) - 6, eye.getBlockZ() + RANDOM.nextInt(33) - 16);
			BlockState s = level.getBlockState(pos);
			if (!(s.getBlock() instanceof TintedParticleLeavesBlock)) continue;
			if (RANDOM.nextDouble() > WeatherView.falling(s, pos.getX(), pos.getZ())) continue;
			BlockPos below = pos.below();
			if (!level.getBlockState(below).isAir()) continue;
			level.addParticle(ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, level.getClientLeafTintColor(pos)),
					pos.getX() + RANDOM.nextDouble(), pos.getY() - 0.05, pos.getZ() + RANDOM.nextDouble(), 0, 0, 0);
		}
		if (WeatherView.sandstorm() && WeatherView.fog(1) > 0.3f) {
			BlockParticleOption sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
			for (int i = 0; i < 8; i++)
				level.addParticle(sand, eye.getX() + RANDOM.nextDouble() * 24 - 12, eye.getY() + RANDOM.nextDouble() * 10 - 2, eye.getZ() + RANDOM.nextDouble() * 24 - 12, 0, 0, 0);
		}
	}
}
