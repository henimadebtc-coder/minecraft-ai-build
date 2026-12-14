package com.henima.megastructure.gen;

/**
 * A solid (or carving) primitive placed in the world by a rigid transform. Every primitive is evaluated
 * point by point in its own local frame (u = along, v = across, y = up), which lets the generator build
 * shapes far bigger than a chunk and still fill each chunk independently.
 */
public abstract class Shape {
	public static final int NONE = 0, BODY = 1, RIB = 2, TRIM = 3, LIGHT = 4, DARK = 5, GLASS = 6, METAL = 7;
	public static final int FLOOR = 8, PANEL = 9, PANEL2 = 10, PAVE = 11;
	/** Ladders facing north / east / south / west (the ladder's back rests on the block behind it). */
	public static final int LADDER_N = 12, LADDER_E = 13, LADDER_S = 14, LADDER_W = 15;
	public static final int CARVE = -1;
	/** An empty column span. */
	public static final long EMPTY = pack(1, 0);

	public static long pack(int lo, int hi) { return ((long) lo << 32) | (hi & 0xffffffffL); }
	public static int lo(long span) { return (int) (span >> 32); }
	public static int hi(long span) { return (int) span; }

	/** 2D rigid transform: rotate by angle, then translate. */
	public static final class Xf {
		public static final Xf ID = new Xf(0, 0, 0);
		public final double a, ox, oz, c, s;

		public Xf(double a, double ox, double oz) {
			this.a = a;
			this.ox = ox;
			this.oz = oz;
			double q = a / (Math.PI / 2);
			if (Math.abs(q - Math.rint(q)) < 1e-9) { // exact quarter turns keep huge flat faces block-aligned
				int k = Math.floorMod((int) Math.rint(q), 4);
				this.c = k == 0 ? 1 : k == 2 ? -1 : 0;
				this.s = k == 1 ? 1 : k == 3 ? -1 : 0;
			} else {
				this.c = Math.cos(a);
				this.s = Math.sin(a);
			}
		}

		public double lu(double x, double z) { double dx = x - ox, dz = z - oz; return c * dx + s * dz; }
		public double lv(double x, double z) { double dx = x - ox, dz = z - oz; return -s * dx + c * dz; }

		public double wx(double u, double v) { return ox + c * u - s * v; }
		public double wz(double u, double v) { return oz + s * u + c * v; }

		/** this ∘ child: first child, then this. */
		public Xf then(Xf child) {
			return new Xf(a + child.a, wx(child.ox, child.oz), wz(child.ox, child.oz));
		}
	}

	public Xf xf = Xf.ID;
	public int pal;
	public boolean carve;
	/** Only removes blocks already placed by structures (ruin erosion), never terrain. */
	public boolean erodeOnly;
	// local bounds
	public double uMin, uMax, vMin, vMax;
	public int yMin, yMax;
	// world bounds (filled by bake())
	public int wx0, wx1, wz0, wz1;

	protected Shape bounds(double uMin, double uMax, double vMin, double vMax, int yMin, int yMax) {
		this.uMin = uMin; this.uMax = uMax; this.vMin = vMin; this.vMax = vMax;
		this.yMin = yMin; this.yMax = yMax;
		return this;
	}

	public Shape carving() { carve = true; return this; }

	public void bake() {
		double[] us = {uMin, uMax, uMin, uMax}, vs = {vMin, vMin, vMax, vMax};
		double x0 = 1e18, x1 = -1e18, z0 = 1e18, z1 = -1e18;
		for (int i = 0; i < 4; i++) {
			double x = xf.wx(us[i], vs[i]), z = xf.wz(us[i], vs[i]);
			x0 = Math.min(x0, x); x1 = Math.max(x1, x);
			z0 = Math.min(z0, z); z1 = Math.max(z1, z);
		}
		wx0 = (int) Math.floor(x0) - 1; wx1 = (int) Math.ceil(x1) + 1;
		wz0 = (int) Math.floor(z0) - 1; wz1 = (int) Math.ceil(z1) + 1;
	}

	/** Returns NONE, CARVE or a role at the given block centre. */
	public final int eval(int x, int y, int z) {
		if (y < yMin || y > yMax) return NONE;
		double dx = x + 0.5 - xf.ox, dz = z + 0.5 - xf.oz;
		double u = xf.c * dx + xf.s * dz;
		double v = -xf.s * dx + xf.c * dz;
		if (u < uMin || u > uMax || v < vMin || v > vMax) return NONE;
		int r = localW(u, v, y, x, z);
		if (r == NONE) return NONE;
		return carve ? CARVE : r;
	}

	/**
	 * Vertical range [lo, hi] this shape can occupy in the world column (x, z), packed with {@link #pack}.
	 * Large field shapes override {@link #colSpan} so the chunk filler skips empty sky.
	 */
	public final long span(int x, int z) {
		double u = xf.lu(x + 0.5, z + 0.5), v = xf.lv(x + 0.5, z + 0.5);
		if (u < uMin || u > uMax || v < vMin || v > vMax) return EMPTY;
		return colSpan(u, v);
	}

	protected long colSpan(double u, double v) { return pack(yMin, yMax); }

	/** Local evaluation that also knows the world block (for world-aligned details such as ladders). */
	protected int localW(double u, double v, int y, int x, int z) { return local(u, v, y); }

	protected abstract int local(double u, double v, int y);

	static int floorMod(double x, int m) {
		return Math.floorMod((int) Math.floor(x), m);
	}

	// ------------------------------------------------------------------ primitives

	/** Box with optional taper, lean, vertical fluting, lit window bands and hollow floors. */
	public static final class Box extends Shape {
		final double a, b; // half extents at base
		final int y0, y1;
		public double taper;       // 0 = straight, 1 = comes to a point
		public double lean;        // u-offset at top, as fraction of height (quadratic curl)
		public int flute;          // groove period (0 = smooth)
		public int fluteDepth = 2;
		public int windowBand;     // lit windows in the lowest N blocks
		public int hollow;         // wall thickness when hollow (0 = solid)
		public int floor = 24;
		public int role = BODY;

		public Box(double a, double b, int y0, int y1) {
			this.a = a; this.b = b; this.y0 = y0; this.y1 = y1;
		}

		public Box done() {
			double l = Math.abs(lean) * (y1 - y0);
			return (Box) bounds(-a - l - 1, a + l + 1, -b - 1, b + 1, y0, y1);
		}

		@Override
		protected int local(double u, double v, int y) {
			double t = (y - y0) / (double) Math.max(1, y1 - y0);
			double k = 1 - taper * t;
			double ha = a * k, hb = b * k;
			u -= lean * (y1 - y0) * t * t;
			double du = ha - Math.abs(u), dv = hb - Math.abs(v);
			if (du < 0 || dv < 0) return NONE;
			int fromTop = y1 - y;
			if (fromTop < 2) return TRIM;
			if (hollow > 0 && du > hollow && dv > hollow && y > y0 + hollow && fromTop > hollow) {
				int fy = Math.floorMod(y - y0, floor);
				if (fy == 0) return DARK;
				if (fy == floor - 1 && floorMod(u, 9) == 0 && floorMod(v, 9) == 0) return LIGHT;
				return NONE;
			}
			boolean nearU = du < fluteDepth, nearV = dv < fluteDepth;
			if (nearU && nearV) return TRIM;
			if (windowBand > 0 && y - y0 < windowBand && (nearU || nearV) && du + dv > 0) {
				int ly = y - y0;
				double along = nearU ? v : u;
				if (Math.floorMod(ly, 6) >= 2 && Math.floorMod(ly, 6) <= 3 && floorMod(along, 5) >= 2) {
					return (Noise.speckle(pal * 31L + 7, (int) along, ly, (int) a) < 0.55) ? LIGHT : DARK;
				}
			}
			if (flute > 0 && (nearU || nearV)) {
				double along = nearU ? v : u;
				int m = floorMod(along, flute);
				if (m < (flute + 1) / 2) return (nearU ? du : dv) < fluteDepth - 1 ? NONE : DARK;
				return RIB;
			}
			return role;
		}
	}

	/** Vertical cylinder or tube, with taper and circumferential fluting. */
	public static final class Cyl extends Shape {
		final double r;
		final int y0, y1;
		public double taper;
		public double shell;   // 0 = solid
		public int flute;
		public int windowBand;
		public int role = BODY;
		public boolean floors;

		public Cyl(double r, int y0, int y1) {
			this.r = r; this.y0 = y0; this.y1 = y1;
		}

		public Cyl done() {
			return (Cyl) bounds(-r - 1, r + 1, -r - 1, r + 1, y0, y1);
		}

		@Override
		protected int local(double u, double v, int y) {
			double t = (y - y0) / (double) Math.max(1, y1 - y0);
			double R = r * (1 - taper * t);
			double d = Math.sqrt(u * u + v * v);
			if (d > R) return NONE;
			double depth = R - d;
			if (shell > 0 && depth > shell) {
				if (floors && Math.floorMod(y - y0, 30) == 0) return DARK;
				return NONE;
			}
			if (y1 - y < 2) return TRIM;
			if (shell > 0 && depth > shell - 1.5) return DARK; // inner face
			double arc = Math.atan2(v, u) * R;
			if (windowBand > 0 && y - y0 < windowBand && depth < 1.5) {
				int ly = y - y0;
				if (Math.floorMod(ly, 7) >= 2 && Math.floorMod(ly, 7) <= 4 && floorMod(arc, 6) >= 3) return LIGHT;
			}
			if (flute > 0 && depth < 2) {
				return floorMod(arc, flute) < (flute + 1) / 2 ? (depth < 1 ? NONE : DARK) : RIB;
			}
			return role;
		}
	}

	/** Ring standing upright in the u–y plane, axis along v: arches, gates and sky rings. */
	public static final class RingV extends Shape {
		final double R, th, hw;
		final int yc;
		public int flute = 6;
		public boolean disk; // solid disk (for carving arched openings)

		public RingV(double R, double th, double halfWidth, int yc) {
			this.R = R; this.th = th; this.hw = halfWidth; this.yc = yc;
			bounds(-R - 1, R + 1, -halfWidth - 1, halfWidth + 1, (int) (yc - R - 1), (int) (yc + R + 1));
		}

		@Override
		protected int local(double u, double v, int y) {
			if (Math.abs(v) > hw) return NONE;
			double dy = y + 0.5 - yc;
			double d = Math.sqrt(u * u + dy * dy);
			if (d > R) return NONE;
			if (disk) return BODY;
			if (d < R - th) return NONE;
			double ev = hw - Math.abs(v);
			if (ev < 2) return TRIM;
			double arc = Math.atan2(dy, u) * R;
			if (d < R - th + 2) {
				return floorMod(arc, flute) < flute / 2 ? DARK : RIB; // ribbed inner face
			}
			if (d > R - 1.5 && floorMod(v, 12) == 0) return LIGHT;
			return BODY;
		}
	}

	/** Straight beam between two local points, square-ish cross section. */
	public static final class Beam extends Shape {
		final double u0, v0, y0, u1, v1, y1, r;
		public int role = BODY;

		public Beam(double u0, double v0, double y0, double u1, double v1, double y1, double r) {
			this.u0 = u0; this.v0 = v0; this.y0 = y0; this.u1 = u1; this.v1 = v1; this.y1 = y1; this.r = r;
			bounds(Math.min(u0, u1) - r - 1, Math.max(u0, u1) + r + 1, Math.min(v0, v1) - r - 1, Math.max(v0, v1) + r + 1,
					(int) Math.floor(Math.min(y0, y1) - r - 1), (int) Math.ceil(Math.max(y0, y1) + r + 1));
		}

		@Override
		protected int local(double u, double v, int y) {
			double py = y + 0.5;
			double dx = u1 - u0, dy = y1 - y0, dz = v1 - v0;
			double len2 = dx * dx + dy * dy + dz * dz;
			double t = len2 == 0 ? 0 : ((u - u0) * dx + (py - y0) * dy + (v - v0) * dz) / len2;
			t = Math.max(0, Math.min(1, t));
			double ex = u - (u0 + dx * t), ey = py - (y0 + dy * t), ez = v - (v0 + dz * t);
			double d = Math.max(Math.abs(ey), Math.sqrt(ex * ex + ez * ez)) ;
			if (d > r) return NONE;
			if (d > r - 1.2) return (floorMod(t * Math.sqrt(len2), 10) == 0) ? TRIM : role;
			return role;
		}
	}

	/** Ruin erosion: carves ragged holes where 3D noise exceeds a threshold that rises with height. */
	public static final class Erosion extends Shape {
		final long seed;
		final double amount, scale;
		final int ground;

		public Erosion(long seed, double amount, double scale, int ground, double uMin, double uMax, double vMin, double vMax, int yMax) {
			this.seed = seed; this.amount = amount; this.scale = scale; this.ground = ground;
			carve = true;
			erodeOnly = true;
			bounds(uMin, uMax, vMin, vMax, ground + 6, yMax);
		}

		@Override
		protected int local(double u, double v, int y) {
			double n = Noise.value3(seed, u / scale, y / scale, v / scale) * 0.65
					+ Noise.value3(seed + 9, u / (scale * 0.3), y / (scale * 0.3), v / (scale * 0.3)) * 0.35;
			// more damage high up and at the very edges of the shape's reach
			double t = 1 - amount;
			return n > t ? BODY : NONE;
		}
	}

	/** Ellipsoid (domes, pods, the bulb of a needle). */
	public static final class Ellip extends Shape {
		final double ru, rv, ry, cy;
		public int role = BODY;
		public int flute;

		public Ellip(double ru, double rv, double ry, double cy) {
			this.ru = ru; this.rv = rv; this.ry = ry; this.cy = cy;
			bounds(-ru - 1, ru + 1, -rv - 1, rv + 1, (int) (cy - ry - 1), (int) (cy + ry + 1));
		}

		@Override
		protected int local(double u, double v, int y) {
			double dy = (y + 0.5 - cy) / ry;
			double q = (u / ru) * (u / ru) + (v / rv) * (v / rv) + dy * dy;
			if (q > 1) return NONE;
			if (flute > 0 && q > 0.94) {
				double arc = Math.atan2(v, u) * ru;
				return floorMod(arc, flute) < flute / 2 ? DARK : RIB;
			}
			return role;
		}
	}
}
