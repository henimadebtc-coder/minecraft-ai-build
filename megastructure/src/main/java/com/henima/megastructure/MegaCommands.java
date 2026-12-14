package com.henima.megastructure;

import com.henima.megastructure.gen.Planet;
import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * /megastructure enter | home | near | goto — travel to and around the 巨构 planet.
 * (The world-type "巨构星球" replaces the overworld instead; these commands still work there.)
 */
public final class MegaCommands {
	public static final ResourceKey<Level> PLANET = ResourceKey.create(Registries.DIMENSION, Megastructure.id("planet"));

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> d) {
		d.register(Commands.literal("megastructure")
				.then(Commands.literal("enter").executes(c -> enter(c.getSource())))
				.then(Commands.literal("home").executes(c -> home(c.getSource())))
				.then(Commands.literal("near").executes(c -> near(c.getSource(), false)))
				.then(Commands.literal("goto").executes(c -> near(c.getSource(), true)))
				.then(Commands.literal("colossus").executes(c -> gotoColossus(c.getSource())))
				.then(Commands.literal("selftest").executes(c -> selftest(c.getSource()))));
	}

	/** The level whose generator is a planet: the player's own level if it is one, else the 巨构 dimension. */
	private static ServerLevel planetLevel(CommandSourceStack src) {
		ServerLevel here = src.getLevel();
		if (here.getChunkSource().getGenerator() instanceof PlanetChunkGenerator) return here;
		return src.getServer().getLevel(PLANET);
	}

	private static Planet planetOf(ServerLevel level) {
		if (level != null && level.getChunkSource().getGenerator() instanceof PlanetChunkGenerator g) return g.planet(level.getSeed());
		return null;
	}

	private static void tp(ServerPlayer player, ServerLevel level, double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) + 1;
		player.teleport(new TeleportTransition(level, new Vec3(bx + 0.5, y, bz + 0.5), Vec3.ZERO, player.getYRot(), 0f, TeleportTransition.DO_NOTHING));
	}

	private static int enter(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = src.getPlayerOrException();
		ServerLevel level = src.getServer().getLevel(PLANET);
		if (level == null) {
			src.sendFailure(Component.literal("巨构星球维度没有加载（数据包缺失？）"));
			return 0;
		}
		tp(player, level, 8, 8);
		src.sendSuccess(() -> Component.literal("欢迎来到巨构星球。/megastructure near 查看附近的巨构，/megastructure home 返回。"), false);
		return 1;
	}

	private static int home(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = src.getPlayerOrException();
		player.teleport(TeleportTransition.createDefault(player, TeleportTransition.DO_NOTHING));
		return 1;
	}

	private static int near(CommandSourceStack src, boolean go) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerLevel level = planetLevel(src);
		Planet p = planetOf(level);
		if (p == null) {
			src.sendFailure(Component.literal("巨构星球未加载"));
			return 0;
		}
		Vec3 at = src.getLevel() == level ? src.getPosition() : Vec3.ZERO;
		int ccx = Math.floorDiv((int) at.x, Planet.CELL), ccz = Math.floorDiv((int) at.z, Planet.CELL);
		List<double[]> found = new ArrayList<>();
		List<String> names = new ArrayList<>();
		for (int dx = -3; dx <= 3; dx++)
			for (int dz = -3; dz <= 3; dz++) {
				double[] c = p.centre(ccx + dx, ccz + dz);
				if (c == null) continue;
				found.add(new double[] {c[0], c[1], Math.hypot(c[0] - at.x, c[1] - at.z)});
				names.add(p.describe(ccx + dx, ccz + dz));
			}
		// the colossi of the surrounding regions
		int sx = Math.floorDiv((int) at.x, Planet.SUPER), sz = Math.floorDiv((int) at.z, Planet.SUPER);
		List<com.henima.megastructure.gen.Colossi.Colossus> big = new ArrayList<>();
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				for (var c : p.colossi(sx + dx, sz + dz)) big.add(c);
		big.sort((a, b) -> Double.compare(Math.hypot(a.xf.ox - at.x, a.xf.oz - at.z), Math.hypot(b.xf.ox - at.x, b.xf.oz - at.z)));
		if (!go) {
			for (int i = 0; i < Math.min(3, big.size()); i++) {
				var c = big.get(i);
				String line = String.format("§6主巨构§r %s — %s  @ %d, %d  (%.0f 格)", c.kind, c.purpose, (int) c.xf.ox, (int) c.xf.oz,
						Math.hypot(c.xf.ox - at.x, c.xf.oz - at.z));
				src.sendSuccess(() -> Component.literal(line), false);
			}
		}
		Integer[] idx = new Integer[found.size()];
		for (int i = 0; i < idx.length; i++) idx[i] = i;
		java.util.Arrays.sort(idx, (a, b) -> Double.compare(found.get(a)[2], found.get(b)[2]));
		if (idx.length == 0) {
			src.sendFailure(Component.literal("附近没有巨构"));
			return 0;
		}
		if (go) {
			double[] c = found.get(idx[0]);
			// stand off from the centre so you arrive with a view of it
			double ang = Math.atan2(at.z - c[1], at.x - c[0]);
			double sx = c[0] + Math.cos(ang) * 380, sz = c[1] + Math.sin(ang) * 380;
			tp(src.getPlayerOrException(), level, sx, sz);
			src.sendSuccess(() -> Component.literal("前往巨构: " + names.get(idx[0])), false);
			return 1;
		}
		for (int i = 0; i < Math.min(6, idx.length); i++) {
			double[] c = found.get(idx[i]);
			String line = String.format("%s  @ %d, %d  (%.0f 格)", names.get(idx[i]), (int) c[0], (int) c[1], c[2]);
			src.sendSuccess(() -> Component.literal(line), false);
		}
		return idx.length;
	}

	/** Teleports to a viewpoint in front of the nearest colossus. */
	private static int gotoColossus(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerLevel level = planetLevel(src);
		Planet p = planetOf(level);
		if (p == null) {
			src.sendFailure(Component.literal("巨构星球未加载"));
			return 0;
		}
		Vec3 at = src.getLevel() == level ? src.getPosition() : Vec3.ZERO;
		var c = p.nearestColossus(at.x, at.z);
		if (c == null) {
			src.sendFailure(Component.literal("附近没有主巨构"));
			return 0;
		}
		// stand on the plain in front of it (local -v side), far enough to take it in
		double v = c.front - 450;
		double x = c.xf.wx(0, v), z = c.xf.wz(0, v);
		ServerPlayer player = src.getPlayerOrException();
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) + 1;
		float yaw = (float) Math.toDegrees(Math.atan2(-(c.xf.ox - x), c.xf.oz - z));
		player.teleport(new TeleportTransition(level, new Vec3(bx + 0.5, y, bz + 0.5), Vec3.ZERO, yaw, -10f, TeleportTransition.DO_NOTHING));
		src.sendSuccess(() -> Component.literal("§6" + c.kind + "§r — " + c.purpose), false);
		return 1;
	}

	/** Generates the columns at a few site centres and reports what is actually there. */
	private static int selftest(CommandSourceStack src) {
		ServerLevel level = planetLevel(src);
		Planet p = planetOf(level);
		if (p == null) {
			src.sendFailure(Component.literal("selftest: no planet level"));
			return 0;
		}
		int ok = 0;
		for (int cx = -2; cx <= 2; cx++)
			for (int cz = -2; cz <= 2; cz++) {
				double[] c = p.centre(cx, cz);
				if (c == null) continue;
				int x = (int) c[0], z = (int) c[1];
				level.getChunk(x >> 4, z >> 4); // forces full generation
				int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				int solid = 0;
				for (int y = level.getMinY(); y < level.getMaxY(); y++)
					if (!level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).isAir()) solid++;
				String block = level.getBlockState(new net.minecraft.core.BlockPos(x, top - 1, z)).getBlock().getDescriptionId();
				String line = String.format("selftest %s @ %d,%d: surface-y=%d top=%s solid=%d (terrain %d)", p.describe(cx, cz), x, z, top, block, solid, p.surface(x, z));
				src.sendSuccess(() -> Component.literal(line), false);
				if (top > p.surface(x, z) + 5) ok++;
			}
		var big = p.nearestColossus(0, 0);
		if (big != null) {
			int x = (int) big.xf.ox, z = (int) big.xf.oz;
			level.getChunk(x >> 4, z >> 4);
			int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
			String line = String.format("selftest colossus %s @ %d,%d: surface-y=%d top=%s", big.kind, x, z, top,
					level.getBlockState(new net.minecraft.core.BlockPos(x, top - 1, z)).getBlock().getDescriptionId());
			src.sendSuccess(() -> Component.literal(line), false);
		}
		final int fok = ok;
		src.sendSuccess(() -> Component.literal("selftest: " + fok + " site columns rise above the terrain; dimension height " + level.getMinY() + ".." + level.getMaxY()), false);
		return ok;
	}

	private MegaCommands() {}
}
