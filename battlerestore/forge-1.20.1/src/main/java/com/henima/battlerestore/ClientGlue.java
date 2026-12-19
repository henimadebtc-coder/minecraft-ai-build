package com.henima.battlerestore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Client side of the weather stations (1.20.1). */
final class ClientGlue {
	private static final int REDRAW_RADIUS = 32;
	private static final RandomSource RANDOM = RandomSource.create();
	private static ClientLevel last;

	private ClientGlue() {
	}

	static void init() {
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
			if (e.phase == TickEvent.Phase.END) tick(Minecraft.getInstance());
		});
		MinecraftForge.EVENT_BUS.addListener(ClientGlue::fog);
		MinecraftForge.EVENT_BUS.addListener(ClientGlue::fogColor);
	}

	private static void tick(Minecraft mc) {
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
		int cx = eye.blockPosition().getX() >> 4, cz = eye.blockPosition().getZ() >> 4;
		int sy0 = level.getMinBuildHeight() >> 4, sy1 = (level.getMaxBuildHeight() - 1) >> 4;
		for (Bounds b : WeatherView.takeDirty()) {
			int x0 = Math.max(b.minX() >> 4, cx - REDRAW_RADIUS), x1 = Math.min(b.maxX() >> 4, cx + REDRAW_RADIUS);
			int z0 = Math.max(b.minZ() >> 4, cz - REDRAW_RADIUS), z1 = Math.min(b.maxZ() >> 4, cz + REDRAW_RADIUS);
			for (int x = x0; x <= x1; x++)
				for (int z = z0; z <= z1; z++)
					for (int y = sy0; y <= sy1; y++) mc.levelRenderer.setSectionDirty(x, y, z);
		}
		particles(mc, level, eye);
	}

	private static void particles(Minecraft mc, ClientLevel level, Entity eye) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int tries = (int) Math.round(WeatherView.fallingNear() * 60);
		for (int i = 0; i < tries; i++) {
			pos.set(eye.getBlockX() + RANDOM.nextInt(33) - 16, eye.getBlockY() + RANDOM.nextInt(24) - 6, eye.getBlockZ() + RANDOM.nextInt(33) - 16);
			BlockState s = level.getBlockState(pos);
			if (!s.is(BlockTags.LEAVES) || RANDOM.nextDouble() > WeatherView.falling(s, pos.getX(), pos.getZ())) continue;
			if (!level.getBlockState(pos.below()).isAir()) continue;
			mc.particleEngine.add(new FallingLeaf(level, pos.getX() + RANDOM.nextDouble(), pos.getY() - 0.05, pos.getZ() + RANDOM.nextDouble(), s, pos.immutable()));
		}
		if (WeatherView.sandstorm() && WeatherView.fog(1) > 0.3f) {
			BlockParticleOption sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
			for (int i = 0; i < 8; i++)
				level.addParticle(sand, eye.getX() + RANDOM.nextDouble() * 24 - 12, eye.getY() + RANDOM.nextDouble() * 10 - 2, eye.getZ() + RANDOM.nextDouble() * 24 - 12, 0, 0, 0);
		}
	}

	private static void fog(ViewportEvent.RenderFog e) {
		float a = WeatherView.fog((float) e.getPartialTick());
		if (a <= 0.001f || e.getType() != FogType.NONE) return;
		e.setNearPlaneDistance(Mth.lerp(a, e.getNearPlaneDistance(), 0));
		e.setFarPlaneDistance(Mth.lerp(a, e.getFarPlaneDistance(), WeatherView.fogEnd()));
		e.setCanceled(true);
	}

	private static void fogColor(ViewportEvent.ComputeFogColor e) {
		float a = WeatherView.fog((float) e.getPartialTick());
		if (a <= 0.001f || e.getCamera().getFluidInCamera() != FogType.NONE) return;
		int c = WeatherView.fogColor();
		float light = Math.max(e.getRed(), Math.max(e.getGreen(), e.getBlue()));
		float k = Math.max(0.12f, Math.min(1, light / 0.75f)), t = a * 0.9f;
		e.setRed(Mth.lerp(t, e.getRed(), (c >> 16 & 255) / 255f * k));
		e.setGreen(Mth.lerp(t, e.getGreen(), (c >> 8 & 255) / 255f * k));
		e.setBlue(Mth.lerp(t, e.getBlue(), (c & 255) / 255f * k));
	}

	/** A piece of a leaf that drifts down, in the leaf's (seasonal) colour. */
	private static final class FallingLeaf extends TerrainParticle {
		private final float sway = RANDOM.nextFloat() * 6.28f;

		FallingLeaf(ClientLevel level, double x, double y, double z, BlockState state, BlockPos pos) {
			super(level, x, y, z, 0, 0, 0, state, pos);
			int c = Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0);
			if (c != -1) {
				rCol = (c >> 16 & 255) / 255f;
				gCol = (c >> 8 & 255) / 255f;
				bCol = (c & 255) / 255f;
			}
			xd = (RANDOM.nextDouble() - 0.5) * 0.02;
			yd = -0.02;
			zd = (RANDOM.nextDouble() - 0.5) * 0.02;
			gravity = 0.04f;
			lifetime = 90 + RANDOM.nextInt(70);
			quadSize = 0.09f + RANDOM.nextFloat() * 0.03f;
		}

		@Override
		public void tick() {
			super.tick();
			xd += Math.sin(age * 0.18 + sway) * 0.003;
			zd += Math.cos(age * 0.13 + sway) * 0.003;
		}
	}
}
