package com.henima.battlerestore;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One protected area: remembers its blocks, keeps comparing the world with that memory, and rebuilds
 * what differs once the fighting around it has died down.
 *
 * <p>Damage is found by comparison rather than by listening for block events, so it does not matter
 * what did it: TNT, fire, pickaxes, or another mod's rockets and tanks.
 */
public final class Zone {
	static final int[] DELAYS = {30, 60, 180, 300, 600, 1200, 1800};
	static final int[] SPEEDS = {20, 60, 200, 600};
	/** Blocks per second while "restore now" is running. */
	private static final int FORCED_SPEED = 2000;
	/** Chunks further than this from every player are repaired quickly: nobody is there to watch. */
	private static final int WATCH_DISTANCE = 112;
	private static final int RESCAN_INTERVAL = 40;
	/** This many blocks within one scan interval are an attack; fewer may just be a roof that is still smouldering. */
	private static final int BURST = 4;

	enum Status {
		CAPTURING, READY, BROKEN
	}

	// ---- identity and settings (saved in zones.json) ----
	final int id;
	String name;
	final String dimension;
	final Bounds bounds;
	BlockPos core;
	UUID owner;
	String ownerName = "";
	int delaySeconds = 300;
	int speed = 60;
	/** Give rebuilt containers the items they held when the zone was remembered. */
	boolean restoreContents = true;
	/** Rebuild by itself after the delay; off = only on request. */
	boolean automatic = true;
	boolean everyoneMayEdit;
	long blockCount;

	// ---- runtime ----
	Status status = Status.CAPTURING;
	ZoneSnapshot snapshot;
	private Capture capture;
	private final Map<Long, ChunkState> chunks = new HashMap<>();
	private final List<ChunkState> order = new ArrayList<>();
	private int scanCursor;
	private final List<ChunkState> jobs = new ArrayList<>();
	private double credit;
	private ArrayDeque<ChunkState> audit;
	private boolean announced;
	private int waveTotal;
	boolean metaDirty;
	long showUntil;
	final RandomSource random = RandomSource.create();

	private static final class ChunkState {
		final int cx, cz;
		/** Positions that differed at the last scan: one 4096-bit set per section, null = none. */
		long[][] known;
		int diffs;
		/** When blocks were last destroyed here, and when that last happened to several at once. */
		long lastActivity, lastBurst;
		long lastScan = Long.MIN_VALUE / 2;
		long retryAt;
		int retries;
		/** Was damaged when the server last stopped, and has not been looked at since. */
		boolean carried;
		/** Part of a requested rebuild that something was in the way of: finish it even if rebuilding is not automatic. */
		boolean owed;
		int[] job;
		int jobNext;
		boolean watched = true;

		ChunkState(int cx, int cz) {
			this.cx = cx;
			this.cz = cz;
		}

		int remaining() {
			return job.length - jobNext;
		}
	}

	Zone(int id, String name, String dimension, Bounds bounds, BlockPos core) {
		this.id = id;
		this.name = name;
		this.dimension = dimension;
		this.bounds = bounds;
		this.core = core;
		for (int cx = bounds.minX() >> 4; cx <= bounds.maxX() >> 4; cx++)
			for (int cz = bounds.minZ() >> 4; cz <= bounds.maxZ() >> 4; cz++) {
				ChunkState c = new ChunkState(cx, cz);
				chunks.put(key(cx, cz), c);
				order.add(c);
			}
	}

	static long key(int cx, int cz) {
		return (long) cx << 32 | cz & 0xffffffffL;
	}

	/** Position inside a chunk column, relative to the bottom of the zone. Fits 12 bits of height. */
	private int packLocal(int x, int y, int z) {
		return y - bounds.minY() << 8 | (z & 15) << 4 | x & 15;
	}

	int damage() {
		int n = 0;
		for (ChunkState c : order) n += c.diffs;
		return n;
	}

	boolean isRestoring() {
		return !jobs.isEmpty() || audit != null;
	}

	float captureProgress() {
		return capture == null ? 1 : (float) capture.next / order.size();
	}

	/** Progress of the rebuild that is under way, 0…1. */
	float restoreProgress() {
		return waveTotal <= 0 ? 0 : Math.max(0, Math.min(1, 1 - (float) damage() / waveTotal));
	}

	/** Seconds until the first damaged chunk starts rebuilding, or -1 when nothing is waiting. */
	int secondsToRestore(long now) {
		long best = Long.MAX_VALUE;
		for (ChunkState c : order) if (c.diffs > 0 && c.job == null) best = Math.min(best, readyAt(c) - now);
		return best == Long.MAX_VALUE ? -1 : (int) Math.max(0, best / 20);
	}

	// ------------------------------------------------------------------ remembering

	private static final class Capture {
		final ZoneSnapshot result;
		final boolean replacing;
		int next, requested, waited;

		Capture(ZoneSnapshot result, boolean replacing) {
			this.result = result;
			this.replacing = replacing;
		}
	}

	void startCapture() {
		int minSection = bounds.minY() >> 4;
		capture = new Capture(new ZoneSnapshot(minSection, (bounds.maxY() >> 4) - minSection + 1), snapshot != null);
		status = Status.CAPTURING;
		stopJobs();
		audit = null;
	}

	private void tickCapture(ZoneManager manager, ServerLevel level) {
		Capture c = capture;
		long end = System.nanoTime() + 10_000_000L;
		while (c.next < order.size() && System.nanoTime() < end) {
			if (c.waited > 0 && c.waited % 100 == 0) c.requested = c.next; // ask again if loading is slow
			for (; c.requested < Math.min(order.size(), c.next + 12); c.requested++) {
				ChunkState s = order.get(c.requested);
				Compat.keepLoaded(level, s.cx, s.cz);
			}
			ChunkState s = order.get(c.next);
			LevelChunk chunk = level.getChunkSource().getChunkNow(s.cx, s.cz);
			if (chunk == null || !Compat.entitiesLoaded(level, s.cx, s.cz) && c.waited < 100) {
				c.waited++;
				return;
			}
			c.result.chunks.put(key(s.cx, s.cz), captureChunk(level, chunk, c.result));
			c.next++;
			c.waited = 0;
		}
		if (c.next < order.size()) return;

		snapshot = c.result;
		capture = null;
		status = Status.READY;
		blockCount = snapshot.countBlocks();
		for (ChunkState s : order) resetDamage(s);
		manager.storeSnapshot(this, c.replacing);
		manager.refreshCore(this);
		ZoneManager.LOG.info("zone {} '{}' remembered: {} blocks in {} chunks, {} KB in memory", id, name, blockCount, order.size(), snapshot.bytes() / 1024);
		manager.tellOwner(this, Component.translatable("battlerestore.msg.remembered", name, blockCount));
	}

	private ChunkSnapshot captureChunk(ServerLevel level, LevelChunk chunk, ZoneSnapshot into) {
		int cx = chunk.getPos().getMinBlockX() >> 4, cz = chunk.getPos().getMinBlockZ() >> 4;
		SectionSnapshot[] sections = new SectionSnapshot[into.sectionCount];
		for (int s = 0; s < sections.length; s++) sections[s] = SectionSnapshot.capture(chunk.getSection(chunk.getSectionIndexFromSectionY(into.minSection + s)));
		ChunkSnapshot out = new ChunkSnapshot(cx, cz, sections);
		for (Map.Entry<BlockPos, BlockEntity> e : chunk.getBlockEntities().entrySet()) {
			BlockPos p = e.getKey();
			if (!bounds.contains(p.getX(), p.getY(), p.getZ()) || e.getValue().isRemoved()) continue;
			CompoundTag tag = Compat.saveBlockEntity(level, e.getValue());
			if (tag != null) out.blockEntities.put(packLocal(p.getX(), p.getY(), p.getZ()), tag);
		}
		for (var entity : level.getEntities((net.minecraft.world.entity.Entity) null, columnBox(cx, cz), Compat::isDecoration)) {
			BlockPos p = entity.blockPosition();
			if (p.getX() >> 4 != cx || p.getZ() >> 4 != cz || !bounds.contains(p.getX(), p.getY(), p.getZ())) continue;
			CompoundTag tag = Compat.saveEntity(entity);
			if (tag != null) out.decorations.add(new ChunkSnapshot.Decoration(entity.getUUID(), tag));
		}
		return out;
	}

	private AABB columnBox(int cx, int cz) {
		return new AABB(cx << 4, bounds.minY(), cz << 4, (cx << 4) + 16, bounds.maxY() + 1, (cz << 4) + 16);
	}

	private static void resetDamage(ChunkState s) {
		s.known = null;
		s.diffs = 0;
		s.carried = false;
		s.owed = false;
		s.retries = 0;
		s.retryAt = 0;
		s.job = null;
	}

	// ------------------------------------------------------------------ every tick

	void tick(ZoneManager manager, ServerLevel level, long now) {
		if (status == Status.CAPTURING) {
			tickCapture(manager, level);
			return;
		}
		if (status != Status.READY) return;
		tickScan(level, now);
		if (audit != null) tickAudit(level, now);
		if (!automatic && audit == null) jobs.removeIf(s -> {
			if (!s.owed) s.job = null;
			return !s.owed;
		});
		if (now % 10 == 0) startJobs(level, now);
		if (!jobs.isEmpty()) tickJobs(level, now);
		if (now % 20 == 0) announce(manager, level);
	}

	/** Looks over loaded chunks in turn, at most about 1 ms per tick. */
	private void tickScan(ServerLevel level, long now) {
		long end = System.nanoTime() + 1_000_000L;
		for (int i = order.size() / 20 + 4; i > 0 && System.nanoTime() < end; i--) {
			if (scanCursor >= order.size()) scanCursor = 0;
			ChunkState s = order.get(scanCursor);
			if (now - s.lastScan < RESCAN_INTERVAL) {
				scanCursor++;
				continue;
			}
			LevelChunk chunk = level.getChunkSource().getChunkNow(s.cx, s.cz);
			if (chunk != null) scan(level, chunk, s, now);
			scanCursor++;
		}
	}

	/** Last look at a chunk that is about to be unloaded, so damage done just before is not forgotten. */
	void onChunkUnload(ServerLevel level, LevelChunk chunk, long now) {
		if (status != Status.READY) return;
		ChunkState s = chunks.get(key(chunk.getPos().getMinBlockX() >> 4, chunk.getPos().getMinBlockZ() >> 4));
		if (s == null) return;
		scan(level, chunk, s, now);
		if (s.job != null) {
			s.job = null;
			jobs.remove(s);
		}
	}

	void scanLoaded(ServerLevel level, long now) {
		if (status != Status.READY) return;
		for (ChunkState s : order) {
			LevelChunk chunk = level.getChunkSource().getChunkNow(s.cx, s.cz);
			if (chunk != null) scan(level, chunk, s, now);
		}
	}

	private void scan(ServerLevel level, LevelChunk chunk, ChunkState s, long now) {
		s.lastScan = now;
		ChunkSnapshot snap = snapshot.chunks.get(key(s.cx, s.cz));
		if (snap == null) return;
		int baseX = s.cx << 4, baseZ = s.cz << 4;
		int x0 = Math.max(bounds.minX() - baseX, 0), x1 = Math.min(bounds.maxX() - baseX, 15);
		int z0 = Math.max(bounds.minZ() - baseZ, 0), z1 = Math.min(bounds.maxZ() - baseZ, 15);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int total = 0, fresh = 0;
		for (int i = 0; i < snap.sections.length; i++) {
			SectionSnapshot was = snap.sections[i];
			LevelChunkSection is = chunk.getSection(chunk.getSectionIndexFromSectionY(snapshot.minSection + i));
			long[] before = s.known == null ? null : s.known[i];
			long[] found = null;
			if (!(is.hasOnlyAir() && was.isAllAir())) {
				int baseY = snapshot.minSection + i << 4;
				int y0 = Math.max(bounds.minY() - baseY, 0), y1 = Math.min(bounds.maxY() - baseY, 15);
				for (int y = y0; y <= y1; y++)
					for (int z = z0; z <= z1; z++)
						for (int x = x0; x <= x1; x++) {
							int index = SectionSnapshot.index(x, y, z);
							BlockState a = was.get(index), b = is.getBlockState(x, y, z);
							if (a == b || !Differences.isDamage(a, b)) continue;
							if (found == null) found = new long[64];
							found[index >> 6] |= 1L << index;
							total++;
							if (fresh < BURST && (before == null || (before[index >> 6] & 1L << index) == 0)
									&& Differences.isCombat(a, b, chunk, pos.set(baseX + x, baseY + y, baseZ + z))) {
								fresh++;
								if (alwaysTrace) lastCombat = pos.toShortString() + " " + a + " -> " + b;
							}
						}
			}
			if (found != null && s.known == null) s.known = new long[snap.sections.length][];
			if (s.known != null) s.known[i] = found;
		}
		for (ChunkSnapshot.Decoration d : missingDecorations(level, snap)) if (d != null) total++;

		if (total == 0) {
			s.known = null;
			s.retries = 0;
			s.retryAt = 0;
			if (s.diffs > 0 || s.carried) metaDirty = true;
			s.diffs = 0;
			s.carried = false;
			s.owed = false;
			return;
		}
		boolean firstSign = s.diffs == 0;
		if (s.carried) {
			// Known from before the restart: keep the old timer.
			s.carried = false;
			firstSign = false;
			fresh = 0;
		}
		if (fresh > 0 || firstSign) {
			s.lastActivity = now;
			if (fresh >= BURST || firstSign) s.lastBurst = now;
			if (audit == null) s.owed = false;
			s.retries = 0;
			s.retryAt = 0;
			if (s.job != null && audit == null && now < readyAt(s)) {
				s.job = null;
				jobs.remove(s);
			}
		}
		if (s.diffs != total) metaDirty = true;
		s.diffs = total;
	}

	private List<ChunkSnapshot.Decoration> missingDecorations(ServerLevel level, ChunkSnapshot snap) {
		if (snap.decorations.isEmpty() || !Compat.entitiesLoaded(level, snap.cx, snap.cz)) return List.of();
		List<ChunkSnapshot.Decoration> missing = new ArrayList<>();
		for (ChunkSnapshot.Decoration d : snap.decorations) if (Compat.entity(level, d.uuid()) == null) missing.add(d);
		return missing;
	}

	// ------------------------------------------------------------------ rebuilding

	/**
	 * When rebuilding may start: after the delay has passed without any new damage in this chunk and those next
	 * to it. A trickle of single blocks (smouldering roofs, somebody digging) can at most double the wait.
	 */
	private long readyAt(ChunkState s) {
		long activity = s.lastActivity, burst = s.lastBurst;
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++) {
				ChunkState n = chunks.get(key(s.cx + dx, s.cz + dz));
				if (n == null || n.diffs == 0) continue;
				activity = Math.max(activity, n.lastActivity);
				burst = Math.max(burst, n.lastBurst);
			}
		long delay = delaySeconds * 20L;
		return Math.min(activity + delay, burst + 2 * delay);
	}

	private void startJobs(ServerLevel level, long now) {
		int loading = 0;
		for (ChunkState s : order) {
			if (s.job != null && now % 100 == 0 && !s.watched) Compat.keepLoaded(level, s.cx, s.cz);
			if (s.diffs == 0 || s.job != null || s.retryAt > now) continue;
			if (audit == null && !s.owed && (!automatic || now < readyAt(s))) continue;
			if (level.getChunkSource().getChunkNow(s.cx, s.cz) == null) {
				// Damaged, but everybody has left: fetch it and finish the repair anyway, a few chunks at a time.
				if (now % 100 == 0 && loading++ < 6) Compat.keepLoaded(level, s.cx, s.cz);
				continue;
			}
			startJob(level, s, now);
		}
	}

	private void startJob(ServerLevel level, ChunkState s, long now) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(s.cx, s.cz);
		if (chunk == null) return;
		scan(level, chunk, s, now);
		if (s.diffs == 0 || audit == null && !s.owed && now < readyAt(s)) return;
		ChunkSnapshot snap = snapshot.chunks.get(key(s.cx, s.cz));
		int[] list = new int[s.diffs];
		int n = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		if (s.known != null) for (int i = 0; i < s.known.length; i++) {
			long[] bits = s.known[i];
			if (bits == null) continue;
			for (int w = 0; w < 64; w++)
				for (long l = bits[w]; l != 0; l &= l - 1) {
					int index = w << 6 | Long.numberOfTrailingZeros(l);
					int x = (s.cx << 4) + (index & 15), z = (s.cz << 4) + (index >> 4 & 15);
					int y = (snapshot.minSection + i << 4) + (index >> 8);
					pos.set(x, y, z);
					int phase = Differences.phase(snap.sections[i].get(index), chunk.getBlockState(pos), level, pos);
					int height = y - bounds.minY();
					// Rubble goes from the top down, everything else from the bottom up, in random order within a layer.
					list[n++] = phase << 28 | (phase == Differences.CLEAR ? 4095 - height : height) << 16 | random.nextInt(256) << 8 | index & 255;
				}
		}
		list = Arrays.copyOf(list, n);
		Arrays.sort(list);
		s.job = list;
		s.jobNext = 0;
		s.watched = isWatched(level, s);
		jobs.add(s);
		if (waveTotal == 0) waveTotal = damage();
	}

	/** For the automated test: the slow, player-facing pace without a player; and what last restarted a timer. */
	static boolean alwaysWatched, alwaysTrace;
	String lastCombat = "";

	private boolean isWatched(ServerLevel level, ChunkState s) {
		if (alwaysWatched) return true;
		double x = (s.cx << 4) + 8, z = (s.cz << 4) + 8;
		for (ServerPlayer p : level.players()) {
			double dx = p.getX() - x, dz = p.getZ() - z;
			if (dx * dx + dz * dz < WATCH_DISTANCE * WATCH_DISTANCE) return true;
		}
		return false;
	}

	private void tickJobs(ServerLevel level, long now) {
		if (now % 20 == 0) for (ChunkState s : jobs) s.watched = isWatched(level, s);
		long end = System.nanoTime() + 8_000_000L;
		double perTick = (audit != null ? Math.max(speed, FORCED_SPEED) : speed) / 20.0;
		credit = Math.min(credit + perTick, Math.max(2, perTick * 2));
		int weight = 0;
		for (ChunkState s : jobs) if (s.watched) weight += s.remaining();
		int effects = 3;
		while (credit >= 1 && weight > 0 && System.nanoTime() < end) {
			int pick = random.nextInt(weight);
			ChunkState s = null;
			for (ChunkState j : jobs) {
				if (!j.watched) continue;
				pick -= j.remaining();
				if (pick < 0) {
					s = j;
					break;
				}
			}
			if (s == null) break;
			weight--;
			if (step(level, s, effects > 0)) {
				credit--;
				effects--;
			}
		}
		int quick = 600;
		for (ChunkState s : jobs) while (!s.watched && s.remaining() > 0 && quick > 0 && System.nanoTime() < end) if (step(level, s, false)) quick--;

		for (Iterator<ChunkState> it = jobs.iterator(); it.hasNext(); ) {
			ChunkState s = it.next();
			if (s.remaining() > 0 && level.getChunkSource().getChunkNow(s.cx, s.cz) != null) continue;
			it.remove();
			s.job = null;
			finishJob(level, s, now);
		}
	}

	private void finishJob(ServerLevel level, ChunkState s, long now) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(s.cx, s.cz);
		if (chunk == null) return;
		ChunkSnapshot snap = snapshot.chunks.get(key(s.cx, s.cz));
		List<ChunkSnapshot.Decoration> missing = missingDecorations(level, snap);
		if (s.diffs > 0) scan(level, chunk, s, now);
		// Paintings and frames go up last, when the wall behind them is complete.
		if (!missing.isEmpty() && (s.diffs <= missing.size() || s.retries >= 3)) {
			for (ChunkSnapshot.Decoration d : missing) Compat.spawnEntity(level, d.data(), d.uuid(), restoreContents);
			scan(level, chunk, s, now);
		}
		if (s.diffs > 0) {
			// Something is in the way (a player standing there, water still flowing): try again, less and less often.
			if (audit != null) s.owed = true;
			s.retryAt = now + Math.min(1200, 60L << s.retries);
			s.retries = Math.min(s.retries + 1, 7);
		}
	}

	/** Rebuilds the next block of a job. Returns false when there was nothing to do or something is in the way. */
	private boolean step(ServerLevel level, ChunkState s, boolean effects) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(s.cx, s.cz);
		if (chunk == null) {
			s.jobNext = s.job.length;
			return false;
		}
		int e = s.job[s.jobNext++];
		int height = e >> 16 & 4095;
		if (e >>> 28 == Differences.CLEAR) height = 4095 - height;
		BlockPos pos = new BlockPos((s.cx << 4) + (e & 15), bounds.minY() + height, (s.cz << 4) + (e >> 4 & 15));
		if (!restore(level, chunk, s, pos, effects)) return false;
		// The other half of doors, beds and tall plants comes along in the same tick.
		BlockState state = chunk.getBlockState(pos);
		BlockPos partner = null;
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF))
			partner = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
		else if (state.getBlock() instanceof BedBlock) {
			Direction d = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
			partner = pos.relative(state.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT ? d : d.getOpposite());
		}
		if (partner != null && bounds.contains(partner.getX(), partner.getY(), partner.getZ())) {
			ChunkState ps = chunks.get(key(partner.getX() >> 4, partner.getZ() >> 4));
			LevelChunk pc = level.getChunkSource().getChunkNow(partner.getX() >> 4, partner.getZ() >> 4);
			if (ps != null && pc != null && remembered(partner) != null && remembered(partner).getBlock() == state.getBlock()) restore(level, pc, ps, partner, false);
		}
		return true;
	}

	BlockState remembered(BlockPos pos) {
		ChunkSnapshot snap = snapshot.chunks.get(key(pos.getX() >> 4, pos.getZ() >> 4));
		if (snap == null) return null;
		return snap.sections[(pos.getY() >> 4) - snapshot.minSection].get(SectionSnapshot.index(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15));
	}

	private boolean restore(ServerLevel level, LevelChunk chunk, ChunkState s, BlockPos pos, boolean effects) {
		BlockState was = remembered(pos), is = chunk.getBlockState(pos);
		if (!Differences.isDamage(was, is)) return false;
		VoxelShape shape = was.getCollisionShape(level, pos);
		if (!shape.isEmpty() && !level.getEntities((net.minecraft.world.entity.Entity) null, shape.bounds().move(pos).deflate(1e-3), Compat::isInTheWay).isEmpty()) return false;

		// Nobody loses the ground under their feet: what they stand on is cleared once they have left.
		if (shape.isEmpty() && !is.getCollisionShape(level, pos).isEmpty()
				&& !level.getEntities((net.minecraft.world.entity.Entity) null, new AABB(pos.getX(), pos.getY() + 1, pos.getZ(), pos.getX() + 1, pos.getY() + 1.6, pos.getZ() + 1), Compat::isInTheWay).isEmpty()) return false;

		Compat.place(level, chunk, pos, was);
		if (chunk.getBlockState(pos).getBlock() != was.getBlock()) return false;
		if (was.getBlock() != is.getBlock() && was.hasBlockEntity()) {
			CompoundTag tag = snapshot.chunks.get(key(s.cx, s.cz)).blockEntities.get(packLocal(pos.getX(), pos.getY(), pos.getZ()));
			BlockEntity be = chunk.getBlockEntity(pos);
			if (tag != null && be != null) {
				Compat.loadBlockEntity(level, be, tag, restoreContents);
				be.setChanged();
				level.sendBlockUpdated(pos, was, was, 2);
			}
		}
		// Forget that this position was damaged, so hitting it again counts as new damage.
		int section = (pos.getY() >> 4) - snapshot.minSection, index = SectionSnapshot.index(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
		if (s.known != null && s.known[section] != null && (s.known[section][index >> 6] & 1L << index) != 0) {
			s.known[section][index >> 6] &= ~(1L << index);
			if (s.diffs > 0) s.diffs--;
		}
		if (effects) {
			BlockState shown = was.isAir() ? is : was;
			if (!was.isAir()) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.4, 0.4, 0.4, 0);
			if (random.nextInt(3) == 0) level.playSound(null, pos, shown.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.4f, 0.8f + random.nextFloat() * 0.4f);
		}
		return true;
	}

	private void stopJobs() {
		for (ChunkState s : jobs) s.job = null;
		jobs.clear();
		waveTotal = 0;
		announced = false;
	}

	// ------------------------------------------------------------------ restore now

	/** Checks every chunk of the zone, also far-away ones, and rebuilds at full speed without waiting. */
	void restoreNow() {
		if (status != Status.READY || audit != null) return;
		audit = new ArrayDeque<>(order);
		for (ChunkState s : order) {
			s.retryAt = 0;
			s.retries = 0;
		}
		waveTotal = 0;
	}

	private void tickAudit(ServerLevel level, long now) {
		long end = System.nanoTime() + 4_000_000L;
		if (now % 100 == 0 || audit.size() == order.size()) requestAudit(level);
		for (int tries = Math.min(audit.size(), 16); tries > 0 && System.nanoTime() < end; tries--) {
			ChunkState s = audit.poll();
			LevelChunk chunk = level.getChunkSource().getChunkNow(s.cx, s.cz);
			if (chunk == null) {
				audit.add(s);
				continue;
			}
			if (s.job == null) {
				scan(level, chunk, s, now);
				if (s.diffs > 0) startJob(level, s, now);
			}
			if (audit.size() % 8 == 0) requestAudit(level);
		}
		if (audit.isEmpty() && jobs.isEmpty()) audit = null;
	}

	private void requestAudit(ServerLevel level) {
		int n = 0;
		for (ChunkState s : audit) {
			if (level.getChunkSource().getChunkNow(s.cx, s.cz) == null) Compat.keepLoaded(level, s.cx, s.cz);
			if (++n >= 16) break;
		}
	}

	// ------------------------------------------------------------------ telling people

	private void announce(ZoneManager manager, ServerLevel level) {
		int damage = damage();
		if (!announced && isRestoring() && damage >= 20) {
			announced = true;
			waveTotal = damage;
			overlay(level, Component.translatable("battlerestore.msg.start", name, damage));
			manager.refreshCore(this);
		} else if (announced && jobs.isEmpty() && audit == null) {
			announced = false;
			waveTotal = 0;
			if (damage == 0) overlay(level, Component.translatable("battlerestore.msg.done", name));
			manager.refreshCore(this);
		} else if (!announced && jobs.isEmpty()) waveTotal = 0;
		else waveTotal = Math.max(waveTotal, damage);
	}

	private void overlay(ServerLevel level, Component text) {
		for (ServerPlayer p : level.players())
			if (bounds.contains(p.getBlockX(), Math.max(bounds.minY(), Math.min(bounds.maxY(), p.getBlockY())), p.getBlockZ())) Compat.overlay(p, text);
	}

	/** 1 = watching, 2 = rebuilding (what the core block shows). */
	int coreMode() {
		return announced ? 2 : 1;
	}

	// ------------------------------------------------------------------ saving

	JsonObject toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("id", id);
		o.addProperty("name", name);
		o.addProperty("dimension", dimension);
		o.add("bounds", array(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ()));
		o.add("core", array(core.getX(), core.getY(), core.getZ()));
		if (owner != null) o.addProperty("owner", owner.toString());
		o.addProperty("ownerName", ownerName);
		o.addProperty("delaySeconds", delaySeconds);
		o.addProperty("blocksPerSecond", speed);
		o.addProperty("restoreContents", restoreContents);
		o.addProperty("automatic", automatic);
		o.addProperty("everyoneMayEdit", everyoneMayEdit);
		o.addProperty("blockCount", blockCount);
		JsonArray damaged = new JsonArray();
		for (ChunkState s : order) if (s.diffs > 0) damaged.add(array(s.cx, s.cz, s.diffs, s.lastActivity, s.lastBurst));
		o.add("damagedChunks", damaged);
		return o;
	}

	static Zone fromJson(JsonObject o) {
		JsonArray b = o.getAsJsonArray("bounds"), c = o.getAsJsonArray("core");
		Zone z = new Zone(o.get("id").getAsInt(), o.get("name").getAsString(), o.get("dimension").getAsString(),
				new Bounds(b.get(0).getAsInt(), b.get(1).getAsInt(), b.get(2).getAsInt(), b.get(3).getAsInt(), b.get(4).getAsInt(), b.get(5).getAsInt()),
				new BlockPos(c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt()));
		if (o.has("owner")) z.owner = UUID.fromString(o.get("owner").getAsString());
		z.ownerName = o.get("ownerName").getAsString();
		z.delaySeconds = o.get("delaySeconds").getAsInt();
		z.speed = o.get("blocksPerSecond").getAsInt();
		z.restoreContents = o.get("restoreContents").getAsBoolean();
		z.automatic = o.get("automatic").getAsBoolean();
		z.everyoneMayEdit = o.get("everyoneMayEdit").getAsBoolean();
		z.blockCount = o.get("blockCount").getAsLong();
		for (JsonElement e : o.getAsJsonArray("damagedChunks")) {
			JsonArray a = e.getAsJsonArray();
			ChunkState s = z.chunks.get(key(a.get(0).getAsInt(), a.get(1).getAsInt()));
			if (s == null) continue;
			s.diffs = a.get(2).getAsInt();
			s.lastActivity = a.get(3).getAsLong();
			s.lastBurst = a.get(4).getAsLong();
			s.carried = true;
		}
		return z;
	}

	private static JsonArray array(long... values) {
		JsonArray a = new JsonArray();
		for (long v : values) a.add(v);
		return a;
	}

	/** Puts a snapshot loaded from disk into place. */
	void install(ZoneSnapshot loaded) {
		snapshot = loaded;
		blockCount = loaded.countBlocks();
		status = Status.READY;
	}
}
