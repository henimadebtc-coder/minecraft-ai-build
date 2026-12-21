package com.henima.battlerestore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

/** All zones of the running server: their files, their ticking, and what players have selected. */
public final class ZoneManager {
	static final Logger LOG = LogUtils.getLogger();
	/** 2048 chunks = e.g. 720×720 blocks. */
	static final int MAX_CHUNKS = 2048;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ZoneManager current;
	/** How long the last tick of this mod took. */
	static long lastTickNanos;

	final MinecraftServer server;
	private final Path dir;
	private final ExecutorService disk = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "battlerestore-disk");
		t.setDaemon(true);
		return t;
	});
	private final Map<Integer, Zone> zones = new TreeMap<>();
	private final Map<UUID, Selection> selections = new HashMap<>();
	private final Weathers weather;
	private final Guards guards;
	/** Which zone each player was in a second ago (0 = none), and when they were last told about one. */
	private final Map<UUID, Integer> inside = new HashMap<>();
	private final Map<UUID, Long> greeted = new HashMap<>();
	private int nextId = 1;
	/** Counts server ticks, also across restarts: the time base of every delay. */
	private long clock;

	private ZoneManager(MinecraftServer server) {
		this.server = server;
		this.dir = server.getWorldPath(LevelResource.ROOT).resolve("battlerestore");
		this.weather = new Weathers(this, dir);
		this.guards = new Guards(this, dir);
	}

	interface DiskWork {
		void run() throws IOException;
	}

	/** Runs file work on the disk thread, in order. */
	void writeLater(DiskWork work) {
		disk.execute(() -> {
			try {
				work.run();
			} catch (IOException | RuntimeException e) {
				LOG.error("battlerestore could not write a file", e);
			}
		});
	}

	Weathers weather() {
		return weather;
	}

	Guards guards() {
		return guards;
	}

	static ZoneManager get() {
		return current;
	}

	// ------------------------------------------------------------------ life cycle (called by the loader-specific code)

	public static void serverStarted(MinecraftServer server) {
		current = new ZoneManager(server);
		current.load();
		current.weather.load();
		current.guards.load();
	}

	public static void serverStopping() {
		ZoneManager m = current;
		if (m == null) return;
		current = null;
		for (Zone z : m.zones.values()) {
			ServerLevel level = m.level(z);
			if (level != null) z.scanLoaded(level, m.clock);
		}
		m.saveMeta();
		m.weather.stop();
		m.guards.stop();
		m.disk.shutdown();
		try {
			if (!m.disk.awaitTermination(60, TimeUnit.SECONDS)) LOG.error("battlerestore files were still being written after 60 s");
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	public static void serverTick() {
		if (current == null) return;
		long start = System.nanoTime();
		current.tick();
		lastTickNanos = System.nanoTime() - start;
	}

	public static void chunkUnloading(ServerLevel level, LevelChunk chunk) {
		ZoneManager m = current;
		if (m == null || m.zones.isEmpty()) return;
		String dimension = Compat.dimensionId(level);
		for (Zone z : m.zones.values()) if (z.dimension.equals(dimension)) z.onChunkUnload(level, chunk, m.clock);
	}

	/** Automated tests: only present in development builds, and only run with -Dbattlerestore.selftest=<phase>. */
	@SuppressWarnings("unchecked")
	public static void startSelfTestIfAsked(Consumer<Consumer<MinecraftServer>> registerTick) {
		String phase = System.getProperty("battlerestore.selftest");
		if (phase == null) return;
		try {
			registerTick.accept((Consumer<MinecraftServer>) Class.forName("com.henima.battlerestore.SelfTest").getDeclaredConstructor(String.class).newInstance(phase));
		} catch (ReflectiveOperationException e) {
			LOG.warn("no self test in this build");
		}
	}

	private void tick() {
		clock++;
		boolean save = false;
		for (Zone z : zones.values()) {
			ServerLevel level = level(z);
			if (level == null) continue;
			z.tick(this, level, clock);
			save |= z.metaDirty;
		}
		if (clock % 20 == 0) greet();
		weather.tick(clock);
		guards.tick(clock);
		if (clock % 10 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) Outline.draw(this, p, clock);
		if (clock % 200 == 0 && save || clock % 6000 == 0 && !zones.isEmpty()) saveMeta();
	}

	/** Tells players who walk into a zone that nothing they change here will last. */
	private void greet() {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Zone z = zones.isEmpty() ? null : at(Compat.levelOf(p), p.blockPosition());
			Integer before = inside.put(p.getUUID(), z == null ? 0 : z.id);
			if (z == null || before != null && before == z.id || !z.automatic || z.status != Zone.Status.READY) continue;
			if (clock - greeted.getOrDefault(p.getUUID(), -10000L) < 1200) continue;
			greeted.put(p.getUUID(), clock);
			Compat.overlay(p, Component.translatable("battlerestore.msg.enter", z.name, CoreMenu.timeText(z.delaySeconds)));
		}
	}

	// ------------------------------------------------------------------ looking up

	long clock() {
		return clock;
	}

	Collection<Zone> zones() {
		return zones.values();
	}

	Zone zone(int id) {
		return zones.get(id);
	}

	ServerLevel level(Zone z) {
		return server.getLevel(Compat.dimensionKey(z.dimension));
	}

	Zone byCore(ServerLevel level, BlockPos pos) {
		String dimension = Compat.dimensionId(level);
		for (Zone z : zones.values()) if (z.core.equals(pos) && z.dimension.equals(dimension)) return z;
		return null;
	}

	Zone at(ServerLevel level, BlockPos pos) {
		String dimension = Compat.dimensionId(level);
		for (Zone z : zones.values()) if (z.dimension.equals(dimension) && z.bounds.contains(pos.getX(), pos.getY(), pos.getZ())) return z;
		return null;
	}

	Zone overlapping(String dimension, Bounds bounds) {
		for (Zone z : zones.values()) if (z.dimension.equals(dimension) && z.bounds.intersects(bounds)) return z;
		return null;
	}

	Selection selection(ServerPlayer p) {
		return selections.computeIfAbsent(p.getUUID(), u -> new Selection());
	}

	void clearSelection(ServerPlayer p) {
		selections.remove(p.getUUID());
	}

	boolean mayEdit(Zone z, ServerPlayer p) {
		return z.everyoneMayEdit || p.getUUID().equals(z.owner) || Compat.isOperator(p);
	}

	// ------------------------------------------------------------------ changing things

	/** Returns the reason it cannot be created, or null on success. */
	Component create(ServerPlayer p, ServerLevel level, Bounds bounds, BlockPos core) {
		String dimension = Compat.dimensionId(level);
		if (bounds.chunkCount() > MAX_CHUNKS) return Component.translatable("battlerestore.error.too_big", bounds.sizeX(), bounds.sizeZ());
		Zone other = overlapping(dimension, bounds);
		if (other != null) return Component.translatable("battlerestore.error.overlap", other.name);
		Zone z = new Zone(nextId, "#" + nextId, dimension, bounds, core.immutable());
		nextId++;
		if (p != null) {
			z.owner = p.getUUID();
			z.ownerName = p.getName().getString();
		}
		zones.put(z.id, z);
		refreshCore(z);
		z.startCapture();
		saveMeta();
		return null;
	}

	void delete(Zone z) {
		zones.remove(z.id);
		ServerLevel level = level(z);
		if (level != null) setCoreMode(level, z.core, 0);
		Path snap = snapshotFile(z), prev = previousFile(z);
		disk.execute(() -> {
			try {
				Files.deleteIfExists(snap);
				Files.deleteIfExists(prev);
			} catch (IOException e) {
				LOG.error("could not delete files of zone {}", z.id, e);
			}
		});
		saveMeta();
	}

	boolean hasPrevious(Zone z) {
		return Files.exists(previousFile(z));
	}

	/** Goes back to the memory from before the last "remember again". */
	boolean undoRemember(Zone z) {
		Path snap = snapshotFile(z), prev = previousFile(z);
		if (z.status != Zone.Status.READY || !Files.exists(prev)) return false;
		try {
			ZoneSnapshot old = ZoneSnapshot.read(prev, s -> Compat.parseState(server, s));
			Path swap = snap.resolveSibling(snap.getFileName() + ".swap");
			Files.move(snap, swap, StandardCopyOption.REPLACE_EXISTING);
			Files.move(prev, snap, StandardCopyOption.REPLACE_EXISTING);
			Files.move(swap, prev, StandardCopyOption.REPLACE_EXISTING);
			z.install(old);
			return true;
		} catch (IOException | RuntimeException e) {
			LOG.error("could not read the previous memory of zone {}", z.id, e);
			return false;
		}
	}

	void storeSnapshot(Zone z, boolean keepPrevious) {
		Path snap = snapshotFile(z), prev = previousFile(z);
		ZoneSnapshot data = z.snapshot;
		disk.execute(() -> {
			try {
				Files.createDirectories(dir);
				if (keepPrevious && Files.exists(snap)) Files.move(snap, prev, StandardCopyOption.REPLACE_EXISTING);
				data.write(snap);
			} catch (IOException | RuntimeException e) {
				LOG.error("could not save the memory of zone {}", z.id, e);
			}
		});
		saveMeta();
	}

	void refreshCore(Zone z) {
		ServerLevel level = level(z);
		if (level != null) setCoreMode(level, z.core, z.coreMode());
	}

	private static void setCoreMode(ServerLevel level, BlockPos pos, int mode) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		if (chunk == null) return;
		BlockState s = chunk.getBlockState(pos);
		if (s.getBlock() == Content.core() && s.getValue(RestoreCoreBlock.MODE) != mode) level.setBlock(pos, s.setValue(RestoreCoreBlock.MODE, mode), 3);
	}

	void tellOwner(Zone z, Component text) {
		ServerPlayer p = z.owner == null ? null : server.getPlayerList().getPlayer(z.owner);
		if (p != null) p.sendSystemMessage(Component.translatable("battlerestore.prefix").withStyle(ChatFormatting.AQUA).append(text.copy().withStyle(ChatFormatting.WHITE)));
	}

	// ------------------------------------------------------------------ files

	private Path snapshotFile(Zone z) {
		return dir.resolve("zone-" + z.id + ".snapshot");
	}

	private Path previousFile(Zone z) {
		return dir.resolve("zone-" + z.id + ".previous");
	}

	void saveMeta() {
		JsonObject root = new JsonObject();
		root.addProperty("nextId", nextId);
		root.addProperty("clock", clock);
		JsonArray list = new JsonArray();
		for (Zone z : zones.values()) {
			list.add(z.toJson());
			z.metaDirty = false;
		}
		root.add("zones", list);
		String text = GSON.toJson(root);
		disk.execute(() -> {
			try {
				Files.createDirectories(dir);
				Path file = dir.resolve("zones.json"), tmp = dir.resolve("zones.json.tmp");
				Files.writeString(tmp, text);
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException e) {
				LOG.error("could not save zones.json", e);
			}
		});
	}

	private void load() {
		Path file = dir.resolve("zones.json");
		if (!Files.exists(file)) return;
		JsonObject root;
		try {
			root = GSON.fromJson(Files.readString(file), JsonObject.class);
		} catch (IOException | RuntimeException e) {
			// Never continue with an empty list: the next save would overwrite the file.
			Path aside = dir.resolve("zones.broken-" + System.currentTimeMillis() + ".json");
			LOG.error("could not read {}; it is kept as {}", file, aside, e);
			try {
				Files.move(file, aside);
			} catch (IOException e2) {
				LOG.error("could not move it aside", e2);
			}
			return;
		}
		nextId = root.get("nextId").getAsInt();
		clock = root.get("clock").getAsLong();
		List<Zone> unfinished = new ArrayList<>();
		for (JsonElement e : root.getAsJsonArray("zones")) {
			Zone z = Zone.fromJson(e.getAsJsonObject());
			zones.put(z.id, z);
			Path snap = snapshotFile(z);
			try {
				if (Files.exists(snap)) z.install(ZoneSnapshot.read(snap, s -> Compat.parseState(server, s)));
				else unfinished.add(z); // the server stopped while it was still being remembered
			} catch (IOException | RuntimeException ex) {
				z.status = Zone.Status.BROKEN;
				LOG.error("could not read the memory of zone {} from {}", z.id, snap, ex);
			}
		}
		for (Zone z : unfinished) z.startCapture();
		LOG.info("battlerestore: {} zone(s) loaded", zones.size());
	}
}
