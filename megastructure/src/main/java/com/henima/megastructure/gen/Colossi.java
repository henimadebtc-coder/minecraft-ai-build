package com.henima.megastructure.gen;

import com.henima.megastructure.gen.Shape.Xf;

/**
 * 主巨构 — single structures kilometres across that rise to the ceiling of the world. Unlike the scattered
 * composites in {@link Grammar}, each is one "field": a function that answers what block sits at any point,
 * including its interior program (galleries, shafts, halls, decks, floors), so its size costs nothing extra.
 */
public final class Colossi {
	private Colossi() {}

	static final int TOP = Grammar.TOP;

	/**
	 * Concave fillet: a surface that leaves the ground tangentially and turns vertical at height B, reaching
	 * A blocks out in front of its wall plane. Returns the face offset (≤ 0) at height yp.
	 */
	static double fillet(double yp, double A, double B) {
		if (yp >= B) return 0;
		if (yp <= 0) return -A;
		double t = (yp - B) / B;
		return -A + A * Math.sqrt(Math.max(0, 1 - t * t));
	}

	/** Height of the fillet's solid at face offset v (inverse of {@link #fillet}); -1 if in front of its foot. */
	static double filletTop(double v, double A, double B) {
		if (v >= 0) return B;
		if (v < -A) return -1;
		double t = (v + A) / A;
		return B - B * Math.sqrt(Math.max(0, 1 - t * t));
	}

	static double h01(long seed, long a, long b) {
		return Noise.unit(Noise.hash(seed, a, b));
	}

	static double h01(long seed, long a, long b, long c) {
		return Noise.unit(Noise.hash(seed, a, b, c));
	}

	static double smooth(double e0, double e1, double x) {
		double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
		return t * t * (3 - 2 * t);
	}

	static int fm(double x, int m) {
		return Math.floorMod((int) Math.floor(x), m);
	}

	/** Base of all colossi. */
	public abstract static class Colossus extends Shape {
		public final long seed;
		public final int g;          // ground level the structure is founded on
		public String kind, purpose;
		/** Most-forward local v (the side facing the viewer), used to place the one in front of spawn. */
		public double front;

		Colossus(long seed, int g) {
			this.seed = seed;
			this.g = g;
		}

		@Override
		protected int local(double u, double v, int y) {
			return NONE;
		}

		/** Terrain height after this structure has levelled its bed. */
		public double terrain(double x, double z, double h) {
			return h;
		}

		/** Local-frame distance outside the levelled bed (0 inside); subclasses describe their bed. */
		protected double bedDistance(double u, double v) {
			return 1e9;
		}

		protected double level(double x, double z, double h, double blend) {
			double d = bedDistance(xf.lu(x, z), xf.lv(x, z));
			if (d >= blend) return h;
			double w = 1 - smooth(0, blend, d);
			double target = g + (h - g) * 0.06; // keep a hint of the old relief
			return h + (target - h) * w;
		}

		/** Rough world-space radius used to keep the scattered structures away. */
		public double radius() {
			return Math.max(Math.max(Math.abs(uMin), Math.abs(uMax)), Math.max(Math.abs(vMin), Math.abs(vMax)));
		}
	}

	// =====================================================================================================
	// 巨坝 — the dam / bulwark
	// =====================================================================================================

	/**
	 * A wall several kilometres long, rising to the ceiling, its downstream face sweeping into the plain in a
	 * concave fillet, fronted by buttress fins whose feet run hundreds of blocks across the grass. Optionally
	 * curved in plan so it wraps around (or bows away from) the viewer. Inside: inspection galleries every G
	 * blocks with lit window slits, ladder shafts, turbine halls at the base, and spillway gates.
	 */
	public static final class Dam extends Colossus {
		final double L, Tc, Aw, Bw, P, wf, Af, Bf, Df, arcR, vg, gw, gh;
		final int Hp, G, m, hallH;
		final boolean gates;
		double hallV0;
		int[] sx = new int[0], sz = new int[0];

		public Dam(Grammar.R r, long seed, int g, Xf place) {
			super(seed, g);
			kind = "巨坝 Bulwark";
			purpose = "大气滞留坝 · atmospheric retention dam";
			L = r.d(1300, 2200);
			Hp = Math.min(TOP - g - 4, (int) r.d(1400, 1950));
			Tc = r.d(56, 130);
			Aw = r.d(60, 200);
			Bw = r.d(140, 420);
			P = r.d(70, 150);
			wf = r.d(6, Math.min(18, P * 0.18));
			Af = r.d(260, 720);
			Bf = Math.min(Hp * 0.8, r.d(520, 1300));
			Df = r.d(8, 34);
			arcR = r.p(0.45) ? (r.p(0.6) ? 1 : -1) * r.d(2600, 6000) : 0;
			G = r.i(44, 80);
			vg = Tc * 0.5;
			m = Math.max(1, (int) Math.rint(330 / P));
			hallH = 34;
			gates = m >= 2 && r.p(0.7);
			gw = Math.min(r.d(18, 46), P / 2 - wf - 4);
			gh = r.d(60, 150);
			hallV0 = fillet(hallH + 4, Aw, Bw) + 5;
			xf = place;
			// local bounds by sampling the bent footprint
			double vMinP = -(Af + Df) - 2, vMaxP = Tc + 3;
			double u0 = 1e18, u1 = -1e18, v0 = 1e18, v1 = -1e18;
			for (int i = 0; i <= 8; i++) {
				double up = -L + 2 * L * i / 8.0;
				for (double vp : new double[] {vMinP, vMaxP}) {
					double[] q = toLocal(up, vp);
					u0 = Math.min(u0, q[0]); u1 = Math.max(u1, q[0]);
					v0 = Math.min(v0, q[1]); v1 = Math.max(v1, q[1]);
				}
			}
			bounds(u0 - 4, u1 + 4, v0 - 4, v1 + 4, g - 60, g + Hp + 3);
			front = v0;
		}

		double[] toLocal(double up, double vp) {
			if (arcR > 0) {
				double th = up / arcR, rr = vp + arcR;
				return new double[] {rr * Math.sin(th), rr * Math.cos(th) - arcR};
			} else if (arcR < 0) {
				double Q = -arcR, th = up / Q, rr = Q - vp;
				return new double[] {rr * Math.sin(th), Q - rr * Math.cos(th)};
			}
			return new double[] {up, vp};
		}

		/** Writes dam coordinates (u', v') of local (u, v) into out. */
		void toDam(double u, double v, double[] out) {
			if (arcR > 0) {
				double dv = v + arcR;
				out[0] = Math.atan2(u, dv) * arcR;
				out[1] = Math.hypot(u, dv) - arcR;
			} else if (arcR < 0) {
				double Q = -arcR, dv = Q - v;
				out[0] = Math.atan2(u, dv) * Q;
				out[1] = Q - Math.hypot(u, dv);
			} else {
				out[0] = u;
				out[1] = v;
			}
		}

		@Override
		public void bake() {
			super.bake();
			// world-aligned ladder shafts at every m-th mid-point between fins
			java.util.List<int[]> l = new java.util.ArrayList<>();
			for (int j = -200; j <= 200; j++) {
				double us = (j * m + 0.5) * P;
				if (Math.abs(us) > L - 60) continue;
				double[] q = toLocal(us, vg);
				l.add(new int[] {(int) Math.floor(xf.wx(q[0], q[1])), (int) Math.floor(xf.wz(q[0], q[1]))});
			}
			sx = new int[l.size()];
			sz = new int[l.size()];
			for (int i = 0; i < sx.length; i++) {
				sx[i] = l.get(i)[0];
				sz[i] = l.get(i)[1];
			}
		}

		@Override
		protected double bedDistance(double u, double v) {
			double[] q = new double[2];
			toDam(u, v, q);
			double du = Math.max(0, Math.abs(q[0]) - L);
			double dv = Math.max(0, Math.max(-(Af + Df) - q[1], q[1] - Tc));
			return Math.hypot(du, dv);
		}

		@Override
		public double terrain(double x, double z, double h) {
			return level(x, z, h, 260);
		}

		@Override
		protected long colSpan(double u, double v) {
			double[] q = new double[2];
			toDam(u, v, q);
			double up = q[0], vp = q[1];
			if (Math.abs(up) > L + 1 || vp > Tc + 2 || vp < -(Af + Df) - 2) return EMPTY;
			if (vp >= -1) return pack(g - 60, g + Hp + 3);
			double top = filletTop(vp, Aw, Bw);
			if (Math.abs(up) <= L - P * 0.5) top = Math.max(top, vp >= -Df ? Hp : filletTop(vp + Df, Af, Bf));
			if (top < 0) return pack(g - 60, g);
			return pack(g - 60, g + (int) Math.ceil(top) + 2);
		}

		@Override
		protected int localW(double u, double v, int y, int x, int z) {
			double[] q = new double[2];
			toDam(u, v, q);
			double up = q[0], vp = q[1];
			if (Math.abs(up) > L) return NONE;
			int yp = y - g;
			double du = up - P * Math.rint(up / P);
			boolean finsHere = Math.abs(up) <= L - P * 0.5;
			if (yp < 0) { // plinth that anchors the dam where the ground dips
				boolean foot = (vp >= -Aw && vp <= Tc) || (finsHere && Math.abs(du) <= wf && vp >= -(Af + Df) && vp < 0);
				return foot ? BODY : NONE;
			}
			double faceW = fillet(yp, Aw, Bw);
			double finFace = fillet(yp, Af, Bf) - Df;
			double wfe = wf * (1 - 0.55 * Math.min(1, Math.max(0, -vp) / (Af + Df)));
			boolean inWall = vp >= faceW && vp <= Tc && yp <= Hp + 2;
			boolean inFin = finsHere && vp >= finFace && vp < 0 && Math.abs(du) <= wfe && yp <= Hp;
			if (!inWall && !inFin) return NONE;
			if (inWall && yp > Hp) { // crest parapet
				if (shaftAt(x, z) >= 0) return NONE;
				return (vp < 1.5 || vp > Tc - 1.5) ? TRIM : NONE;
			}
			if (inFin && !inWall) {
				double sd = Math.min(vp - finFace, wfe - Math.abs(du));
				if (sd < 1.2) return wfe - Math.abs(du) < 1 ? TRIM : (fm(up, 3) == 0 ? RIB : PANEL);
				return BODY;
			}
			int r = interior(up, vp, yp, du, x, z);
			if (r != -2) return r;
			double depth = vp - faceW;
			if (depth < 1.5) { // downstream face: joints and weathering streaks
				if (Math.floorMod(yp, 24) == 0) return DARK;
				double streak = h01(seed, (long) Math.floor(up / 3), 7);
				if (streak < 0.18) return PANEL;
				if (streak > 0.93) return PANEL2;
			}
			return BODY;
		}

		int shaftAt(int x, int z) {
			for (int i = 0; i < sx.length; i++)
				if (Math.abs(x - sx[i]) <= 2 && Math.abs(z - sz[i]) <= 2) return i;
			return -1;
		}

		/** Interior program; -2 means "solid wall here". */
		int interior(double up, double vp, int yp, double du, int x, int z) {
			// ladder shafts (world-aligned so ladders can face north)
			for (int i = 0; i < sx.length; i++) {
				int dx = x - sx[i], dz = z - sz[i];
				if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && yp >= 1) {
					if (dx == 0 && dz == 2) return LADDER_N;
					return NONE;
				}
				if (Math.abs(dx) <= 2 && dz == 3 && yp >= 1 && yp <= hallH + 1) return BODY; // ladder backing inside the hall
			}
			int k = Math.floorDiv(yp - 20, G), base = 20 + k * G, ly = yp - base;
			boolean galleryLevel = k >= 0 && base + 6 < Hp;
			// galleries along the wall
			if (galleryLevel && Math.abs(vp - vg) <= 2.5) {
				if (ly >= 0 && ly <= 4) return NONE;
				if (ly == -1) return FLOOR;
				if (ly == 5 && fm(up, 10) == 0 && Math.abs(vp - vg) < 0.6) return LIGHT;
			}
			// window slits from the galleries to the downstream face
			if (galleryLevel && vp < vg - 2.5 && ly >= 1 && ly <= 3 && fm(up, 16) <= 1 && Math.abs(du) > wf + 2) {
				if (vp - fillet(yp, Aw, Bw) < 1) return h01(seed, (long) Math.floor(up / 16), base) < 0.35 ? LIGHT : GLASS;
				return NONE;
			}
			// turbine halls under each shaft, entered by an arched tunnel
			double j = Math.rint((up / P - 0.5) / m), us = (j * m + 0.5) * P, ds = up - us;
			double hallV1 = Tc - 6;
			boolean hall = Math.abs(us) <= L - 60 && hallV1 - hallV0 >= 16;
			if (hall && Math.abs(ds) <= 40 && yp <= hallH + 1 && vp >= hallV0 && vp <= hallV1) {
				if (yp == 0) return FLOOR;
				if (yp == hallH + 1) return (fm(up, 8) == 0 && fm(vp, 8) == 0) ? LIGHT : BODY;
				double tu = ds - 20 * Math.rint(ds / 20), tv = vp - (hallV0 + hallV1) / 2;
				if (tu * tu + tv * tv <= 36 && yp <= 22) return yp >= 21 ? TRIM : METAL;
				return NONE;
			}
			if (hall && Math.abs(ds) <= 7 && vp < hallV0 + 1 && yp >= 1
					&& (yp <= 10 || ds * ds + (yp - 10) * (yp - 10) <= 49)) return NONE;
			// spillway gates straight through the wall
			if (gates) {
				double km = Math.floor(up / P);
				if (Math.floorMod((long) km, m) == m / 2 && Math.abs(up) < L - P) {
					double dg = up - (km + 0.5) * P, arcBase = gh - gw;
					if (Math.abs(dg) <= gw && yp >= 1 && (yp <= arcBase || dg * dg + (yp - arcBase) * (yp - arcBase) <= gw * gw)) return NONE;
					if (Math.abs(dg) <= gw + 3 && yp >= 1 && (yp <= arcBase || dg * dg + (yp - arcBase) * (yp - arcBase) <= (gw + 3) * (gw + 3))
							&& vp - fillet(yp, Aw, Bw) < 2) return TRIM;
				}
			}
			return -2;
		}
	}

	// =====================================================================================================
	// 弧壳 — ring-habitat fragment
	// =====================================================================================================

	/**
	 * A plated skin kilometres long that leaves the grass tangentially, turns vertical, climbs to the top of
	 * the world and (often) curls back over the viewer's head — a broken piece of a ring habitat. The skin
	 * is hollow with habitation decks; its back is a lattice of ribs and stringers.
	 */
	public static final class Shell extends Colossus {
		final double L, R, S, R2, phi, T, Pr, Dr, top;

		public Shell(Grammar.R r, long seed, int g, Xf place) {
			super(seed, g);
			kind = "弧壳 Ringwall";
			purpose = "环带栖居残片 · ring-habitat fragment";
			L = r.d(1100, 2100);
			R = r.d(240, 640);
			T = r.d(14, 34);
			Dr = r.d(60, 180);
			Pr = r.d(60, 120);
			double hav = TOP - g - 30;
			double curl = r.p(0.7) ? r.d(Math.toRadians(35), Math.toRadians(118)) : 0;
			double r2 = r.d(260, 700);
			double reachUp = curl == 0 ? 0 : (r2 + T + Dr) * (curl >= Math.PI / 2 ? 1 : Math.sin(curl));
			double s = hav - R - reachUp;
			if (s < 100) {
				s = 100;
				r2 = Math.max(120, (hav - R - 100) / (curl >= Math.PI / 2 ? 1 : Math.max(0.3, Math.sin(curl))) - T - Dr);
			}
			S = s;
			R2 = r2;
			phi = curl;
			top = R + S + (phi == 0 ? 0 : (R2 + T + Dr) * (phi >= Math.PI / 2 ? 1 : Math.sin(phi)));
			xf = place;
			double vmin = -R - 3;
			if (phi > 0) vmin = Math.min(vmin, -R2 + (Math.cos(phi) < 0 ? (R2 + T + Dr) * Math.cos(phi) : R2 * Math.cos(phi)) - 3);
			bounds(-L - 2, L + 2, vmin, T + Dr + 3, g - (int) T - 4, g + (int) Math.ceil(top) + 3);
			front = vmin;
		}

		@Override
		protected double bedDistance(double u, double v) {
			double du = Math.max(0, Math.abs(u) - L);
			double dv = Math.max(0, Math.max(-R - 120 - v, v - (T + Dr)));
			return Math.hypot(du, dv);
		}

		@Override
		public double terrain(double x, double z, double h) {
			return level(x, z, h, 260);
		}

		@Override
		protected long colSpan(double u, double v) {
			if (Math.abs(u) > L + 1) return EMPTY;
			int hi = g + (int) Math.ceil(top) + 2;
			if (v < -R - 1) {
				if (phi == 0) return EMPTY;
				return pack(g + (int) (R + S) - 2, hi);
			}
			return pack(g - (int) T - 3, hi);
		}

		@Override
		protected int localW(double u, double v, int y, int x, int z) {
			double yp = y - g + 0.5;
			double s, depth;
			// which part of the profile, arc-length s along it and depth into the skin
			double a1v = v + R, a1y = yp - R;
			if (a1v >= 0 && a1y <= 0) {
				double d = Math.hypot(a1v, a1y);
				s = R * Math.atan2(a1v, -a1y);
				depth = d - R;
			} else if (yp > R && yp <= R + S) {
				s = R * Math.PI / 2 + (yp - R);
				depth = v;
			} else if (phi > 0 && yp > R + S) {
				double dvx = v + R2, dyy = yp - (R + S);
				double b = Math.atan2(dyy, dvx);
				if (b < 0 || b > phi) return NONE;
				s = R * Math.PI / 2 + S + R2 * b;
				depth = Math.hypot(dvx, dyy) - R2;
			} else {
				return NONE;
			}
			if (depth < 0 || depth > T + Dr) return NONE;
			double lEff = L - 34 * (0.5 + 0.5 * Math.sin(s / 140.0 + (seed & 7)));
			if (Math.abs(u) > lEff) return NONE;
			int iy = y - g;
			if (depth > T) { // back lattice
				if (fm(u, (int) Pr) < 4) return depth > T + Dr - 2 ? TRIM : BODY;
				if (fm(s, 90) < 4 && depth <= T + Dr * 0.4) return METAL;
				return NONE;
			}
			if (lEff - Math.abs(u) < 3) return TRIM;
			if (depth < 2) { // front plating
				boolean outer = depth < 1;
				if (outer && (fm(u, 10) == 0 || fm(s, 8) == 0)) return DARK;
				long cu = (long) Math.floor(u / 10), cs = (long) Math.floor(s / 8);
				double h = h01(seed, cu, cs);
				if (h > 0.95) return outer ? (h > 0.975 ? LIGHT : GLASS) : DARK;
				if (h > 0.86) return outer ? NONE : DARK;
				if (h < 0.16) return PANEL2;
				return h01(seed + 1, (long) Math.floor(u / 70), (long) Math.floor(s / 56)) < 0.45 ? PANEL : BODY;
			}
			if (depth > T - 2 || T < 9) return BODY;
			// habitation decks inside the skin
			int fy = Math.floorMod(iy, 9);
			if (fy == 0) return FLOOR;
			if (fy == 8 && fm(u, 12) == 0 && fm(s, 12) == 0) return LIGHT;
			if (fm(u, 60) == 0 && !(fy >= 1 && fy <= 3 && fm(s, 20) < 3)) return BODY;
			return NONE;
		}
	}

	// =====================================================================================================
	// 悬城 — the overhanging cliff-city
	// =====================================================================================================

	/**
	 * A massif of stacked strata, each band jutting further out than the one below so the whole front leans
	 * over the plain. Towers project from the face, greebles and struts hang under every overhang, tall
	 * slots open into the base. The inside is an arcology: floors, pillars, partitions and full-height atria.
	 */
	public static final class Cliff extends Colossus {
		final double L, D, O, p, towerAmp, towerP, slotP, slotW, slotH, strutP;
		final int Hp;
		final int[] y0, y1, modW;
		final double[] off, tower;
		final int[] bandOf;

		public Cliff(Grammar.R r, long seed, int g, Xf place) {
			super(seed, g);
			kind = "悬城 Overhang";
			purpose = "悬崖居住层 · cliff arcology";
			L = r.d(900, 1900);
			D = r.d(260, 620);
			Hp = Math.min(TOP - g - 6, (int) r.d(1150, 1900));
			O = r.d(180, 520);
			p = r.d(1.2, 2.2);
			towerAmp = r.d(30, 110);
			towerP = r.d(180, 420);
			slotP = r.d(60, 140);
			slotW = r.d(8, 22);
			slotH = r.d(70, 220);
			strutP = r.d(50, 110);
			java.util.List<double[]> bands = new java.util.ArrayList<>();
			int y = 0;
			while (y < Hp) {
				int h = r.i(22, 80);
				int e = Math.min(Hp, y + h);
				double mid = (y + e) / 2.0;
				bands.add(new double[] {y, e, -O * Math.pow(mid / Hp, p) + r.d(-14, 14), r.i(6, 12), r.d(0.3, 1.0)});
				y = e;
			}
			int n = bands.size();
			y0 = new int[n]; y1 = new int[n]; modW = new int[n]; off = new double[n]; tower = new double[n];
			for (int i = 0; i < n; i++) {
				double[] b = bands.get(i);
				y0[i] = (int) b[0]; y1[i] = (int) b[1]; off[i] = b[2]; modW[i] = (int) b[3]; tower[i] = b[4];
			}
			bandOf = new int[Hp + 1];
			for (int i = 0; i < n; i++) for (int yy = y0[i]; yy < y1[i]; yy++) bandOf[yy] = i;
			bandOf[Hp] = n - 1;
			double vf = 0;
			for (int i = 0; i < n; i++) vf = Math.min(vf, off[i] - towerAmp);
			xf = place;
			double lMax = L + O * 0.35;
			bounds(-lMax - 2, lMax + 2, vf - 50, D + 2, g - 40, g + Hp + 3);
			front = vf;
		}

		double frontAt(int k, double u) {
			double c = Math.cos(2 * Math.PI * u / towerP);
			return off[k] - towerAmp * tower[k] * Math.pow(Math.max(0, c), 4);
		}

		double ends(int k) {
			return L + O * 0.35 * Math.pow((y0[k] + y1[k]) * 0.5 / Hp, p);
		}

		@Override
		protected double bedDistance(double u, double v) {
			double du = Math.max(0, Math.abs(u) - L);
			double dv = Math.max(0, Math.max(vMin - v, v - D));
			return Math.hypot(du, dv);
		}

		@Override
		public double terrain(double x, double z, double h) {
			return level(x, z, h, 250);
		}

		@Override
		protected long colSpan(double u, double v) {
			if (v > D + 1) return EMPTY;
			for (int k = 0; k < y0.length; k++) {
				if (Math.abs(u) <= ends(k) + 1 && v >= frontAt(k, u) - 20) {
					return pack(k == 0 ? g - 40 : g + y0[k] - 45, g + Hp + 3);
				}
			}
			return EMPTY;
		}

		@Override
		protected int localW(double u, double v, int y, int x, int z) {
			int yp = y - g;
			if (yp < -40 || yp > Hp + 2) return NONE;
			if (yp < 0) return (Math.abs(u) <= L && v >= frontAt(0, u) && v <= D) ? BODY : NONE;
			int k = bandOf[Math.min(yp, Hp)];
			double vf = frontAt(k, u), lk = ends(k);
			if (yp > Hp) { // roof parapet
				if (Math.abs(u) > lk || v < vf || v > D) return NONE;
				return (v - vf < 1.5 || D - v < 1.5 || lk - Math.abs(u) < 1.5) ? TRIM : NONE;
			}
			boolean inside = Math.abs(u) <= lk && v >= vf && v <= D;
			if (!inside) return underside(k, u, v, yp);
			double dFront = v - vf, dBack = D - v, dEnd = lk - Math.abs(u);
			double depth = Math.min(dFront, Math.min(dBack, dEnd));
			// grand slots in the base
			if (yp <= slotH && fm(u + 7, (int) slotP) < slotW && dFront < 60 && yp >= 1) {
				return yp == 0 ? FLOOR : NONE;
			}
			// full-height atria (open to the sky)
			double au = fm(u, 220) - 110, av = fm(v, 220) - 110;
			boolean atrium = au * au + av * av < 18 * 18 && depth > 8;
			if (yp == Hp) return atrium ? NONE : (depth < 1.5 ? TRIM : BODY);
			if (depth < 3) { // facade
				if (yp == y0[k] || yp == y1[k] - 1) return TRIM; // strata lines
				int ly = yp - y0[k], fy = Math.floorMod(ly, 6), mw = modW[k];
				double along = (depth == dFront || depth == dBack) ? u : v;
				int mpos = fm(along, mw);
				if (mpos == 0) return RIB;
				boolean window = mpos >= 1 && mpos <= mw - 2 && fy >= 2 && fy <= 4;
				if (window) {
					if (depth < 1) return NONE;
					if (depth < 2) return h01(seed, (long) Math.floor(along / mw), Math.floorDiv(yp, 6)) < 0.14 ? LIGHT : GLASS;
				}
				return h01(seed + 3, (long) Math.floor(along / 48), k) < 0.3 ? PANEL : BODY;
			}
			if (atrium) return NONE;
			int fy = Math.floorMod(yp, 8);
			if (fy == 0) return FLOOR;
			if (fy == 7 && fm(u, 12) == 6 && fm(v, 12) == 6) return LIGHT;
			if (fm(u, 24) < 3 && fm(v, 24) < 3) return BODY;
			if (fm(u, 96) == 0 && !(fy >= 1 && fy <= 3 && fm(v, 32) < 3)) return BODY;
			return NONE;
		}

		/** Greebles hanging under an overhang, and the struts that hold it. */
		int underside(int k, double u, double v, int yp) {
			if (k + 1 >= y0.length) return NONE;
			int bottom = y0[k + 1];
			double fUp = frontAt(k + 1, u), fHere = frontAt(k, u);
			if (Math.abs(u) > ends(k + 1) || v < fUp || v >= fHere) return NONE;
			int hang = bottom - yp;
			if (hang >= 1 && hang <= 18) {
				long cu = (long) Math.floor(u / 8), cv = (long) Math.floor(v / 8);
				int hl = (int) (h01(seed, cu, cv, k) * 24) - 6;
				if (fm(u, 8) >= 1 && fm(u, 8) <= 6 && fm(v, 8) >= 1 && fm(v, 8) <= 6 && hang <= hl)
					return h01(seed + 5, cu, cv, k) < 0.15 ? LIGHT : (hang == hl ? DARK : PANEL);
			}
			double su = u - strutP * Math.rint(u / strutP);
			if (Math.abs(su) <= 1.5) {
				double ax = fHere, ay = bottom - 40, bx = fUp + 4, by = bottom;
				double dx = bx - ax, dy = by - ay, t = ((v - ax) * dx + (yp - ay) * dy) / (dx * dx + dy * dy);
				t = Math.max(0, Math.min(1, t));
				double ex = v - (ax + dx * t), ey = yp - (ay + dy * t);
				if (ex * ex + ey * ey <= 4) return METAL;
			}
			return NONE;
		}
	}

	// =====================================================================================================
	// 城域 — ecumenopolis district
	// =====================================================================================================

	/**
	 * A city kilometres wide: a street grid of grid-windowed towers rising toward the centre, a monumental
	 * axial avenue with ring plazas, a gate citadel with a vast glowing arch at its end, and sometimes a
	 * lattice "cage" closing off the sky above it.
	 */
	public static final class District extends Colossus {
		final double Rd, Aw, Pp, Rp, Hmax, supertall, Gu, Gd, Gw, Ar, gateTop;
		final int Bp, W, Gh, sh, cageY, cageP;
		final boolean cage;
		final int[] pals;

		public District(Grammar.R r, long seed, int g, Xf place, int[] pals) {
			super(seed, g);
			kind = "城域 District";
			purpose = "旧城区 · ecumenopolis district";
			this.pals = pals;
			Rd = r.d(1000, 2200);
			Bp = r.i(56, 84);
			W = r.i(10, 14);
			Aw = r.d(22, 40);
			Pp = r.d(380, 640);
			Rp = r.d(70, 130);
			Hmax = Math.min(TOP - g - 30, r.d(500, 1750));
			supertall = r.d(0.02, 0.06);
			Gu = Rd * 0.8;
			Gd = r.d(90, 160);
			Gw = r.d(180, 320);
			Gh = (int) Math.min(TOP - g - 120, r.d(500, 1100));
			Ar = r.d(80, 140);
			sh = (int) Math.min(320, TOP - g - Gh - 10);
			gateTop = Gh + sh;
			cage = r.p(0.25);
			cageY = TOP - 30; // the cage at the end of the sky
			cageP = r.i(80, 128);
			xf = place;
			double ext = Rd * 1.08 + 4;
			bounds(-ext, ext, -ext, ext, g - 2, Math.max(cage ? cageY + 6 : 0, g + (int) Math.max(Hmax + 90, gateTop) + 2));
			front = -ext;
		}

		/** Per-thread cache of the current column: {u, v, edge, hasLot, x0, x1, z0, z1, height, id}. */
		private final ThreadLocal<double[]> COL = ThreadLocal.withInitial(() -> new double[] {Double.NaN, Double.NaN, 0, 0, 0, 0, 0, 0, 0, 0});

		double[] column(double u, double v) {
			double[] c = COL.get();
			if (c[0] == u && c[1] == v) return c;
			c[0] = u;
			c[1] = v;
			c[2] = edge(u, v);
			double[] b = lot(u, v);
			c[3] = b == null ? 0 : 1;
			if (b != null) System.arraycopy(b, 0, c, 4, 6);
			return c;
		}

		boolean onCage(double u, double v) {
			return fm(u, cageP) < 5 || fm(v, cageP) < 5;
		}

		boolean pylon(double u, double v, double rr) {
			return fm(u + 2, cageP * 4) < 6 && fm(v + 2, cageP * 4) < 6 && rr < Rd * 0.9;
		}

		double edge(double u, double v) {
			double a = Math.atan2(v, u);
			return Rd * (1 + 0.07 * Noise.perlin(seed, Math.cos(a) * 2 + 9, Math.sin(a) * 2 + 9) * 2);
		}

		@Override
		protected double bedDistance(double u, double v) {
			return Math.max(0, Math.hypot(u, v) - Rd * 1.1);
		}

		@Override
		public double terrain(double x, double z, double h) {
			return level(x, z, h, 320);
		}

		/** Building in the lot containing (u, v): {x0, x1, z0, z1, height, hash}, or null for streets etc. */
		double[] lot(double u, double v) {
			if (Math.abs(v) < Aw + 2) return null;
			double ou = u + Bp / 2.0;
			int lu = Math.floorMod((int) Math.floor(ou), Bp), lv = Math.floorMod((int) Math.floor(v), Bp);
			if (lu < W || lv < W) return null;
			long bi = Math.floorDiv((long) Math.floor(ou), Bp), bj = Math.floorDiv((long) Math.floor(v), Bp);
			// plazas
			double pk = Math.rint(u / Pp), pu = u - pk * Pp;
			if (Math.abs(pk * Pp) < Gu - Gd - Rp - 40 && Math.hypot(pu, v) < Rp + W + 10) return null;
			// gate precinct
			if (Math.abs(u - Gu) < Gd + 70 && Math.abs(v) < Gw + 70) return null;
			int split = (int) (h01(seed, bi, bj) * 4);
			int mid = W + (Bp - W) / 2;
			int x0 = W, x1 = Bp, z0 = W, z1 = Bp;
			if ((split == 1 || split == 3)) { if (lu < mid) x1 = mid; else x0 = mid; }
			if ((split == 2 || split == 3)) { if (lv < mid) z1 = mid; else z0 = mid; }
			long id = Noise.hash(seed, bi * 4 + (lu < mid ? 0 : 1), bj * 4 + (lv < mid ? 0 : 1));
			double rad = Math.hypot(u, v) / Rd;
			double f = Math.max(0.06, 1 - Math.pow(rad, 1.5));
			double hh = Noise.unit(id);
			double h = 24 + (Hmax - 24) * f * (0.2 + 0.8 * hh * hh);
			if (Math.abs(v) < Aw + Bp * 1.5) h *= 0.55;
			if (Noise.unit(Noise.mix(id + 1)) < supertall && rad < 0.6) h = Hmax * (0.8 + 0.2 * Noise.unit(Noise.mix(id + 2)));
			h = Math.min(h, TOP - g - 25);
			if (cage) h = Math.min(h, cageY - g - 10);
			double bx0 = (bi * Bp - Bp / 2.0) + x0 + 2, bz0 = bj * Bp + z0 + 2;
			return new double[] {bx0, bx0 + (x1 - x0) - 4, bz0, bz0 + (z1 - z0) - 4, Math.floor(h), Double.longBitsToDouble(id)};
		}

		@Override
		protected long colSpan(double u, double v) {
			double rr = Math.hypot(u, v);
			if (rr > Rd * 1.08 + 2) return EMPTY;
			int hi = g;
			if (Math.abs(u - Gu) <= Gd + 60 && Math.abs(v) <= Gw + 60) hi = g + (int) gateTop + 1;
			double[] c = column(u, v);
			if (c[3] > 0) hi = Math.max(hi, g + (int) c[8] + 90);
			if (cage && (onCage(u, v) || pylon(u, v, rr))) hi = Math.max(hi, cageY + 6);
			double pk = Math.rint(u / Pp);
			if (Math.hypot(u - pk * Pp, v) < Rp * 0.3) hi = Math.max(hi, g + 40);
			return pack(g, hi);
		}

		int code(int pal, int role) {
			return pal * 16 + role;
		}

		@Override
		protected int localW(double u, double v, int y, int x, int z) {
			int yp = y - g;
			if (yp < 0) return NONE;
			double rr = Math.hypot(u, v);
			double[] col = column(u, v);
			if (rr > col[2]) return NONE;
			int base = pals[0];
			// the sky cage and its pylons
			if (cage && y >= cageY && y <= cageY + 5)
				return onCage(u, v) ? code(base, y == cageY + 5 ? TRIM : METAL) : NONE;
			if (cage && y < cageY && pylon(u, v, rr))
				return code(base, fm(y, 40) == 0 ? LIGHT : BODY);
			// gate citadel
			int gr = gate(u, v, yp);
			if (gr != -2) return gr == NONE ? NONE : code(base, gr);
			// avenue with a glowing centre line
			if (Math.abs(v) < Aw) {
				if (yp != 0) return NONE;
				return code(base, Math.abs(v) < 1 || (Math.abs(v) > Aw - 3 && fm(u, 6) == 0) ? LIGHT : PAVE);
			}
			// ring plazas
			double pk = Math.rint(u / Pp), pu = u - pk * Pp, pd = Math.hypot(pu, v);
			if (Math.abs(pk * Pp) < Gu - Gd - Rp - 40 && pd < Rp + W + 10) {
				double dome = Rp * 0.3;
				if (pd < dome) {
					double hdome = Math.sqrt(Math.max(0, dome * dome - pd * pd)) * 0.8;
					if (yp <= hdome) return code(base, yp > hdome - 1.5 ? (fm(Math.atan2(v, pu) * dome, 6) == 0 ? LIGHT : TRIM) : BODY);
					return NONE;
				}
				if (yp != 0) return NONE;
				return code(base, fm(pd, 12) == 0 ? LIGHT : (fm(pd, 12) < 4 ? PANEL : PAVE));
			}
			if (col[3] == 0) return yp == 0 ? code(base, PAVE) : NONE; // streets
			return building(col, u, v, yp);
		}

		/** c = column cache; the lot is at c[4..9]. */
		int building(double[] c, double u, double v, int yp) {
			double[] b = {c[4], c[5], c[6], c[7], c[8], c[9]};
			long id = Double.doubleToRawLongBits(c[9]);
			int h = (int) b[4];
			int pal = pals[(int) (Noise.unit(Noise.mix(id + 3)) * pals.length)];
			boolean tall = h >= Hmax * 0.79;
			double cu = (b[0] + b[1]) / 2, cv = (b[2] + b[3]) / 2;
			// spire / antenna and rooftop plant
			if (yp > h) {
				if (tall && Math.abs(u - cu) < 1.5 && Math.abs(v - cv) < 1.5 && yp <= h + 80) return code(pal, yp % 20 == 0 ? LIGHT : METAL);
				if (yp <= h + 6 && h01(seed, (long) Math.floor(u / 6), (long) Math.floor(v / 6), id) < 0.12
						&& u > b[0] + 2 && u < b[1] - 2 && v > b[2] + 2 && v < b[3] - 2) return code(pal, DARK);
				return NONE;
			}
			int inset = 0;
			if (h > 140 && yp > h * 0.62) inset = 3;
			if (h > 140 && yp > h * 0.85) inset = 6;
			double x0 = b[0] + inset, x1 = b[1] - inset, z0 = b[2] + inset, z1 = b[3] - inset;
			if (u < x0 || u > x1 || v < z0 || v > z1) return yp == 0 ? code(pals[0], PANEL2) : NONE; // sidewalk
			if (yp == 0) return code(pal, FLOOR);
			if (yp == h) return code(pal, TRIM);
			double du = Math.min(u - x0, x1 - u), dv = Math.min(v - z0, z1 - v);
			if (Math.min(du, dv) < 1) { // grid facade
				double along = du < dv ? v : u;
				int bay = fm(along, 4), fl = Math.floorMod(yp, 5);
				if (yp <= 4 && fm(along, 16) >= 7 && fm(along, 16) <= 9) return NONE; // doors
				if (bay == 0 || fl == 0) return code(pal, (id & 1) == 0 ? BODY : DARK);
				double lit = h01(seed, (long) Math.floor(along / 4), yp / 5, id);
				return code(pal, lit < 0.13 ? LIGHT : GLASS);
			}
			if (Math.abs(u - cu) <= 3 && Math.abs(v - cv) <= 3) return code(pal, BODY); // core
			int fl = Math.floorMod(yp, 5);
			if (fl == 0) return code(pal, FLOOR);
			if (fl == 4 && fm(u, 6) == 3 && fm(v, 6) == 3 && h01(seed + 9, yp / 5, id) < 0.5) return code(pal, LIGHT);
			return NONE;
		}

		/** Gate citadel at the end of the avenue; -2 = not here. */
		int gate(double u, double v, int yp) {
			double gu = u - Gu;
			double av = Math.abs(v);
			// stepped terraces either side of the avenue, in front of the gate
			if (gu < -Gd && gu >= -Gd - 48 && av > Aw && av <= Gw + 48) {
				int t = (int) Math.ceil((-Gd - gu) / 12.0);
				int ht = (5 - t) * 8;
				if (av <= Gw + t * 12 && yp <= ht) return yp == ht ? TRIM : BODY;
				if (av <= Gw + 48) return -2;
			}
			if (Math.abs(gu) > Gd || av > Gw) return -2;
			if (yp > Gh) { // spire
				double w = 10 * (1 - (yp - Gh) / (double) sh);
				if (yp <= Gh + sh && Math.abs(gu) <= w && av <= w) return fm(yp, 24) == 0 ? LIGHT : TRIM;
				return NONE;
			}
			double ac = Ar * 1.3;
			boolean passage = av <= Ar && (yp <= ac || av * av + (yp - ac) * (yp - ac) <= Ar * Ar);
			if (passage) {
				if (Math.abs(gu) < 1 && !(av < 3 && yp <= 8)) return yp == 0 ? PAVE : LIGHT; // glowing curtain, small door
				return yp == 0 ? PAVE : NONE;
			}
			boolean rim = av <= Ar + 4 && (yp <= ac || av * av + (yp - ac) * (yp - ac) <= (Ar + 4) * (Ar + 4));
			if (rim) return TRIM;
			double depth = Math.min(Gd - Math.abs(gu), Math.min(Gw - av, Gh - yp));
			if (depth < 2) {
				if (yp == Gh) return TRIM;
				int bay = fm(Math.abs(gu) < Gd - 1 ? u : v, 8), fl = Math.floorMod(yp, 10);
				if (bay == 0 || fl == 0) return RIB;
				return h01(seed, (long) Math.floor(u / 8) + (long) Math.floor(v / 8) * 7919, yp / 10) < 0.2 ? LIGHT : GLASS;
			}
			int fl = Math.floorMod(yp, 10);
			if (fl == 0) return FLOOR;
			if (fm(u, 20) < 3 && fm(v, 20) < 3) return BODY;
			if (fl == 9 && fm(u, 10) == 5 && fm(v, 10) == 5) return LIGHT;
			return NONE;
		}
	}
}
