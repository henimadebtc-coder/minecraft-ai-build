package com.henima.megastructure.gen;

import com.henima.megastructure.gen.Shape.Xf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The whole planet as a pure function of the seed: rolling alien steppe plus a lattice of megastructure
 * sites. Each site is composed by {@link Grammar}; neighbouring sites are sometimes linked by sky bridges.
 * Nothing here touches Minecraft classes, so it can be previewed and tested outside the game.
 */
public final class Planet {
	public static final int CELL = 896;      // one candidate site per CELL×CELL blocks
	public static final int SEARCH = 3;      // cells searched around a chunk
	public static final int MAX_REACH = 2200; // shapes reaching further than this from their site are dropped
	public static final int SEA = 62;
	public static final int MIN_Y = -64;

	// terrain codes (structure codes are palette*16 + role, palette ≥ 1)
	public static final int T_STONE = 1, T_DIRT = 2, T_GRASS = 3, T_WATER = 4, T_BEDROCK = 5, T_GRAVEL = 6, T_SAND = 7, T_AIR = 8;
	public static final int PALETTES = 6;

	public final long seed;
	private final Map<Long, List<Shape>> cache = new LinkedHashMap<>(256, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, List<Shape>> e) {
			return size() > 512;
		}
	};

	public Planet(long seed) {
		this.seed = seed;
	}

	// ------------------------------------------------------------------ terrain

	public double height(double x, double z) {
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
		synchronized (cache) {
			List<Shape> s = cache.get(key);
			if (s != null) return s;
		}
		List<Shape> built = buildSite(cx, cz);
		synchronized (cache) {
			cache.put(key, built);
		}
		return built;
	}

	/** Centre of a site, or null if the cell is empty. */
	public double[] centre(int cx, int cz) {
		long h = Noise.hash(seed, cx, cz);
		if (cx == 0 && cz == 0) return null; // keep spawn open so the first view is a vista
		if (Noise.unit(h) > 0.58) return null;
		double jx = Noise.unit(Noise.mix(h + 1)) * 0.5 + 0.25;
		double jz = Noise.unit(Noise.mix(h + 2)) * 0.5 + 0.25;
		return new double[] {(cx + jx) * CELL, (cz + jz) * CELL};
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
				if (!lr.p(0.33)) continue;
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
					col[n++] = s;
					y0 = Math.min(y0, s.yMin);
					y1 = Math.max(y1, s.yMax);
				}
				if (n == 0) continue;
				y0 = Math.max(y0, minY + 1);
				y1 = Math.min(y1, maxY);
				for (int y = y0; y <= y1; y++) {
					int code = 0;
					for (int i = 0; i < n; i++) {
						if (col[i].erodeOnly && code < 16) continue;
						int r = col[i].eval(x, y, z);
						if (r == Shape.NONE) continue;
						if (col[i].erodeOnly) {
							code = T_AIR;
							continue;
						}
						code = r == Shape.CARVE ? (y <= SEA && y > h ? T_WATER : T_AIR) : col[i].pal * 16 + r;
					}
					if (code != 0) sink.set(lx, y, lz, code);
				}
			}
		}
	}
}
