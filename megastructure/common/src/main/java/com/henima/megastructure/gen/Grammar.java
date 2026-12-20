package com.henima.megastructure.gen;

import com.henima.megastructure.gen.Shape.Beam;
import com.henima.megastructure.gen.Shape.Box;
import com.henima.megastructure.gen.Shape.Cyl;
import com.henima.megastructure.gen.Shape.Ellip;
import com.henima.megastructure.gen.Shape.RingV;
import com.henima.megastructure.gen.Shape.Xf;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Shape grammar for megastructures. Each archetype builds a {@link Part} from primitives; operators then
 * stack, array, ring, fuse and pierce parts, so every structure is a new combination rather than a template.
 */
public final class Grammar {
	public static final int TOP = 1980; // keep below the dimension ceiling

	public static final class R {
		final SplittableRandom r;
		public R(long seed) { r = new SplittableRandom(seed); }
		public double d(double a, double b) { return a + r.nextDouble() * (b - a); }
		public int i(int a, int b) { return a + r.nextInt(b - a + 1); }
		public boolean p(double chance) { return r.nextDouble() < chance; }
		public <T> T pick(T[] arr) { return arr[r.nextInt(arr.length)]; }
	}

	/** A group of shapes in a shared local frame, plus where something could be stacked on top. */
	public static final class Part {
		public final List<Shape> shapes = new ArrayList<>();
		public int top;           // y of the roof
		public double topA, topB; // half extents of the roof footprint
		public double reach;      // horizontal radius used for spacing copies
		public String name;

		Part add(Shape s) { shapes.add(s); return this; }

		Part move(Xf t) {
			for (Shape s : shapes) s.xf = t.then(s.xf);
			return this;
		}

		Part pal(int p) {
			for (Shape s : shapes) if (s.pal < 0 || s.pal == 0) s.pal = p;
			return this;
		}

		Part absorb(Part o) { shapes.addAll(o.shapes); return this; }
	}

	static Box box(double a, double b, int y0, int y1) { return new Box(a, b, y0, y1); }

	static int clampTop(int y) { return Math.min(TOP, y); }

	// ================================================================== archetypes

	/** 竖纹巨墙 — fluted monolith wall, stepped base, optional curl and gates. */
	static Part wall(R r, int y0, double s) {
		Part p = new Part();
		p.name = "wall";
		double L = r.d(220, 700) * s, T = r.d(14, 50) * s;
		int H = clampTop(y0 + (int) (r.d(280, 1200) * s));
		int steps = r.i(2, 5), stepH = r.i(8, 22), stepW = r.i(6, 18);
		for (int i = 0; i < steps; i++) {
			Box b = box(L + (steps - i) * stepW, T + (steps - i) * stepW, y0 + i * stepH, y0 + (i + 1) * stepH);
			b.flute = r.p(0.5) ? 0 : 4;
			b.windowBand = r.p(0.5) ? stepH : 0;
			p.add(b.done());
		}
		int base = y0 + steps * stepH;
		Box m = box(L, T, base, H);
		m.flute = r.i(3, 9);
		m.fluteDepth = r.i(2, 3);
		if (r.p(0.3)) m.lean = r.d(-0.25, 0.25);
		if (r.p(0.25)) m.taper = r.d(0.1, 0.4);
		m.windowBand = r.p(0.4) ? r.i(30, 120) : 0;
		if (r.p(0.3)) { m.hollow = r.i(4, 8); }
		p.add(m.done());
		if (r.p(0.55)) { // gates pierced through
			int n = r.i(1, 4);
			double gw = Math.min(L / (n + 1) * 0.6, r.d(25, 90));
			int gh = (int) Math.min((H - y0) * 0.5, r.d(60, 260));
			for (int k = 0; k < n; k++) {
				double gu = -L + (2 * L) * (k + 1) / (n + 1);
				Box cut = box(gw, T + steps * stepW + 4, y0 - 2, base + gh);
				cut.done().carving();
				cut.xf = new Xf(0, gu, 0);
				p.add(cut);
				RingV arch = new RingV(gw, gw, T + steps * stepW + 4, base + gh);
				arch.disk = true;
				arch.carving();
				arch.xf = new Xf(0, gu, 0);
				p.add(arch);
			}
		}
		p.top = H;
		p.topA = L * (1 - m.taper);
		p.topB = T * (1 - m.taper);
		p.reach = L + steps * stepW;
		return p;
	}

	/** 尖塔 — tapered needle with radial fins and optional halos. */
	static Part spire(R r, int y0, double s) {
		Part p = new Part();
		p.name = "spire";
		double b = r.d(35, 110) * s;
		int H = clampTop(y0 + (int) (r.d(600, 1800) * s));
		boolean round = r.p(0.45);
		if (round) {
			Cyl c = new Cyl(b, y0, H);
			c.taper = r.d(0.75, 0.97);
			c.flute = r.i(4, 8);
			c.windowBand = r.p(0.5) ? r.i(40, 200) : 0;
			p.add(c.done());
		} else {
			Box c = box(b, b, y0, H);
			c.taper = r.d(0.75, 0.97);
			c.flute = r.i(3, 7);
			c.windowBand = r.p(0.5) ? r.i(40, 200) : 0;
			p.add(c.done());
		}
		int fins = r.pick(new Integer[] {0, 3, 4, 4, 6, 8});
		int fh = (int) ((H - y0) * r.d(0.25, 0.6));
		for (int k = 0; k < fins; k++) {
			Box f = box(b * r.d(1.6, 2.6), r.d(3, 9) * s + 2, y0, y0 + fh);
			f.taper = 0.92;
			f.flute = 5;
			f.done().xf = new Xf(Math.PI * k / fins, 0, 0);
			p.add(f);
		}
		int halos = r.p(0.45) ? r.i(1, 3) : 0;
		for (int k = 0; k < halos; k++) {
			int hy = y0 + (int) ((H - y0) * r.d(0.25, 0.7));
			double rr = b * r.d(1.8, 4.0);
			Cyl h = new Cyl(rr, hy, hy + r.i(6, 18));
			h.shell = r.d(5, 12);
			h.flute = 4;
			h.windowBand = 4;
			p.add(h.done());
			for (int sp = 0; sp < 4; sp++) {
				double a = Math.PI / 2 * sp + 0.4;
				p.add(new Beam(0, 0, hy + 3, Math.cos(a) * rr, Math.sin(a) * rr, hy + 3, 3));
			}
		}
		p.top = H;
		p.topA = p.topB = 4;
		p.reach = b * 2.6;
		return p;
	}

	/** 巨环 — upright ring(s), half-buried arches or floating gates. */
	static Part ring(R r, int y0, double s) {
		Part p = new Part();
		p.name = "ring";
		double R = r.d(160, 620) * s, th = r.d(16, 48) * s, hw = r.d(14, 70) * s;
		int yc = clampTop(y0 + (int) (R * r.d(0.15, 1.25))) - (int) R;
		yc = Math.max(yc, y0 - (int) (R * 0.6));
		int copies = r.p(0.4) ? r.i(2, 6) : 1;
		double gap = hw * 2 + r.d(20, R * 0.6);
		for (int k = 0; k < copies; k++) {
			double off = (k - (copies - 1) / 2.0) * gap;
			double shrink = r.p(0.3) ? 1 - 0.12 * Math.abs(k - (copies - 1) / 2.0) : 1;
			RingV rv = new RingV(R * shrink, th, hw, yc);
			rv.flute = r.i(4, 10);
			rv.xf = new Xf(0, 0, off);
			p.add(rv);
			if (yc - R * shrink > y0 + 10) { // floating: add pylons
				for (int side = -1; side <= 1; side += 2) {
					double pu = side * R * shrink * 0.55;
					int ptop = (int) (yc - Math.sqrt(Math.max(0, R * R * shrink * shrink - pu * pu))) + 6;
					Box pyl = box(th * 0.8, hw * 0.9, y0, ptop);
					pyl.flute = 4;
					pyl.done().xf = new Xf(0, pu, off);
					p.add(pyl);
				}
			}
		}
		if (copies > 1 && r.p(0.6)) { // keel joining the rings
			double len = gap * (copies - 1) / 2 + hw;
			Box keel = box(th * 1.2, len, yc + (int) R - (int) th, yc + (int) R + 4);
			keel.flute = 6;
			keel.done().xf = new Xf(Math.PI / 2, 0, 0);
			p.add(keel);
		}
		p.top = yc + (int) R;
		p.topA = th;
		p.topB = hw;
		p.reach = Math.max(R, gap * copies / 2);
		return p;
	}

	/** 巨桥 — truss viaduct with chevron legs. halfLen given so it can also link two structures. */
	static Part bridge(R r, int y0, double s, double halfLen, int deckY) {
		Part p = new Part();
		p.name = "bridge";
		double w = r.d(14, 40) * s;
		int dt = r.i(10, 26);
		Box deck = box(halfLen, w, deckY - dt, deckY);
		deck.flute = 6;
		deck.windowBand = r.p(0.5) ? dt : 0;
		p.add(deck.done());
		int trussDepth = r.i(30, 90);
		double bay = r.d(40, 90);
		int bays = (int) (2 * halfLen / bay);
		for (int side = -1; side <= 1; side += 2) {
			double vv = side * (w - 3);
			Box chord = box(halfLen, 3, deckY - dt - trussDepth - 4, deckY - dt - trussDepth);
			chord.done().xf = new Xf(0, 0, vv);
			p.add(chord);
			for (int k = 0; k < bays; k++) {
				double ua = -halfLen + k * bay, ub = ua + bay;
				boolean up = (k & 1) == 0;
				p.add(new Beam(ua, vv, up ? deckY - dt : deckY - dt - trussDepth, ub, vv, up ? deckY - dt - trussDepth : deckY - dt, 2.5));
			}
		}
		double span = r.d(120, 280);
		int piers = Math.max(1, (int) (2 * halfLen / span));
		boolean chevron = r.p(0.7);
		for (int k = 0; k <= piers; k++) {
			double pu = -halfLen + 2 * halfLen * k / piers;
			if (Math.abs(pu) > halfLen - 30 && piers > 1 && r.p(0.5)) continue;
			int pierTop = deckY - dt - trussDepth;
			if (chevron) {
				double splay = r.d(0.18, 0.4) * (pierTop - y0);
				double rr = r.d(6, 14) * s;
				p.add(new Beam(pu - splay, 0, y0, pu, 0, pierTop, rr));
				p.add(new Beam(pu + splay, 0, y0, pu, 0, pierTop, rr));
				p.add(new Beam(pu, -splay * 0.6, y0, pu, 0, pierTop, rr * 0.8));
				p.add(new Beam(pu, splay * 0.6, y0, pu, 0, pierTop, rr * 0.8));
			} else {
				Box pier = box(r.d(10, 25) * s, w * 1.1, y0, pierTop);
				pier.flute = 4;
				pier.taper = 0.15;
				pier.done().xf = new Xf(0, pu, 0);
				p.add(pier);
			}
		}
		p.top = deckY;
		p.topA = halfLen;
		p.topB = w;
		p.reach = halfLen;
		return p;
	}

	/** 阶梯巨台 — stepped ziggurat / mesa. */
	static Part ziggurat(R r, int y0, double s) {
		Part p = new Part();
		p.name = "ziggurat";
		double a = r.d(140, 420) * s, b = a * r.d(0.5, 1.0);
		int y = y0;
		int tiers = r.i(3, 7);
		boolean round = r.p(0.25);
		for (int i = 0; i < tiers; i++) {
			int h = (int) (r.d(30, 140) * s);
			if (round) {
				Cyl c = new Cyl(a, y, y + h);
				c.flute = r.i(4, 8);
				c.windowBand = r.p(0.4) ? h : 0;
				p.add(c.done());
			} else {
				Box t = box(a, b, y, y + h);
				t.flute = r.i(3, 8);
				t.taper = r.p(0.3) ? 0.15 : 0;
				t.windowBand = r.p(0.4) ? h : 0;
				p.add(t.done());
			}
			y += h;
			double k = r.d(0.62, 0.86);
			a *= k;
			b *= k;
			if (y > TOP - 200) break;
		}
		p.top = y;
		p.topA = a;
		p.topB = round ? a : b;
		p.reach = a / Math.pow(0.74, tiers);
		return p;
	}

	/** 筒形巨城 — hollow silo arcology with lit floors, optionally domed. */
	static Part silo(R r, int y0, double s) {
		Part p = new Part();
		p.name = "silo";
		double R = r.d(50, 200) * s;
		int H = clampTop(y0 + (int) (r.d(300, 1300) * s));
		Cyl c = new Cyl(R, y0, H);
		c.shell = r.d(6, 14);
		c.flute = r.i(4, 9);
		c.floors = true;
		c.windowBand = r.i(40, 300);
		c.taper = r.p(0.3) ? r.d(0.05, 0.3) : 0;
		p.add(c.done());
		if (r.p(0.45)) {
			Ellip d = new Ellip(R * (1 - c.taper), R * (1 - c.taper), R * r.d(0.3, 0.8), H);
			d.flute = 6;
			p.add(d);
		}
		p.top = H;
		p.topA = p.topB = R * 0.5;
		p.reach = R;
		return p;
	}

	/** 悬板 — enormous slab held aloft on pylons, fins hanging beneath. */
	static Part slab(R r, int y0, double s) {
		Part p = new Part();
		p.name = "slab";
		double a = r.d(180, 480) * s, b = r.d(100, 300) * s;
		int py = clampTop(y0 + (int) (r.d(220, 900) * s));
		int th = r.i(16, 50);
		Box plate = box(a, b, py, py + th);
		plate.flute = 7;
		plate.windowBand = th;
		p.add(plate.done());
		int legs = r.i(2, 5);
		for (int k = 0; k < legs; k++) {
			double lu = (legs == 1 ? 0 : -a * 0.6 + 1.2 * a * k / (legs - 1));
			double lv = r.d(-b * 0.4, b * 0.4);
			Cyl leg = new Cyl(r.d(18, 55) * s, y0, py + 2);
			leg.flute = 5;
			leg.taper = -0.3; // flares outward at the top
			leg.done().xf = new Xf(0, lu, lv);
			p.add(leg);
		}
		int fins = r.i(6, 30);
		int finLen = r.i(30, 160);
		for (int k = 0; k < fins; k++) {
			double fu = -a + 2 * a * (k + 0.5) / fins;
			Box f = box(2.5, b * 0.9, py - finLen + r.i(0, finLen / 2), py);
			f.done().xf = new Xf(0, fu, 0);
			p.add(f);
		}
		p.top = py + th;
		p.topA = a * 0.7;
		p.topB = b * 0.7;
		p.reach = Math.max(a, b);
		return p;
	}

	/** 巨坑 — cylindrical crater carved into the plain, terraced walls, optional central needle. */
	static Part crater(R r, int ground, double s) {
		Part p = new Part();
		p.name = "crater";
		double R = r.d(110, 360) * s;
		int bottom = Math.max(-40, ground - (int) r.d(60, 160));
		Cyl hole = new Cyl(R, bottom, ground + 260);
		hole.done().carving();
		p.add(hole);
		int terraces = r.i(3, 8);
		int th = (ground - bottom) / terraces + 1;
		for (int i = 0; i < terraces; i++) {
			Cyl t = new Cyl(R + 4, bottom + i * th, bottom + (i + 1) * th);
			t.shell = 4 + (terraces - i) * r.d(2, 6);
			t.flute = 5;
			t.windowBand = r.p(0.3) ? th : 0;
			p.add(t.done());
		}
		Cyl rim = new Cyl(R + 10, ground - 4, ground + r.i(4, 30));
		rim.shell = 12;
		rim.flute = 6;
		p.add(rim.done());
		p.top = bottom;
		p.topA = p.topB = R * 0.3;
		p.reach = R + 10;
		return p;
	}

	// ================================================================== composition

	interface Arch { Part make(R r, int y0, double s); }

	static final Arch[] BASES = {Grammar::wall, Grammar::spire, Grammar::ring, Grammar::ziggurat, Grammar::silo, Grammar::slab,
			(r, y0, s) -> bridge(r, y0, s, r.d(300, 800) * s, y0 + (int) (r.d(150, 600) * s)),
			Grammar::wall, Grammar::spire, Grammar::ziggurat};
	static final Arch[] TOPPERS = {Grammar::spire, Grammar::silo, Grammar::ring, Grammar::ziggurat};

	/**
	 * Builds a whole megastructure at the origin of its own frame. ground = terrain height at the centre.
	 */
	public static Part compose(R r, int ground, int palettes) {
		double s = r.d(0.75, 1.45);
		int y0 = ground - 24; // bury the foundations
		Part p;
		boolean craterBase = r.p(0.12);
		if (craterBase) {
			p = crater(r, ground, s);
			Part inner = r.pick(TOPPERS).make(r, p.top, s * 0.55);
			p.pal(r.i(1, palettes)).absorb(inner.pal(r.i(1, palettes)));
		} else {
			p = r.pick(BASES).make(r, y0, s).pal(r.i(1, palettes));
		}
		String name = p.name;

		// operator 1: array / radial / mirror copies
		double op = r.d(0, 1);
		if (op < 0.22 && !name.equals("bridge")) {
			int n = r.i(2, 4);
			double gap = p.reach * 2 * r.d(0.9, 1.6);
			Part all = new Part();
			for (int k = 0; k < n; k++) {
				Part c = rebuild(r, name, y0, s, p);
				c.move(new Xf(0, 0, (k - (n - 1) / 2.0) * gap));
				all.absorb(c);
			}
			all.top = p.top; all.topA = p.topA; all.topB = p.topB; all.reach = Math.max(p.reach, gap * n / 2); all.name = name;
			p = all;
		} else if (op < 0.38 && !name.equals("bridge")) {
			int n = r.i(3, 6);
			double rad = p.reach * r.d(1.2, 2.2);
			Part all = new Part();
			Part hub = r.pick(TOPPERS).make(r, y0, s * r.d(0.6, 1.0)).pal(r.i(1, palettes));
			all.absorb(hub);
			for (int k = 0; k < n; k++) {
				double a = Math.PI * 2 * k / n;
				Part c = rebuild(r, name, y0, s * 0.7, p);
				c.move(new Xf(a, Math.cos(a) * rad, Math.sin(a) * rad));
				all.absorb(c);
			}
			all.top = hub.top; all.topA = hub.topA; all.topB = hub.topB; all.reach = rad + p.reach; all.name = name + "+radial";
			p = all;
		}

		// operator 2: stack something on the roof (repeatable → towers of mixed styles)
		int stacks = 0;
		while (p.top < TOP - 300 && p.topA > 25 && r.p(stacks == 0 ? 0.55 : 0.3) && stacks < 3) {
			double fit = Math.min(p.topA, p.topB) / 120.0;
			Part t = r.pick(TOPPERS).make(r, p.top, Math.max(0.25, Math.min(1.0, fit)) * s);
			p.absorb(t.pal(r.i(1, palettes)));
			p.top = t.top; p.topA = t.topA; p.topB = t.topB;
			p.name += "+" + t.name;
			stacks++;
		}

		// operator 3: fuse a second archetype through the same centre
		if (r.p(0.25)) {
			Part f = r.pick(BASES).make(r, y0, s * r.d(0.5, 0.9)).pal(r.i(1, palettes));
			f.move(new Xf(r.d(0, Math.PI), 0, 0));
			p.absorb(f);
			p.reach = Math.max(p.reach, f.reach);
			p.name += "&" + f.name;
		}
		return p;
	}

	/** New random instance of the same archetype family (copies differ slightly, like weathered siblings). */
	private static Part rebuild(R r, String name, int y0, double s, Part like) {
		Part c;
		switch (name) {
			case "wall" -> c = wall(r, y0, s);
			case "spire" -> c = spire(r, y0, s);
			case "ring" -> c = ring(r, y0, s);
			case "ziggurat" -> c = ziggurat(r, y0, s);
			case "silo" -> c = silo(r, y0, s);
			case "slab" -> c = slab(r, y0, s);
			default -> c = spire(r, y0, s);
		}
		int p = like.shapes.isEmpty() ? 1 : like.shapes.get(0).pal;
		return c.pal(p);
	}
}
