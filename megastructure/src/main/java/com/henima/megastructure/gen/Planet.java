package com.henima.megastructure.gen;

import com.henima.megastructure.gen.Colossi.Colossus;
import com.henima.megastructure.gen.Shape.Xf;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The whole planet as a pure function of the seed: rolling alien steppe, one colossus (主巨构, see
 * {@link Colossi}) per SUPER×SUPER region, and between them sparser scattered sites composed by
 * {@link Grammar}, sometimes linked by sky bridges.
 * Nothing here touches Minecraft classes, so it can be previewed and tested outside the game.
 */
public final class Planet {
	public static final int CELL = 896;      // one candidate site per CELL×CELL blocks
	public static final int SEARCH = 3;      // cells searched around a chunk
	public static final int MAX_REACH = 2200; // shapes reaching further than this from their site are dropped
	public static final int SUPER = 5120;    // one colossus region
	public static final int SEA = 62;
	public static final int MIN_Y = -64;

	// terrain codes (structure codes are palette*16 + role, palette ≥ 1)
	public static final int T_STONE = 1, T_DIRT = 2, T_GRASS = 3, T_WATER = 4, T_BEDROCK = 5, T_GRAVEL = 6, T_SAND = 7, T_AIR = 8;
	public static final int PALETTES = 6;   // palettes used by the scattered sites (7 and 8 are for colossi)

	public final long seed;
	private final ConcurrentHashMap<Long, List<Shape>> cache = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<Long, Colossus[]> colossi = new ConcurrentHashMap<>();
	private static final Colossus[] NO_COLOSSUS = new Colossus[0];

	public Planet(long seed) {
		this.seed = seed;
	}

	// ------------------------------------------------------------------ terrain

	/** Terrain after the colossi have levelled their beds. */
	public double height(double x, double z) {
		double h = rawHeight(x, z);
		int sx = Math.floorDiv((int) Math.floor(x), SUPER), sz = Math.floorDiv((int) Math.floor(z), SUPER);
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				for (Colossus c : colossi(sx + dx, sz + dz)) h = c.terrain(x, z, h);
		return h;
	}

	public double rawHeight(double x, double z) {
		double broad = Noise.fbm(seed ^ 0x51ED, x / 900.0, z / 900.0, 3);
		double roll = Noise.fbm(seed ^ 0xA11E, x / 220.0, z / 220.0, 4);
		double fine = Noise.perlin(seed ^ 0xF1E, x / 40.0, z / 40.0);
		double h = 74 + broad * 46 + roll * 14 + fine * 2.0;
		// occasional flat-topped mesas
		double m = Noise.perlin(seed ^ 0x3E5A, x / 500.0, z / 500.0);
		if (m > 0.32) h += Math.min(1, (m - 0.32) * 12) * 38;
		return h;
	}

	public int surface(int x, int z) {
		return (int) Math.floor(height(x, z));
	}

	// ------------------------------------------------------------------ sites

	private List<Shape> site(int cx, int cz) {
		long key = ((long) cx << 32) ^ (cz & 0xffffffffL);
		List<Shape> s = cache.get(key);
		if (s != null) return s;
		if (cache.size() > 6000) cache.clear();
		List<Shape> built = buildSite(cx, cz);
		List<Shape> prev = cache.putIfAbsent(key, built);
		return prev != null ? prev : built;
	}

	// ------------------------------------------------------------------ colossi

	/** The colossus of a SUPER region (array of 0 or 1). */
	public Colossus[] colossi(int sx, int sz) {
		long key = ((long) sx << 32) ^ (sz & 0xffffffffL);
		Colossus[] c = colossi.get(key);
		if (c != null) return c;
		c = buildColossus(sx, sz);
		Colossus[] prev = colossi.putIfAbsent(key, c);
		return prev != null ? prev : c;
	}

	private Colossus[] buildColossus(int sx, int sz) {
		long h = Noise.hash(seed ^ 0xC0105, sx, sz);
		boolean spawn = sx == 0 && sz == 0;
		if (!spawn && Noise.unit(h) > 0.85) return NO_COLOSSUS;
		Grammar.R r = new Grammar.R(Noise.mix(h + 11));
		double pick = r.d(0, 1);
		double cx, cz, a;
		if (spawn) { // straight ahead of a player who spawns facing south (+z)
			cx = 0;
			cz = 0;
			a = pick >= 0.77 ? Math.PI / 2 : 0; // a district shows its avenue and gate down the line of sight
		} else {
			cx = Math.rint((sx + r.d(0.3, 0.7)) * SUPER);
			cz = Math.rint((sz + r.d(0.3, 0.7)) * SUPER);
			a = r.i(0, 3) * Math.PI / 2;
		}
		int ground = (int) Math.floor(rawHeight(cx, cz));
		Xf place = new Xf(a, cx, cz);
		Colossus c;
		if (pick < 0.30) c = new Colossi.Dam(r, Noise.mix(h + 1), ground, place);
		else if (pick < 0.52) c = new Colossi.Shell(r, Noise.mix(h + 2), ground, place);
		else if (pick < 0.77) c = new Colossi.Cliff(r, Noise.mix(h + 3), ground, place);
		else c = new Colossi.District(r, Noise.mix(h + 4), ground, place, new int[] {r.p(0.5) ? 7 : 1, 7, r.p(0.5) ? 4 : 3});
		c.pal = switch (c.kind.charAt(1)) {
			case '坝' -> r.pick(new Integer[] {6, 5, 1});
			case '壳' -> r.pick(new Integer[] {8, 4, 1});
			case '城' -> r.pick(new Integer[] {1, 6, 5, 4});
			default -> 7;
		};
		if (spawn) { // slide it back so its front-most point is ~700 blocks from spawn
			int g2 = (int) Math.floor(rawHeight(0, 700 - c.front));
			c = rebuildAt(c, h, pick, new Xf(a, 0, Math.rint(700 - c.front)), g2);
		}
		c.bake();
		return new Colossus[] {c};
	}

	private Colossus rebuildAt(Colossus old, long h, double pick, Xf place, int ground) {
		Grammar.R r = new Grammar.R(Noise.mix(h + 11));
		r.d(0, 1); // same draw sequence as the first build
		Colossus c;
		if (pick < 0.30) c = new Colossi.Dam(r, Noise.mix(h + 1), ground, place);
		else if (pick < 0.52) c = new Colossi.Shell(r, Noise.mix(h + 2), ground, place);
		else if (pick < 0.77) c = new Colossi.Cliff(r, Noise.mix(h + 3), ground, place);
		else c = new Colossi.District(r, Noise.mix(h + 4), ground, place, new int[] {r.p(0.5) ? 7 : 1, 7, r.p(0.5) ? 4 : 3});
		c.pal = old.pal;
		return c;
	}

	/** Colossi whose bounds touch the rectangle. */
	public List<Colossus> colossiIn(int x0, int z0, int x1, int z1) {
		List<Colossus> res = new ArrayList<>(2);
		int sx0 = Math.floorDiv(x0, SUPER) - 1, sx1 = Math.floorDiv(x1, SUPER) + 1;
		int sz0 = Math.floorDiv(z0, SUPER) - 1, sz1 = Math.floorDiv(z1, SUPER) + 1;
		for (int sx = sx0; sx <= sx1; sx++)
			for (int sz = sz0; sz <= sz1; sz++)
				for (Colossus c : colossi(sx, sz))
					if (c.wx1 >= x0 && c.wx0 <= x1 && c.wz1 >= z0 && c.wz0 <= z1) res.add(c);
		return res;
	}

	/** Centre of a site, or null if the cell is empty. */
	public double[] centre(int cx, int cz) {
		long h = Noise.hash(seed, cx, cz);
		if (cx == 0 && cz == 0) return null; // keep spawn open so the first view is a vista
		if (Noise.unit(h) > 0.34) return null;
		double jx = Noise.unit(Noise.mix(h + 1)) * 0.5 + 0.25;
		double jz = Noise.unit(Noise.mix(h + 2)) * 0.5 + 0.25;
		double x = (cx + jx) * CELL, z = (cz + jz) * CELL;
		// keep the scattered ones out of a colossus and its levelled bed
		int m = 700;
		for (Colossus c : colossiIn((int) x - m, (int) z - m, (int) x + m, (int) z + m)) {
			double u = c.xf.lu(x, z), v = c.xf.lv(x, z);
			if (u > c.uMin - m && u < c.uMax + m && v > c.vMin - m && v < c.vMax + m) return null;
		}
		return new double[] {x, z};
	}

	/** The colossus nearest to (x, z) among the surrounding regions, or null. */
	public Colossus nearestColossus(double x, double z) {
		int sx = Math.floorDiv((int) Math.floor(x), SUPER), sz = Math.floorDiv((int) Math.floor(z), SUPER);
		Colossus best = null;
		double bd = 1e18;
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				for (Colossus c : colossi(sx + dx, sz + dz)) {
					double d = Math.hypot(c.xf.ox - x, c.xf.oz - z);
					if (d < bd) { bd = d; best = c; }
				}
		return best;
	}

	/** Human-readable recipe of a site (for /megastructure locate and debugging). */
	public String describe(int cx, int cz) {
		double[] c = centre(cx, cz);
		if (c == null) return null;
		Grammar.R r = new Grammar.R(Noise.hash(seed ^ 0xC0DE, cx, cz));
		return Grammar.compose(r, surface((int) c[0], (int) c[1]), PALETTES).name;
	}

	private List<Shape> buildSite(int cx, int cz) {
		List<Shape> out = new ArrayList<>();
		double[] c = centre(cx, cz);
		if (c != null) {
			Grammar.R r = new Grammar.R(Noise.hash(seed ^ 0xC0DE, cx, cz));
			int ground = surface((int) c[0], (int) c[1]);
			Grammar.Part p = Grammar.compose(r, ground, PALETTES);
			Xf place = new Xf(r.d(0, Math.PI * 2), c[0], c[1]);
			p.move(place);
			out.addAll(p.shapes);
			if (r.p(0.45)) { // a ruined one: erosion over the whole footprint
				double reach = Math.min(MAX_REACH, p.reach + 60);
				int top = 0;
				for (Shape s : p.shapes) top = Math.max(top, s.yMax);
				Shape.Erosion e = new Shape.Erosion(Noise.hash(seed, cx, cz, 77), r.d(0.12, 0.3), r.d(14, 40), ground, -reach, reach, -reach, reach, top + 2);
				e.xf = place;
				out.add(e);
			}
			// links to the east and south neighbours
			for (int k = 0; k < 2; k++) {
				int nx = cx + (k == 0 ? 1 : 0), nz = cz + (k == 1 ? 1 : 0);
				double[] d = centre(nx, nz);
				if (d == null) continue;
				Grammar.R lr = new Grammar.R(Noise.hash(seed ^ 0xB81D, cx * 2L + k, cz));
				if (!lr.p(0.25)) continue;
				double dx = d[0] - c[0], dz = d[1] - c[1];
				double len = Math.sqrt(dx * dx + dz * dz);
				double mx = (c[0] + d[0]) / 2, mz = (c[1] + d[1]) / 2;
				int g = Math.min(ground, surface((int) mx, (int) mz)) - 20;
				int deck = g + 20 + (int) lr.d(160, 640);
				Grammar.Part b = Grammar.bridge(lr, g, lr.d(0.6, 1.0), len / 2, deck).pal(lr.i(1, PALETTES));
				b.move(new Xf(Math.atan2(dz, dx), mx, mz));
				out.addAll(b.shapes);
			}
		}
		for (Shape s : out) s.bake();
		if (c != null) out.removeIf(s -> Math.max(Math.max(Math.abs(s.wx0 - c[0]), Math.abs(s.wx1 - c[0])),
				Math.max(Math.abs(s.wz0 - c[1]), Math.abs(s.wz1 - c[1]))) > MAX_REACH);
		return out;
	}

	/** All shapes whose footprint touches the given block rectangle. */
	public List<Shape> shapesIn(int x0, int z0, int x1, int z1) {
		List<Shape> res = new ArrayList<>();
		int cx0 = Math.floorDiv(x0, CELL) - SEARCH, cx1 = Math.floorDiv(x1, CELL) + SEARCH;
		int cz0 = Math.floorDiv(z0, CELL) - SEARCH, cz1 = Math.floorDiv(z1, CELL) + SEARCH;
		for (int cx = cx0; cx <= cx1; cx++)
			for (int cz = cz0; cz <= cz1; cz++)
				for (Shape s : site(cx, cz))
					if (s.wx1 >= x0 && s.wx0 <= x1 && s.wz1 >= z0 && s.wz0 <= z1) res.add(s);
		res.addAll(0, colossiIn(x0, z0, x1, z1)); // colossi first, scattered sites paint over them
		return res;
	}

	// ------------------------------------------------------------------ chunk filling

	public interface Sink {
		/** lx, lz in 0..15; code: terrain code (1..8) or palette*16+role (≥17). */
		void set(int lx, int y, int lz, int code);
	}

	/**
	 * Fills one 16×16 column block. Returns the highest y written per column (index lx + lz*16) so the
	 * caller can update heightmaps.
	 */
	public void fillChunk(int chunkX, int chunkZ, int minY, int maxY, Sink sink) {
		int bx = chunkX << 4, bz = chunkZ << 4;
		List<Shape> shapes = shapesIn(bx, bz, bx + 15, bz + 15);
		Shape[] col = new Shape[shapes.size()];
		int[] clo = new int[shapes.size()], chi = new int[shapes.size()];
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = bx + lx, z = bz + lz;
				int h = surface(x, z);
				// --- terrain
				int topY = Math.max(h, SEA);
				for (int y = minY; y <= Math.min(topY, maxY); y++) {
					int code;
					if (y < minY + 3 && Noise.speckle(seed, x, y, z) < 0.6 - 0.2 * (y - minY)) code = T_BEDROCK;
					else if (y <= h - 4) code = T_STONE;
					else if (y < h) code = (h <= SEA + 1) ? T_SAND : T_DIRT;
					else if (y == h) code = (h < SEA) ? T_GRAVEL : (h <= SEA + 1 ? T_SAND : T_GRASS);
					else code = T_WATER;
					sink.set(lx, y, lz, code);
				}
				// --- structures
				int n = 0, y0 = Integer.MAX_VALUE, y1 = Integer.MIN_VALUE;
				for (Shape s : shapes) {
					if (x < s.wx0 || x > s.wx1 || z < s.wz0 || z > s.wz1) continue;
					long sp = s.span(x, z);
					int lo = Shape.lo(sp), hi = Shape.hi(sp);
					if (lo > hi) continue;
					clo[n] = lo;
					chi[n] = hi;
					col[n++] = s;
					y0 = Math.min(y0, lo);
					y1 = Math.max(y1, hi);
				}
				if (n == 0) continue;
				y0 = Math.max(y0, minY + 1);
				y1 = Math.min(y1, maxY);
				for (int y = y0; y <= y1; y++) {
					int code = 0;
					for (int i = 0; i < n; i++) {
						if (y < clo[i] || y > chi[i]) continue;
						if (col[i].erodeOnly && code < 16) continue;
						int r = col[i].eval(x, y, z);
						if (r == Shape.NONE) continue;
						if (col[i].erodeOnly) {
							code = T_AIR;
							continue;
						}
						code = r == Shape.CARVE ? (y <= SEA && y > h ? T_WATER : T_AIR) : r >= 16 ? r : col[i].pal * 16 + r;
					}
					if (code != 0) sink.set(lx, y, lz, code);
				}
			}
		}
	}
}
