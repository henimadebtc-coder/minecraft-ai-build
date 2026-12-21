package com.henima.battlerestore;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

/**
 * Builds a small town on a flat world, wrecks it in every way we can think of, and checks that it comes
 * back block for block. Run by CI in development servers; left out of the released jar.
 */
final class SelfTest implements Consumer<MinecraftServer> {
	private record Step(String name, int timeout, BooleanSupplier done) {
	}

	private final String phase;
	private final List<Step> steps = new ArrayList<>();
	private final RandomSource random = RandomSource.create(42);
	private MinecraftServer server;
	private ServerLevel level;
	private Zone zone;
	private int at = -1, waited, failures, checks;
	private long mark, slowest, totalNanos, measured;
	private final Map<BlockPos, BlockState> truth = new HashMap<>();
	private final Map<BlockPos, CompoundTag> truthData = new HashMap<>();
	private final List<UUID> truthEntities = new ArrayList<>();

	/** First free block above the flat world's grass. */
	private static final int G = -60;
	/** The town stands far from the world spawn, whose chunks never unload in 1.20.1. A multiple of 16. */
	private static final int O = 1600;
	private static final BlockPos CORE = pos(30, G, 30);
	private static final BlockPos CHEST = pos(4, G, 4), SIGN = pos(5, G + 2, 1), INTRUDER_CHEST = pos(-6, G, -6);

	private static BlockPos pos(int x, int y, int z) {
		return new BlockPos(x + O, y, z + O);
	}

	/** "x y z" for commands. */
	private static String at(double x, double y, double z) {
		return (x == Math.rint(x) ? String.valueOf((long) x + O) : String.valueOf(x + O)) + " " + (long) y + " " + (z == Math.rint(z) ? String.valueOf((long) z + O) : String.valueOf(z + O));
	}

	SelfTest(String phase) {
		this.phase = phase;
	}

	@Override
	public void accept(MinecraftServer s) {
		if (at < 0) {
			server = s;
			level = s.overworld();
			at = 0;
			Zone.alwaysTrace = true;
			switch (phase) {
				case "1" -> first();
				case "2" -> second();
				case "weapons" -> weapons();
				case "player" -> player();
				default -> throw new IllegalArgumentException(phase);
			}
			log("phase " + phase + ", " + steps.size() + " steps");
		}
		if (at >= steps.size()) return;
		slowest = Math.max(slowest, ZoneManager.lastTickNanos);
		totalNanos += ZoneManager.lastTickNanos;
		measured++;
		Step step = steps.get(at);
		try {
			if (step.done.getAsBoolean()) next();
			else if (++waited > step.timeout) {
				fail(step.name, "timed out after " + step.timeout + " ticks; damage " + (zone == null ? "-" : zone.damage()) + ", next in " + (zone == null ? "-" : zone.secondsToRestore(ZoneManager.get().clock()) + " s, last combat " + zone.lastCombat) + ", differs " + differences().size() + " " + sample());
				next();
			}
		} catch (Throwable t) {
			ZoneManager.LOG.error("[selftest] exception in step {}", step.name, t);
			fail(step.name, t.toString());
			next();
		}
	}

	private void next() {
		at++;
		waited = 0;
		if (at == steps.size()) {
			log("RESULT phase " + phase + ": " + checks + " checks, " + failures + " failures");
			server.halt(false);
		}
	}

	private void step(String name, int timeout, BooleanSupplier done) {
		steps.add(new Step(name, timeout, done));
	}

	private void run(String name, Runnable r) {
		step(name, 0, () -> {
			r.run();
			return true;
		});
	}

	private void pause(int ticks) {
		step("pause", ticks + 1, () -> waited >= ticks);
	}

	// ------------------------------------------------------------------ the scenario

	private void first() {
		pause(40);
		run("load", () -> command("forceload add " + (O - 48) + " " + (O - 48) + " " + (O + 63) + " " + (O + 63)));
		pause(60);
		run("build", this::buildTown);
		pause(100);
		run("create", () -> {
			set(CORE, "battlerestore:restore_core");
			Component error = ZoneManager.get().create(null, level, Bounds.chunks(CORE, 5, 16, Compat.minY(level), Compat.maxY(level)), CORE);
			check("zone is created", error == null, String.valueOf(error));
			zone = ZoneManager.get().byCore(level, CORE);
			zone.delaySeconds = 10;
			zone.speed = 600;
			check("overlap is refused", ZoneManager.get().create(null, level, new Bounds(O, -64, O, O + 5, 100, O + 5), CORE.above()) != null, "");
		});
		step("remember", 1200, () -> zone.status == Zone.Status.READY);
		run("truth", () -> {
			recordTruth();
			check("nothing is damaged at first", differences().isEmpty(), sample());
			check("core shows that it is armed", level.getBlockState(CORE).getValue(RestoreCoreBlock.MODE) == 1, "");
			check("the sign has text", String.valueOf(truthData.get(SIGN)).contains("zone"), "" + truthData.get(SIGN));
			log("remembered " + zone.blockCount + " blocks, " + truthData.size() + " block entities, " + truthEntities.size() + " decorations, " + zone.snapshot.bytes() / 1024 + " KB");
		});

		// 1. everything at once, then the timer
		run("attack", this::attack);
		pause(90);
		int[] seen = new int[2];
		run("count", () -> {
			seen[0] = differences().size();
			seen[1] = zone.damage();
			log("destroyed " + seen[0] + " blocks");
			check("the attack did something", seen[0] > 400, "" + seen[0]);
			mark = level.getServer().getTickCount();
		});
		pause(45);
		run("patience", () -> {
			check("all damage is noticed", Math.abs(zone.damage() - differences().size()) <= missingEntities(), zone.damage() + " vs " + differences().size());
			check("nothing is rebuilt during the delay", differences().size() >= seen[0], differences().size() + " < " + seen[0]);
			resetTimes();
		});
		step("rebuild", 2400, this::whole);
		run("compare", () -> {
			log("rebuilt after " + (server.getTickCount() - mark) / 20 + " s");
			check("fires do not hold up the rebuilding", server.getTickCount() - mark < 900, "");
			times("rebuilding");
			compare("after TNT, fire, digging and building");
			check("items of the intruder's chest were dropped, not lost", !level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(INTRUDER_CHEST).inflate(3), e -> e.getItem().is(Compat.item("gold_ingot"))).isEmpty(), "");
		});

		// 2. automatic off; somebody stands where a wall belongs; redstone pulse
		run("manual", () -> {
			Zone.alwaysWatched = true;
			zone.automatic = false;
			command("fill " + at(0, G, 0) + " " + at(12, (G + 5), 0) + " air");
			command("summon minecraft:villager " + at(3.5, G, 0.5) + " {NoAI:1b,NoGravity:1b}");
			// another one on a platform he built himself
			command("setblock " + at(-5, G + 9, -5) + " cobblestone");
			command("summon minecraft:villager " + at(-4.5, G + 10, -4.5) + " {NoAI:1b,NoGravity:1b}");
		});
		pause(400);
		run("still broken", () -> {
			check("automatic off means nothing happens", differences().size() >= 60, "" + differences().size());
			command("setblock " + at(31, G, 30) + " redstone_block");
		});
		step("pulse", 400, () -> waited > 60 && !zone.isRestoring());
		run("villager", () -> {
			List<BlockPos> left = differences();
			check("nobody loses the block under his feet", left.remove(pos(-5, G + 9, -5)), "");
			check("only the blocks inside the villager are missing", left.size() >= 1 && left.size() <= 3, left.size() + " " + sample());
			for (Entity e : level.getEntities((Entity) null, new AABB(pos(-5, G + 10, -5)).inflate(1), Compat::isInTheWay)) e.discard();
			var v = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(O, G, O, O + 12, G + 3, O + 2), e -> !(e instanceof ArmorStand));
			check("the villager is unharmed", v.size() == 1 && v.get(0).getHealth() >= v.get(0).getMaxHealth(), "" + v);
			v.forEach(Entity::discard);
			command("setblock " + at(31, G, 30) + " air");
		});
		step("gap closes", 2400, this::whole);
		run("compare", () -> {
			compare("after the villager left, although automatic is off");
			zone.automatic = true;
			zone.delaySeconds = 5;
		});

		// 3. the pace a player sees
		run("pace", () -> {
			zone.speed = 60;
			command("fill " + at(0, G, 0) + " " + at(12, (G + 6), 12) + " air");
		});
		step("pace starts", 400, () -> zone.isRestoring());
		run("pace mark", () -> {
			mark = server.getTickCount();
			seen[0] = zone.damage();
		});
		step("pace ends", 4000, this::whole);
		run("pace result", () -> {
			double perSecond = seen[0] * 20.0 / (server.getTickCount() - mark);
			check("about 60 blocks per second", perSecond > 40 && perSecond < 66, String.format("%.1f for %d blocks", perSecond, seen[0]));
			compare("after clearing a whole house");
			command("fill " + at(0, G, 0) + " " + at(12, G + 6, 12) + " air");
		});
		step("rebuilding again", 400, () -> zone.isRestoring());
		pause(40);
		run("switch off", () -> zone.automatic = false);
		pause(50);
		run("switched off", () -> seen[0] = differences().size());
		pause(100);
		run("stopped", () -> {
			check("switching automatic off stops a rebuild under way", seen[0] > 100 && differences().size() == seen[0] && !zone.isRestoring(), seen[0] + " -> " + differences().size());
			zone.automatic = true;
			zone.speed = 600;
		});
		step("and on again", 1200, this::whole);

		// 4. container contents switched off
		run("contents off", () -> {
			zone.restoreContents = false;
			level.setBlock(CHEST, Blocks.AIR.defaultBlockState(), 3);
		});
		step("chest", 600, () -> waited > 60 && whole());
		run("chest is empty", () -> {
			check("chest is back", level.getBlockState(CHEST).is(Blocks.CHEST), "");
			check("and empty", level.getBlockEntity(CHEST) instanceof Container c && c.isEmpty(), "");
			zone.restoreContents = true;
			level.setBlock(CHEST, Blocks.AIR.defaultBlockState(), 3);
		});
		step("chest", 600, () -> waited > 60 && whole());
		run("chest is full", () -> compare("contents are back"));

		// 5. remembering ruins by mistake, and undoing that
		run("ruin", () -> {
			zone.automatic = false;
			command("fill " + at(0, (G + 1), 0) + " " + at(12, (G + 8), 12) + " air");
		});
		pause(60);
		run("remember ruins", () -> zone.startCapture());
		step("remember ruins", 1200, () -> zone.status == Zone.Status.READY);
		pause(60);
		run("undo", () -> {
			check("ruins count as the original now", zone.damage() == 0, "" + zone.damage());
			check("a previous memory is kept", ZoneManager.get().hasPrevious(zone), "");
			check("undo works", ZoneManager.get().undoRemember(zone), "");
			zone.restoreNow();
		});
		step("undo", 1200, () -> waited > 60 && whole());
		run("compare", () -> compare("after undoing a wrong update"));

		// 6. everybody leaves before the repair starts
		run("leave", () -> {
			Zone.alwaysWatched = false;
			zone.automatic = true;
			zone.delaySeconds = 20;
			command("fill " + at(0, G, 0) + " " + at(12, (G + 8), 12) + " air");
			command("forceload remove all");
		});
		step("chunks unload", 1200, () -> level.getChunkSource().getChunkNow(O / 16, O / 16) == null);
		run("far away", () -> check("damage is remembered while unloaded", zone.damage() > 300, "" + zone.damage()));
		step("repair in absence", 2400, () -> zone.damage() == 0 && !zone.isRestoring());
		run("come back", () -> command("forceload add " + (O - 48) + " " + (O - 48) + " " + (O + 63) + " " + (O + 63)));
		pause(100);
		run("compare", () -> compare("after everybody had left"));

		// 7. a weather station over the battle zone
		weather();

		// 8. a spawn guard
		guard();

		// 9. the server stops with the town in ruins
		run("last attack", () -> {
			zone.delaySeconds = 30;
			attack();
		});
		pause(90);
		run("stop", () -> {
			check("there is damage to carry over", zone.damage() > 400, "" + zone.damage());
			saveTruth();
		});
	}

	private WeatherZone wz;
	private static final BlockPos STATION = pos(-2, G, -2);

	private void weather() {
		run("station", () -> {
			zone.delaySeconds = 5;
			set(STATION, "battlerestore:weather_station");
			Weathers w = ZoneManager.get().weather();
			Component error = w.create(null, level, Bounds.chunks(STATION, 5, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level)), STATION);
			check("a weather area is created", error == null, String.valueOf(error));
			wz = w.byStation(level, STATION);
			check("weather areas may not overlap", w.create(null, level, new Bounds(O, -64, O, O + 3, 100, O + 3), STATION.above()) != null, "");
			command("weather clear");
			wz.weather = WeatherZone.Weather.RAIN;
			w.changed();
		});
		pause(30);
		run("rain", () -> {
			check("the station shows it is running", level.getBlockState(STATION).getValue(RestoreCoreBlock.MODE) == 1, "");
			check("it rains in the area while the world is dry", level.isRainingAt(pos(20, G + 40, 20)), "");
			check("but not outside", !level.isRainingAt(pos(150, G + 40, 150)), "");
			check("a station put up inside a battle zone is not cleared", zone.damage() == 0, zone.damage() + " " + sample());
			command("weather rain");
			wz.weather = WeatherZone.Weather.CLEAR;
			ZoneManager.get().weather().changed();
		});
		pause(30);
		run("clear", () -> {
			check("an always-clear area stays dry in the rain", !level.isRainingAt(pos(20, G + 40, 20)), "");
			check("while it rains outside", level.isRainingAt(pos(150, G + 40, 150)), "");
			command("weather clear");
			wz.weather = WeatherZone.Weather.SNOW;
			ZoneManager.get().weather().changed();
		});
		step("snow settles", 1200, () -> count(s -> s.is(Blocks.SNOW)) > 60);
		pause(60);
		run("snow is weather", () -> {
			log("snow on " + count(s -> s.is(Blocks.SNOW)) + " columns");
			check("the battle zone does not count snow as damage", zone.damage() == 0, zone.damage() + " " + sample());
			wz.weather = WeatherZone.Weather.THUNDER;
			ZoneManager.get().weather().changed();
		});
		step("lightning", 2400, () -> !level.getEntitiesOfClass(net.minecraft.world.entity.LightningBolt.class, area(wz.bounds)).isEmpty());
		pause(80);
		run("harmless lightning", () -> {
			check("lightning sets nothing on fire", count(s -> s.getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock) == 0, "");
			wz.pickSeason(2);
			wz.changeRate *= 30;
			ZoneManager.get().weather().changed();
		});
		step("autumn", 600, () -> !wz.changing());
		step("snow melts", 6000, () -> count(s -> s.is(Blocks.SNOW)) == 0);
		step("leaves fall", 2400, () -> count(s -> Compat.isSeasonalCover(s) && !s.is(Blocks.SNOW)) > 0 || !Compat.LEAF_LITTER);
		pause(60);
		run("autumn result", () -> {
			check("it is autumn", wz.season() == 2 && wz.phase >= 2 && wz.phase < 3, "" + wz.phase);
			log("fallen leaves on " + count(s -> Compat.isSeasonalCover(s) && !s.is(Blocks.SNOW)) + " columns");
			check("the battle zone does not count fallen leaves as damage", zone.damage() == 0, zone.damage() + " " + sample());
			wz.autoSeasons = true;
			wz.seasonMinutes = 5;
			mark = (long) (wz.phase * 1e6);
		});
		pause(100);
		run("seasons go round", () -> {
			double d = wz.phase - mark / 1e6;
			check("seasons move by themselves", d > 0.012 && d < 0.022, "" + d);
			wz.weather = WeatherZone.Weather.FOG;
			ZoneManager.get().weather().changed();
		});
		pause(10);
	}

	private AABB area(Bounds b) {
		return new AABB(b.minX(), Compat.minY(level), b.minZ(), b.maxX() + 1, Compat.maxY(level), b.maxZ() + 1);
	}

	/** Columns of the weather area whose top (or the ground under trees) matches. */
	private int count(java.util.function.Predicate<BlockState> what) {
		int n = 0;
		Bounds b = wz.bounds;
		for (int x = b.minX(); x <= b.maxX(); x++)
			for (int z = b.minZ(); z <= b.maxZ(); z++) {
				int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
				int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				if (what.test(level.getBlockState(new BlockPos(x, top, z))) || ground != top && what.test(level.getBlockState(new BlockPos(x, ground, z)))) n++;
			}
		return n;
	}

	// ------------------------------------------------------------------ spawn guards

	private GuardZone gz;
	private static final BlockPos GUARD = pos(-6, G, 10);

	private void guard() {
		run("guard", () -> {
			set(GUARD, "battlerestore:spawn_guard");
			Guards g = ZoneManager.get().guards();
			Component error = g.create(null, level, Bounds.chunks(GUARD, 3, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level)), GUARD);
			check("a spawn guard area is created", error == null, String.valueOf(error));
			gz = g.byDevice(level, GUARD);
			check("guard areas may not overlap", g.create(null, level, new Bounds(O, -64, O, O + 3, 100, O + 3), GUARD.above()) != null, "");
			for (int i = 0; i < 3; i++) command("summon minecraft:creeper " + at(-20 + i * 2, G, -14) + (i == 0 ? " {CustomName:'\"Bob\"'}" : ""));
			for (int i = 0; i < 2; i++) command("summon minecraft:creeper " + at(44 + i * 2, G, 44));
		});
		pause(5);
		run("guard settings", () -> {
			Guards g = ZoneManager.get().guards();
			BlockPos in = pos(-20, G, -14), out = pos(44, G, 44);
			check("the guard shows it is running", level.getBlockState(GUARD).getValue(RestoreCoreBlock.MODE) == 1, "");
			check("monsters may not spawn by themselves in the area", SpawnHooks.blockNatural(level, net.minecraft.world.entity.MobCategory.MONSTER, in.getX(), in.getZ()), "");
			check("they still may outside", !SpawnHooks.blockNatural(level, net.minecraft.world.entity.MobCategory.MONSTER, out.getX(), out.getZ()), "");
			check("animals may, unless asked", !SpawnHooks.blockNatural(level, net.minecraft.world.entity.MobCategory.CREATURE, in.getX(), in.getZ()), "");
			check("spawners inside stand still", SpawnHooks.blockSpawner(level, in) && !SpawnHooks.blockSpawner(level, out), "");
			int n = g.monstersInside(gz).size();
			check("monsters inside are counted, named ones not", n == 2, "" + n);
			check("clearing takes them away", g.clear(gz) == 2, "");
			gz.animals = true;
			gz.spawners = false;
			g.changed();
		});
		pause(3);
		run("guard switches", () -> {
			BlockPos in = pos(-20, G, -14);
			check("animals can be kept out too", SpawnHooks.blockNatural(level, net.minecraft.world.entity.MobCategory.CREATURE, in.getX(), in.getZ()), "");
			check("spawners can be left working", !SpawnHooks.blockSpawner(level, in), "");
			check("the named monster stays, and those outside", monsters(pos(-20, G, -14), 6) == 1 && monsters(pos(44, G, 44), 6) == 2, monsters(pos(-20, G, -14), 6) + " " + monsters(pos(44, G, 44), 6));
			check("a guard put up inside a battle zone is not cleared", zone.damage() == 0, zone.damage() + " " + sample());
			for (int i = 0; i < 2; i++) command("summon minecraft:creeper " + at(-14, G, -14 + i * 2));
			gz.sweep = true;
			ZoneManager.get().guards().changed();
		});
		step("monsters that walk in are taken away", 60, () -> ZoneManager.get().guards().monstersInside(gz).isEmpty());
		run("spawn mixins", () -> {
			check("the spawning mixins are in place", spawnMixins(), "");
			gz.sweep = false;
			ZoneManager.get().guards().changed();
		});
	}

	/** Whether every spawning class carries this mod's handler. */
	static boolean spawnMixins() {
		for (String c : new String[] {"net.minecraft.world.level.NaturalSpawner", "net.minecraft.world.level.BaseSpawner", "net.minecraft.world.level.levelgen.PatrolSpawner",
				"net.minecraft.world.level.levelgen.PhantomSpawner"}) {
			boolean found = false;
			try {
				for (java.lang.reflect.Method m : Class.forName(c, true, SelfTest.class.getClassLoader()).getDeclaredMethods()) found |= m.getName().endsWith("battlerestore$guard");
			} catch (ClassNotFoundException e) {
				log(c + " not found");
			}
			if (!found) {
				log("no spawn guard handler in " + c);
				return false;
			}
		}
		return true;
	}

	private int monsters(BlockPos at, int r) {
		return monstersAround(level, at, r);
	}

	/** Monsters within r blocks (sideways) of a point, up to four blocks above it. */
	static int monstersAround(ServerLevel level, BlockPos at, int r) {
		return level.getEntitiesOfClass(Entity.class, new AABB(at.getX() - r, at.getY() - 1, at.getZ() - r, at.getX() + r + 1, at.getY() + 4, at.getZ() + r + 1),
				e -> e.isAlive() && e.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER).size();
	}

	/** A closed stone room on the ground: pitch dark inside, so monsters can always spawn there. */
	static void darkRoom(ServerLevel level, BlockPos c, int r) {
		BlockState stone = Blocks.STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
		for (int x = -r - 1; x <= r + 1; x++)
			for (int z = -r - 1; z <= r + 1; z++) {
				boolean wall = Math.abs(x) == r + 1 || Math.abs(z) == r + 1;
				level.setBlock(c.offset(x, -1, z), stone, 2 | 16);
				for (int y = 0; y < 3; y++) level.setBlock(c.offset(x, y, z), wall ? stone : air, 2 | 16);
				level.setBlock(c.offset(x, 3, z), stone, 2 | 16);
			}
	}

	/** Lets the game try to spawn monsters naturally at random spots of a room; answers how many came. */
	static int naturalSpawns(ServerLevel level, BlockPos c, int r, int tries, RandomSource random) {
		int before = monstersAround(level, c, r);
		for (int i = 0; i < tries; i++)
			net.minecraft.world.level.NaturalSpawner.spawnCategoryForPosition(net.minecraft.world.entity.MobCategory.MONSTER, level,
					c.offset(random.nextInt(2 * r + 1) - r, 0, random.nextInt(2 * r + 1) - r));
		return monstersAround(level, c, r) - before;
	}

	private void second() {
		run("load", () -> {
			loadTruth();
			zone = ZoneManager.get().zone(1);
			check("zone survived the restart", zone != null && zone.status == Zone.Status.READY, "");
			check("so did its damage", zone.damage() > 400, "" + zone.damage());
			check("and its settings", zone.delaySeconds == 30 && zone.speed == 600, "");
			wz = ZoneManager.get().weather().zone(1);
			check("the weather station survived the restart", wz != null && wz.weather == WeatherZone.Weather.FOG && wz.autoSeasons && wz.season() == 2, wz == null ? "none" : wz.weather + " " + wz.phase);
			gz = ZoneManager.get().guards().zone(1);
			check("the spawn guard survived the restart", gz != null && gz.monsters && gz.animals && !gz.spawners && !gz.sweep, gz == null ? "none" : gz.toJson().toString());
			command("forceload add " + (O - 48) + " " + (O - 48) + " " + (O + 63) + " " + (O + 63));
		});
		step("rebuild", 3000, this::whole);
		pause(60);
		run("compare", () -> {
			compare("after a restart");
			check("the guard is in force again", SpawnHooks.blockNatural(level, net.minecraft.world.entity.MobCategory.MONSTER, GUARD.getX(), GUARD.getZ()), "");
		});

		// a big city: 33×33 chunks
		BlockPos far = new BlockPos(5000, G, 5000);
		Zone[] big = new Zone[1];
		run("big", () -> {
			Component error = ZoneManager.get().create(null, level, Bounds.chunks(far, 33, 16, Compat.minY(level), Compat.maxY(level)), far);
			check("a 528×528 zone is accepted", error == null, String.valueOf(error));
			big[0] = ZoneManager.get().byCore(level, far);
			check("a 1000×1000 one is not", ZoneManager.get().create(null, level, new Bounds(-9000, 0, 0, -8001, 100, 999), far.above()) != null, "");
			resetTimes();
			mark = server.getTickCount();
		});
		step("big", 12000, () -> big[0].status == Zone.Status.READY);
		run("big result", () -> {
			log("remembered 528×528 in " + (server.getTickCount() - mark) / 20 + " s, " + big[0].snapshot.bytes() / 1024 + " KB");
			times("remembering");
			resetTimes();
		});
		pause(200);
		run("idle", () -> {
			times("idle with two zones");
			ZoneManager.get().delete(big[0]);
			check("deleting works", ZoneManager.get().zones().size() == 1, "");
		});
	}

	/** Everything that flies or explodes in the installed weapon mods is dropped on the town; so are their own blocks. */
	private void weapons() {
		pause(40);
		run("load", () -> command("forceload add " + (O - 48) + " " + (O - 48) + " " + (O + 63) + " " + (O + 63)));
		pause(60);
		List<String> placed = new ArrayList<>();
		run("build", () -> {
			buildTown();
			// a shelf with every block of the other mods, in the open
			int n = 0;
			for (net.minecraft.world.level.block.Block b : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
				String id = Compat.stateToString(b.defaultBlockState());
				String mod = id.substring(0, id.indexOf(':'));
				if (mod.equals("minecraft") || mod.equals("battlerestore") || b.defaultBlockState().getCollisionShape(level, CORE).isEmpty()) continue;
				set(-14 + n % 20 * 2, 0, 32 + n / 20 * 2, id);
				placed.add(id);
				n++;
			}
			log("placed " + n + " blocks of other mods: " + placed);
			// TaCZ keeps the model of a workbench in its data; an item sets it, a bare block does not
			int tables = 0;
			for (int i = 0; i < n; i++) {
				BlockEntity be = level.getBlockEntity(pos(-14 + i % 20 * 2, G, 32 + i / 20 * 2));
				if (be == null) continue;
				CompoundTag tag = Compat.saveBlockEntity(level, be);
				if (placed.get(i).startsWith("tacz:") && placed.get(i).contains("workbench")) tag.putString("BlockId", "tacz:test_model_" + tables++);
				Compat.loadBlockEntity(level, be, tag, true);
			}
			log(tables + " workbenches got a model");
		});
		pause(60);
		run("create", () -> {
			set(CORE, "battlerestore:restore_core");
			Component error = ZoneManager.get().create(null, level, Bounds.chunks(CORE, 5, 16, Compat.minY(level), Compat.maxY(level)), CORE);
			check("zone is created", error == null, String.valueOf(error));
			zone = ZoneManager.get().byCore(level, CORE);
			zone.delaySeconds = 600;
			zone.speed = 600;
		});
		step("remember", 1200, () -> zone.status == Zone.Status.READY);
		run("truth", this::recordTruth);
		run("weather on a real server", () -> {
			BlockPos station = pos(-2, G, -2);
			set(station, "battlerestore:weather_station");
			ZoneManager.get().weather().create(null, level, Bounds.chunks(station, 3, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level)), station);
			wz = ZoneManager.get().weather().byStation(level, station);
			wz.weather = WeatherZone.Weather.RAIN;
			ZoneManager.get().weather().changed();
		});
		pause(10);
		run("rain on a real server", () -> {
			check("the weather mixins work outside the development setup", level.isRainingAt(pos(4, G + 40, 4)) && !level.isRainingAt(pos(200, G + 40, 200)), "");
			check("so do the spawning mixins", spawnMixins(), "");
			wz.weather = WeatherZone.Weather.CLEAR;
			ZoneManager.get().weather().changed();
		});
		List<String> types = new ArrayList<>();
		for (var t : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
			String id = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(t));
			if (id.matches(".*(shell|rocket|missile|grenade|bomb|projectile|c_?4|claymore|mine|bullet|rpg|agm|tnt).*") && !id.startsWith("minecraft:")) types.add(id);
		}
		run("ammunition", () -> log(types.size() + " kinds: " + types));
		int[] last = new int[1];
		for (String type : types) {
			run("fire " + type, () -> {
				last[0] = differences().size();
				for (int i = 0; i < 4; i++) command("summon " + type + " " + at(3.5 + random.nextInt(20), G + 16, 3.5 + random.nextInt(22)) + " {Motion:[0.0,-1.5,0.0]}");
			});
			pause(60);
			run("hit", () -> log(type + " destroyed " + (differences().size() - last[0])));
		}
		run("shelf", () -> command("fill " + at(-14, G, 32) + " " + at(26, G + 3, 46) + " air"));
		pause(50);
		run("count", () -> {
			log("destroyed " + differences().size() + " blocks, zone noticed " + zone.damage());
			check("the weapons did something", differences().size() > 100 + placed.size(), "" + differences().size());
			for (Entity e : level.getEntities((Entity) null, new AABB(CORE).inflate(80), x -> !Compat.isDecoration(x))) e.discard();
			mark = server.getTickCount();
			zone.delaySeconds = 10;
		});
		step("rebuild", 3000, this::whole);
		run("compare", () -> {
			log("rebuilt after " + (server.getTickCount() - mark) / 20 + " s");
			compare("after the weapon mods");
		});
	}

	/** Runs together with a real client: lines starting with [act] are carried out by play.sh with the real mouse. */
	private void player() {
		step("somebody joins", 20000, () -> !level.players().isEmpty());
		pause(200);
		run("stage", () -> {
			command("gamerule sendCommandFeedback false");
			command("time set 5000");
			command("gamemode creative @a");
			buildTown();
			command("give @a battlerestore:restore_core");
			command("give @a battlerestore:zone_marker");
			command("tp @a " + at(30.5, G, -5.5) + " 45 33");
		});
		pause(100);
		act("click 3");
		BlockPos[] core = new BlockPos[1];
		run("core placed", () -> {
			for (BlockPos p : BlockPos.betweenClosed(pos(24, G, -8), pos(32, G, 0))) if (level.getBlockState(p).getBlock() == Content.core()) core[0] = p.immutable();
			check("the player placed the core", core[0] != null, "");
		});
		act("shot 01_core");
		act("click 3");
		act("slot 12");
		act("shot 02_choose");
		act("click 1");
		step("remember", 600, () -> ZoneManager.get().zone(1) != null && (zone = ZoneManager.get().zone(1)).status == Zone.Status.READY);
		act("slot 4");
		act("shot 03_ready");
		act("slot 10");
		for (int i = 0; i < 3; i++) act("click 3");
		act("shot 04_delay");
		run("delay", () -> check("right-click shortens the delay", zone.delaySeconds == 30, "" + zone.delaySeconds));
		act("slot 13");
		act("shot 05_now");
		act("key Escape");
		run("view", () -> command("tp @a " + at(-18.5, G + 16, -16.5) + " -45 25"));
		run("platform", () -> {
			for (var p : level.players()) {
				p.getAbilities().flying = true;
				p.onUpdateAbilities();
			}
		});
		act("key 3");
		act("shot 06_before");
		run("attack", this::attack);
		pause(120);
		act("shot 07_after");
		step("rebuilding", 2400, () -> zone.isRestoring() && zone.restoreProgress() > 0.35);
		act("shot 08_rebuilding");
		step("whole", 4000, this::whole);
		act("shot 09_done");
		weatherScenes();
		guardScenes();
		act("key e");
		act("shot 10_inventory");
		act("done");
	}

	/** The weather station, for the screenshots of the real 1.20.1 client. */
	private void weatherScenes() {
		int fx = 130;
		run("go", () -> command("tp @a " + at(fx - 22.5, G + 14, -32.5) + " -40 24"));
		pause(100);
		run("wood", () -> {
			command("weather clear");
			command("time set 4000");
			String[] trees = {"oak", "fancy_oak", "birch", "dark_oak", "oak", "birch", "spruce", "fancy_oak"};
			for (int i = 0; i < 5; i++)
				for (int j = 0; j < 5; j++) command("place feature minecraft:" + trees[(i * 5 + j) % trees.length] + " " + at(fx - 12 + i * 6 + j % 2 * 2, G, -12 + j * 6));
			BlockPos station = pos(fx, G, -18);
			set(station, "battlerestore:weather_station");
			ZoneManager.get().weather().create(null, level, Bounds.chunks(station, 5, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level)), station);
			wz = ZoneManager.get().weather().byStation(level, station);
			wz.everyoneMayEdit = true;
			command("tp @a " + at(fx - 19.5, G + 4, -30.5) + " -36 4");
		});
		pause(120);
		act("shot 11_summer");
		run("autumn", () -> season(2, WeatherZone.Weather.CLEAR));
		step("autumn", 1200, () -> !wz.changing());
		pause(140);
		act("shot 12_autumn");
		run("close", () -> command("tp @a " + at(fx - 3.5, G + 2, -16.5) + " -15 -12"));
		pause(60);
		act("shot 12b_autumn_close");
		run("back", () -> command("tp @a " + at(fx - 19.5, G + 4, -30.5) + " -36 4"));
		run("menu", () -> {
			for (var p : level.players()) Compat.openMenu(p, new StationMenu(p, level, wz.station, wz));
		});
		act("slot 21");
		act("shot 13_station_menu");
		act("key Escape");
		run("winter", () -> season(3, WeatherZone.Weather.SNOW));
		step("winter", 1200, () -> !wz.changing() && count(s -> s.is(Blocks.SNOW)) > 400);
		pause(100);
		act("shot 14_winter_snow");
		run("rain", () -> {
			season(1, WeatherZone.Weather.RAIN);
			command("tp @a " + at(wz.bounds.maxX() - O + 5.5, G + 1, -6.5) + " 90 2");
		});
		pause(200);
		act("shot 15_rain_border");
		run("fog", () -> {
			wz.weather = WeatherZone.Weather.FOG;
			ZoneManager.get().weather().changed();
			command("tp @a " + at(fx - 6.5, G + 2, -20.5) + " -20 5");
		});
		pause(160);
		act("shot 16_fog");
		run("sand", () -> {
			wz.weather = WeatherZone.Weather.SANDSTORM;
			ZoneManager.get().weather().changed();
		});
		pause(160);
		act("shot 17_sandstorm");
		run("clear", () -> {
			wz.weather = WeatherZone.Weather.CLEAR;
			ZoneManager.get().weather().changed();
		});
	}

	/** A spawn guard with a real player around: natural spawning, a spawner, and the menu for the screenshots. */
	private void guardScenes() {
		BlockPos p = pos(-100, G, -60), a = pos(-60, G, -60), b = pos(-140, G, -60), device = pos(-60, G, -70);
		run("rooms", () -> {
			command("tp @a " + at(-100.5, G + 1, -59.5) + " 90 10");
			command("difficulty normal");
			darkRoom(level, a, 7);
			darkRoom(level, b, 7);
			set(device, "battlerestore:spawn_guard");
			Component error = ZoneManager.get().guards().create(null, level, Bounds.chunks(device, 3, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level)), device);
			check("a guard area next to the player is created", error == null, String.valueOf(error));
			gz = ZoneManager.get().guards().byDevice(level, device);
			gz.everyoneMayEdit = true;
			check("the player stands outside it", !gz.contains(p.getX(), p.getZ()) && gz.contains(a.getX() - 8, a.getZ() - 8) && gz.contains(a.getX() + 8, a.getZ() + 8), "");
		});
		pause(100);
		run("spawning", () -> {
			int inside = naturalSpawns(level, a, 7, 80, random), outside = naturalSpawns(level, b, 7, 80, random);
			log("natural spawning with a player 40 blocks away: " + inside + " inside the guard, " + outside + " outside");
			check("no monster spawns by itself inside the guard", inside == 0 && monsters(a, 7) == 0, inside + " " + monsters(a, 7));
			check("while next door they do", outside > 0, "" + outside);
			gz.monsters = false;
			ZoneManager.get().guards().changed();
		});
		pause(3);
		run("guard off", () -> {
			int n = naturalSpawns(level, a, 7, 80, random);
			check("with the guard switched off they spawn inside as well", n > 0, "" + n);
			gz.monsters = true;
			ZoneManager.get().guards().changed();
			ZoneManager.get().guards().clear(gz);
			command("setblock " + at(-60, G, -60) + " minecraft:spawner{SpawnData:{entity:{id:\"minecraft:zombie\"}},MaxNearbyEntities:6s,RequiredPlayerRange:64s,Delay:10s}");
		});
		pause(200);
		run("spawner", () -> {
			check("a spawner inside stands still", monsters(a, 7) == 0, "" + monsters(a, 7));
			gz.spawners = false;
			ZoneManager.get().guards().changed();
		});
		step("the spawner works again when allowed", 800, () -> monsters(a, 7) > 0);
		run("tidy", () -> {
			set(a, "air");
			gz.spawners = true;
			ZoneManager.get().guards().changed();
			ZoneManager.get().guards().clear(gz);
			command("tp @a " + at(-57.5, G + 1, -76.5) + " 21 20");
		});
		pause(60);
		act("shot 18_guard");
		run("menu", () -> {
			for (var pl : level.players()) Compat.openMenu(pl, new GuardMenu(pl, level, device, gz));
		});
		act("slot 10");
		act("shot 19_guard_menu");
		act("key Escape");
	}

	private void season(int season, WeatherZone.Weather weather) {
		wz.pickSeason(season);
		wz.changeRate *= 20;
		wz.weather = weather;
		ZoneManager.get().weather().changed();
	}

	private void act(String what) {
		run("act", () -> log("[act] " + what));
		pause(50);
	}

	// ------------------------------------------------------------------ building and wrecking

	private void set(BlockPos p, String state) {
		BlockState s = Compat.parseState(server, state.indexOf(':') < 0 ? "minecraft:" + state : state);
		if (s == null) throw new IllegalStateException("no block " + state);
		level.setBlock(p, s, 2 | 16);
	}

	private void set(int x, int y, int z, String state) {
		set(pos(x, G + y, z), state);
	}

	private void command(String c) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
	}

	private void buildTown() {
		for (int hx = 0; hx < 2; hx++) for (int hz = 0; hz < 2; hz++) house(hx * 18 - 4 * hx, hz * 16);
		// things that like to misbehave
		for (int y = 0; y < 5; y++) set(-4, y, 2, "sand");
		set(-4, 3, 6, "sand"); // floating
		set(-4, 5, 8, "red_concrete_powder");
		for (int x = -12; x <= -7; x++) for (int z = 0; z <= 5; z++) {
			boolean rim = x == -12 || x == -7 || z == 0 || z == 5;
			set(x, 0, z, "smooth_stone");
			for (int y = 1; y <= 2; y++) set(x, y, z, rim ? "glass" : "water");
		}
		set(-10, 0, 10, "grass_block");
		set(-10, 1, 10, "sunflower[half=lower]");
		set(-10, 2, 10, "sunflower[half=upper]");
		for (int y = 0; y < 5; y++) set(-9, y, 15, "oak_log");
		for (int x = -11; x <= -7; x++) for (int z = 13; z <= 17; z++) for (int y = 4; y <= 6; y++)
			if (x != -9 || z != 15 || y > 4) set(x, y, z, "oak_leaves[persistent=true,distance=" + Math.min(7, Math.max(1, Math.abs(x + 9) + Math.abs(z - 15) + Math.max(0, y - 4))) + "]");
		for (int x = 14; x < 26; x++) set(x, 0, 14, "rail[shape=east_west]");
		ArmorStand stand = new ArmorStand(level, O + 8.5, G, O + 14.5);
		level.addFreshEntity(stand);
	}

	private void house(int x0, int z0) {
		for (int x = 0; x <= 12; x++) for (int z = 0; z <= 12; z++) {
			boolean wall = x == 0 || x == 12 || z == 0 || z == 12;
			set(x0 + x, -1, z0 + z, "polished_andesite");
			if (wall) for (int y = 0; y < 6; y++) set(x0 + x, y, z0 + z, y >= 2 && y <= 3 && (x + z) % 3 == 0 && x % 12 + z % 12 > 0 ? "glass" : "bricks");
			set(x0 + x, 6, z0 + z, "oak_planks");
			if (x > 0 && x < 12 && z > 0 && z < 12 && (x + z) % 2 == 0) set(x0 + x, 0, z0 + z, "white_carpet");
		}
		for (int x = 0; x <= 12; x++) for (int k = 0; k < 6; k++) {
			set(x0 + x, 7 + k, z0 + k, "oak_stairs[facing=south,half=bottom,shape=straight]");
			set(x0 + x, 7 + k, z0 + 12 - k, "oak_stairs[facing=north,half=bottom,shape=straight]");
		}
		set(x0 + 6, 0, z0, "oak_door[half=lower,facing=south,hinge=left]");
		set(x0 + 6, 1, z0, "oak_door[half=upper,facing=south,hinge=left]");
		set(x0 + 9, 0, z0 + 4, "red_bed[part=foot,facing=south]");
		set(x0 + 9, 0, z0 + 5, "red_bed[part=head,facing=south]");
		set(x0 + 4, 0, z0 + 4, "chest[facing=north]");
		set(x0 + 2, 0, z0 + 9, "barrel[facing=up]");
		set(x0 + 5, 2, z0 + 1, "oak_wall_sign[facing=south]");
		set(x0 + 3, 3, z0 + 1, "wall_torch[facing=south]");
		set(x0 + 6, 5, z0 + 6, "lantern[hanging=true]");
		for (int y = 0; y < 6; y++) set(x0 + 11, y, z0 + 8, "ladder[facing=west]");
		set(x0 + 2, 0, z0 + 5, "redstone_wire");
		set(x0 + 2, 0, z0 + 6, "redstone_lamp");
		set(x0 + 7, 0, z0 + 9, "flower_pot");
		Container chest = (Container) level.getBlockEntity(pos(x0 + 4, G, z0 + 4));
		chest.setItem(3, new ItemStack(Compat.item("diamond"), 17));
		((Container) level.getBlockEntity(pos(x0 + 2, G, z0 + 9))).setItem(0, new ItemStack(Compat.item("arrow"), 64));
		// plain strings are valid in both versions: JSON text in 1.20.1, literal text in 26.3
		command("data merge block " + at(x0 + 5, G + 2, z0 + 1) + " {front_text:{messages:['\"\"','{\"text\":\"zone " + x0 + "\"}','\"\"','\"\"']}}");
		ItemFrame frame = new ItemFrame(level, pos(x0 + 8, G + 2, z0 + 1), Direction.SOUTH);
		frame.setItem(new ItemStack(Compat.item("clock")));
		level.addFreshEntity(frame);
	}

	private void attack() {
		for (int i = 0; i < 60; i++) {
			PrimedTnt tnt = new PrimedTnt(level, O - 10 + random.nextInt(36), G + random.nextInt(9), O + random.nextInt(28), null);
			tnt.setFuse(1 + random.nextInt(50));
			level.addFreshEntity(tnt);
		}
		// fire and lava
		for (int i = 0; i < 12; i++) set(random.nextInt(12), 7, random.nextInt(12), "fire");
		set(6, 14, 6, "lava");
		// pickaxe and shovel: with normal block updates, so doors, torches and sand react
		level.destroyBlock(pos(6, G, 0), true);
		level.destroyBlock(pos(0, G + 3, 5), true);
		for (int x = 18; x < 24; x++) level.destroyBlock(pos(x, G - 1, 20), true);
		// the enemy digs in
		for (int x = -6; x < 0; x++) for (int y = 0; y < 3; y++) level.setBlock(pos(x, G + y, 22), Blocks.COBBLESTONE.defaultBlockState(), 3);
		level.setBlock(INTRUDER_CHEST, Blocks.CHEST.defaultBlockState(), 3);
		((Container) level.getBlockEntity(INTRUDER_CHEST)).setItem(0, new ItemStack(Compat.item("gold_ingot"), 5));
		// a mod that writes into chunk sections directly, without any block event
		LevelChunk chunk = level.getChunk(O / 16 + 1, O / 16 + 1);
		for (int x = 0; x < 10; x++) for (int z = 0; z < 12; z++)
			chunk.getSection(chunk.getSectionIndexFromSectionY(G + 6 >> 4)).setBlockState(x, G + 6 & 15, z, Blocks.AIR.defaultBlockState());
		// decorations
		for (Entity e : decorations()) if (random.nextInt(3) > 0) e.discard();
	}

	// ------------------------------------------------------------------ checking

	private boolean whole() {
		return zone.damage() == 0 && !zone.isRestoring() && waited > 45;
	}

	private List<Entity> decorations() {
		Bounds b = zone.bounds;
		return level.getEntities((Entity) null, new AABB(b.minX(), b.minY(), b.minZ(), b.maxX() + 1, b.maxY(), b.maxZ() + 1), Compat::isDecoration);
	}

	private void recordTruth() {
		Bounds b = zone.bounds;
		for (int x = b.minX(); x <= b.maxX(); x++) for (int z = b.minZ(); z <= b.maxZ(); z++) for (int y = b.minY(); y < G + 30; y++) {
			BlockPos p = new BlockPos(x, y, z);
			truth.put(p, level.getBlockState(p));
			BlockEntity be = level.getBlockEntity(p);
			if (be != null) truthData.put(p, Compat.saveBlockEntity(level, be));
		}
		for (Entity e : decorations()) truthEntities.add(e.getUUID());
	}

	private List<BlockPos> differences() {
		List<BlockPos> l = new ArrayList<>();
		for (Map.Entry<BlockPos, BlockState> e : truth.entrySet())
			if (Differences.isDamage(e.getValue(), level.getBlockState(e.getKey()))) l.add(e.getKey());
		return l;
	}

	private int missingEntities() {
		int n = 0;
		for (UUID u : truthEntities) if (Compat.entity(level, u) == null) n++;
		return n;
	}

	private String sample() {
		StringBuilder sb = new StringBuilder();
		List<BlockPos> l = differences();
		for (int i = 0; i < Math.min(6, l.size()); i++) sb.append(l.get(i).toShortString()).append(": ").append(truth.get(l.get(i))).append(" -> ").append(level.getBlockState(l.get(i))).append("; ");
		return sb.toString();
	}

	private void compare(String when) {
		List<BlockPos> l = differences();
		check("every block is back " + when, l.isEmpty(), l.size() + " differ: " + sample());
		int bad = 0;
		String first = "";
		for (Map.Entry<BlockPos, CompoundTag> e : truthData.entrySet()) {
			BlockEntity be = level.getBlockEntity(e.getKey());
			CompoundTag now = be == null ? null : Compat.saveBlockEntity(level, be);
			if (now != null && withoutTimers(e.getValue()).equals(withoutTimers(now))) continue;
			bad++;
			first += e.getKey().toShortString() + " " + level.getBlockState(e.getKey()) + " " + e.getValue() + " -> " + now + "; ";
		}
		check("chests, signs and pots kept their data " + when, bad == 0, bad + " differ: " + first);
		check("frames and armour stands are back " + when, missingEntities() == 0 && decorations().size() == truthEntities.size(), missingEntities() + " missing, " + decorations().size() + " present");
		boolean clocks = true;
		for (Entity e : decorations()) if (e instanceof ItemFrame f && f.getItem().isEmpty()) clocks = false;
		check("frames still hold their item " + when, clocks, "");
	}

	/** Hoppers and the like count down all the time. */
	private static CompoundTag withoutTimers(CompoundTag tag) {
		CompoundTag t = tag.copy();
		t.remove("TransferCooldown");
		return t;
	}

	private void saveTruth() {
		try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(Path.of("selftest-truth.bin")))) {
			out.writeInt(truth.size());
			for (Map.Entry<BlockPos, BlockState> e : truth.entrySet()) {
				out.writeLong(e.getKey().asLong());
				out.writeUTF(Compat.stateToString(e.getValue()));
			}
			out.writeInt(truthData.size());
			for (Map.Entry<BlockPos, CompoundTag> e : truthData.entrySet()) {
				out.writeLong(e.getKey().asLong());
				net.minecraft.nbt.NbtIo.write(e.getValue(), out);
			}
			out.writeInt(truthEntities.size());
			for (UUID u : truthEntities) out.writeUTF(u.toString());
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	private void loadTruth() {
		Map<String, BlockState> cache = new HashMap<>();
		try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(Files.newInputStream(Path.of("selftest-truth.bin"))))) {
			for (int n = in.readInt(); n > 0; n--) {
				BlockPos p = BlockPos.of(in.readLong());
				truth.put(p, cache.computeIfAbsent(in.readUTF(), t -> Compat.parseState(server, t)));
			}
			for (int n = in.readInt(); n > 0; n--) {
				BlockPos p = BlockPos.of(in.readLong());
				truthData.put(p, net.minecraft.nbt.NbtIo.read(in));
			}
			for (int n = in.readInt(); n > 0; n--) truthEntities.add(UUID.fromString(in.readUTF()));
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	private void resetTimes() {
		slowest = totalNanos = measured = 0;
	}

	private void times(String what) {
		log(String.format("time per tick while %s: %.2f ms on average, %.2f ms at worst", what, totalNanos / 1e6 / Math.max(1, measured), slowest / 1e6));
	}

	private void check(String what, boolean ok, String detail) {
		checks++;
		if (ok) log("PASS " + what);
		else fail(what, detail);
	}

	private void fail(String what, String detail) {
		failures++;
		log("FAIL " + what + ": " + detail);
	}

	private static void log(String text) {
		ZoneManager.LOG.info("[selftest] {}", text);
	}
}
